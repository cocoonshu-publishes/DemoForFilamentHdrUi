/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - FilamentRenderingLoop.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/5/28
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/5/28     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer

import android.graphics.PixelFormat
import android.hardware.HardwareBuffer
import android.os.Build
import android.view.Choreographer
import androidx.annotation.RequiresApi
import com.google.android.filament.Camera
import com.google.android.filament.ColorGrading
import com.google.android.filament.Engine
import com.google.android.filament.Entity
import com.google.android.filament.EntityManager
import com.google.android.filament.RenderTarget
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.SwapChainFlags
import com.google.android.filament.Texture
import com.google.android.filament.ToneMapper
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.kmpabilities.foundation.libfilament.misc.androidSdkVersionAtLeast
import com.kmpabilities.foundation.logger.Logger

/**
 *
 */
internal class FilamentRenderingLoop(
    val sceneRendering: FilamentSceneRendering
) {

    private var engine: Engine? = null
    private var renderer: Renderer? = null
    private var presentationView: View? = null
    private var scene: Scene? = null
    private var swapChain: SwapChain? = null

    private var cameraEntity: Int = Entity.NULL
    private var camera: Camera? = null
    private val viewStatus = ViewStatus()

    private val vsync: Choreographer = Choreographer.getInstance()
    private var pendingRenderingTask: RenderingTask? = null

    private val renderEntryPool = RenderEntryPool()

    var onRenderingFinished: (HardwareBuffer) -> Unit = {}

    init {
        sceneRendering.onGetEngine = { engine!! }
        sceneRendering.onGetCamera = { camera!! }
        sceneRendering.onGetScene = { scene!! }
        sceneRendering.onGetView = { presentationView!! }
        sceneRendering.onRequestRender = { requestRender() }
    }

    fun createEngine() {
        // 引擎离屏渲染到 HardwareBuffer，不绑定具体 Surface，故只创建一次并跨 holder 重建复用，
        // 既保证渲染链路启动，又规避 surfaceCreated 多次回调导致的重复创建/泄漏。
        if (engine != null) {
            Logger.d(TAG, "createEngine: engine already exists, skip")
            return
        }
        Logger.d(TAG, "createEngine: creating Filament engine (OpenGL)")
        engine = Engine.create(Engine.Backend.OPENGL).also { engine ->
            renderer = engine.createRenderer()
            presentationView = engine.createView()
            scene = engine.createScene()
            cameraEntity = EntityManager.get().create()
            camera = engine.createCamera(cameraEntity)
            setupView()
        }
        Logger.d(TAG, "createEngine: engine created, invoking onCreateScene")
        sceneRendering.onCreateScene()
        Logger.d(TAG, "createEngine: onCreateScene done")
    }

    fun configurePresentSurface(pixelFormat: Int, width: Int, height: Int) {
        Logger.d(TAG, "configurePresentSurface: format=$pixelFormat, ${width}x$height, engine=${engine != null}")
        viewStatus.width = width
        viewStatus.height = height

        androidSdkVersionAtLeast(Build.VERSION_CODES.O) {
            val hardwareFormat = toHardwareBufferFormat(pixelFormat)
            val desiredConfig = if (hardwareFormat != null && width > 0 && height > 0) {
                BufferConfig(width, height, hardwareFormat)
            } else null

            if (renderEntryPool.bufferConfig != desiredConfig) {
                cancelPendingRendering()
                renderEntryPool.reconfigure(desiredConfig)
            }
        }

        setupView()

        if (engine != null) {
            sceneRendering.onResize(viewStatus.width, viewStatus.height)
        } else {
            Logger.w(TAG, "configurePresentSurface: engine is null, onResize skipped (no render will happen)")
        }
    }

    fun requestRender(): Boolean {
        val result = androidSdkVersionAtLeast(Build.VERSION_CODES.O) {
            synchronized(vsync) {
                if (pendingRenderingTask != null) {
                    Logger.v(TAG, "requestRender: skipped, a frame is already pending")
                    false
                } else {
                    val entry = renderEntryPool.acquire()
                    if (entry == null) {
                        Logger.w(TAG, "requestRender: acquire() returned null (bufferConfig=${renderEntryPool.bufferConfig}, engine=${engine != null})")
                        false
                    } else {
                        pendingRenderingTask = RenderingTask(entry).also(vsync::postFrameCallback)
                        Logger.v(TAG, "requestRender: frame scheduled")
                        true
                    }
                }
            }
        } ?: false
        return result
    }

    fun recyclePresentingBuffer(buffer: HardwareBuffer) {
        androidSdkVersionAtLeast(Build.VERSION_CODES.O) {
            renderEntryPool.recycleByBuffer(buffer)
        }
    }

    fun destroyEngine() {
        androidSdkVersionAtLeast(Build.VERSION_CODES.O) {
            cancelPendingRendering()
            presentationView?.renderTarget = null
            renderEntryPool.reconfigure(null)
        }

        engine?.let {
            sceneRendering.onDestroyScene()
            swapChain?.let(it::destroySwapChain)
            scene?.let(it::destroyScene)
            presentationView?.let(it::destroyView)
            renderer?.let(it::destroyRenderer)
            it.destroyCameraComponent(cameraEntity)
            EntityManager.get().destroy(cameraEntity)

            camera = null
            cameraEntity = Entity.NULL
            scene = null
            presentationView = null
            renderer = null
            swapChain = null
        }
    }

    private fun setupView() {
        camera?.let { targetCamera ->
            // 2D/正交 UI 渲染使用中性曝光（=1.0），避免摄影曝光参数把 unlit 颜色压成近黑。
            targetCamera.setExposure(1.0f)
            targetCamera.setProjection(
                Camera.Projection.ORTHO,
                -viewStatus.aspect, viewStatus.aspect,
                -1.0, 1.0,
                0.0, 10.0
            )
            targetCamera.lookAt(
                0.0, 0.0, 0.0,
                0.0, 0.0, 1.0,
                0.0, 1.0, 0.0
            )
        }
        presentationView?.let { targetView ->
            targetView.camera = camera
            targetView.scene = scene
            targetView.viewport = Viewport(0, 0, viewStatus.width, viewStatus.height)
            engine?.let { targetEngine ->
                targetView.colorGrading =
                    ColorGrading
                        .Builder()
                        .toneMapper(ToneMapper.Linear())
                        .gamutMapping(false)
                        .build(targetEngine)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun renderFrame(entry: RenderEntry, frameTimeNanos: Long) {
        val targetRenderer = renderer
        val targetView = presentationView
        if (targetRenderer == null || targetView == null) {
            Logger.w(TAG, "renderFrame: renderer/view null (renderer=${targetRenderer != null}, view=${targetView != null}), recycle")
            renderEntryPool.recycle(entry)
            return
        }
        configSwapChain(viewStatus.width, viewStatus.height)
        val targetSwapChain = swapChain
        if (targetSwapChain == null) {
            Logger.w(TAG, "renderFrame: swapChain null after configSwapChain(${viewStatus.width}x${viewStatus.height}), recycle")
            renderEntryPool.recycle(entry)
            return
        }

        sceneRendering.onDrawFrame()

        targetView.renderTarget = entry.renderTarget
        val begun = targetRenderer.beginFrame(targetSwapChain, frameTimeNanos)
        val rendered = if (begun) {
            targetRenderer.render(targetView)
            targetRenderer.endFrame()
            true
        } else {
            false
        }

        Logger.d(TAG, "renderFrame: viewport=${viewStatus.width}x${viewStatus.height}, beginFrame=$begun, rendered=$rendered")

        if (rendered) {
            renderEntryPool.markInFlight(entry)
            onRenderingFinished(entry.hardwareBuffer)
        } else {
            renderEntryPool.recycle(entry)
        }
    }

    private fun configSwapChain(width: Int, height: Int) {
        engine?.let { engine ->
            swapChain?.let { swapChain ->
                engine.destroySwapChain(swapChain)
            }
            swapChain = engine.createSwapChain(width, height, SwapChainFlags.CONFIG_DEFAULT)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun cancelPendingRendering() {
        val task = pendingRenderingTask ?: return
        vsync.removeFrameCallback(task)
        pendingRenderingTask = null
        renderEntryPool.discard(task.renderEntry)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun toHardwareBufferFormat(pixelFormat: Int): Int? = when (pixelFormat) {
        PixelFormat.RGBA_8888 -> HardwareBuffer.RGBA_8888
        PixelFormat.RGBX_8888 -> HardwareBuffer.RGBX_8888
        PixelFormat.RGB_888 -> HardwareBuffer.RGB_888
        PixelFormat.RGB_565 -> HardwareBuffer.RGB_565
        PixelFormat.RGBA_F16 -> HardwareBuffer.RGBA_FP16
        PixelFormat.RGBA_1010102 -> HardwareBuffer.RGBA_1010102
        else -> null
    }

    /**
     *
     */
    private class ViewStatus {
        var width: Int = 0
        var height: Int = 0
        val aspect: Double get() = width.toDouble() / height.toDouble()
    }

    /**
     *
     */
    private data class BufferConfig(
        val width: Int,
        val height: Int,
        val format: Int
    )

    /**
     * 一个 HardwareBuffer 与其在 Filament 侧的 Texture/RenderTarget 镜像，组成一份可复用的渲染资源。
     */
    private class RenderEntry(
        val hardwareBuffer: HardwareBuffer,
        val texture: Texture,
        val renderTarget: RenderTarget
    ) {
        @RequiresApi(Build.VERSION_CODES.O)
        fun matches(config: BufferConfig): Boolean =
            !hardwareBuffer.isClosed &&
                    hardwareBuffer.width == config.width &&
                    hardwareBuffer.height == config.height &&
                    hardwareBuffer.format == config.format
    }

    /**
     * RenderEntry 的池：聚合 [bufferConfig]、空闲队列、在飞集合与已分配总量等状态，并对外提供
     * 申请、登记、回收、销毁等动作，避免外部直接散开管理这些字段。
     */
    private inner class RenderEntryPool {
        var bufferConfig: BufferConfig? = null
            private set
        private val freeEntries = ArrayDeque<RenderEntry>()
        private val inFlightEntries = HashMap<HardwareBuffer, RenderEntry>()
        private var allocatedEntryCount = 0

        /**
         * 切换到新的 [BufferConfig]：始终把已有 entry 全部释放，再设置新配置。
         * 调用方需要先取消可能持有 entry 的 pending 任务。
         */
        @RequiresApi(Build.VERSION_CODES.O)
        fun reconfigure(newConfig: BufferConfig?) {
            releaseAll()
            bufferConfig = newConfig
        }

        /**
         * 取一个可用的 RenderEntry：优先复用空闲；不足且未达上限时按当前配置新建。
         */
        @RequiresApi(Build.VERSION_CODES.O)
        fun acquire(): RenderEntry? {
            freeEntries.removeFirstOrNull()?.let { return it }
            if (allocatedEntryCount >= BUFFER_COUNT) return null
            val config = bufferConfig ?: return null
            val targetEngine = engine ?: return null
            val entry = createRenderEntry(targetEngine, config) ?: return null
            allocatedEntryCount++
            return entry
        }

        /**
         * 渲染完成、HardwareBuffer 已交给上屏链路时，把 entry 登记到在飞集合，
         * 供后续 [recycleByBuffer] 反查归还。
         */
        fun markInFlight(entry: RenderEntry) {
            inFlightEntries[entry.hardwareBuffer] = entry
        }

        /**
         * 上屏退役回流：根据 HardwareBuffer 反查 entry，按当前配置回收或销毁。
         */
        @RequiresApi(Build.VERSION_CODES.O)
        fun recycleByBuffer(buffer: HardwareBuffer) {
            val entry = inFlightEntries.remove(buffer) ?: return
            recycle(entry)
        }

        /**
         * 渲染未发起或失败时，把 entry 放回池中：配置仍匹配则进入空闲队列，否则销毁并扣减总量。
         */
        @RequiresApi(Build.VERSION_CODES.O)
        fun recycle(entry: RenderEntry) {
            val config = bufferConfig
            if (config != null && entry.matches(config)) {
                freeEntries.addLast(entry)
            } else {
                destroyRenderEntry(entry)
                allocatedEntryCount = (allocatedEntryCount - 1).coerceAtLeast(0)
            }
        }

        /**
         * 取消 pending 任务时把任务持有的 entry 直接销毁，并扣减总量。
         */
        @RequiresApi(Build.VERSION_CODES.O)
        fun discard(entry: RenderEntry) {
            destroyRenderEntry(entry)
            allocatedEntryCount = (allocatedEntryCount - 1).coerceAtLeast(0)
        }

        /**
         * 释放空闲与在飞集合中的全部 entry，重置计数。配置由调用方在 [reconfigure] 中设定。
         */
        @RequiresApi(Build.VERSION_CODES.O)
        fun releaseAll() {
            freeEntries.forEach(::destroyRenderEntry)
            freeEntries.clear()
            inFlightEntries.values.forEach(::destroyRenderEntry)
            inFlightEntries.clear()
            allocatedEntryCount = 0
        }

        @RequiresApi(Build.VERSION_CODES.O)
        private fun createRenderEntry(targetEngine: Engine, config: BufferConfig): RenderEntry? {
            val hardwareBuffer = androidSdkVersionAtLeast(
                Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                `if` = {
                    HardwareBuffer.create(
                        config.width, config.height, config.format, 1,
                        HardwareBuffer.USAGE_GPU_COLOR_OUTPUT or
                                HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or
                                HardwareBuffer.USAGE_COMPOSER_OVERLAY
                    )
                },
                `else` = {
                    HardwareBuffer.create(
                        config.width, config.height, config.format, 1,
                        HardwareBuffer.USAGE_GPU_COLOR_OUTPUT or
                                HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE
                    )
                }
            ) ?: return null

            val internalFormat = toFilamentInternalFormat(config.format)
            if (internalFormat == null) {
                hardwareBuffer.close()
                return null
            }

            val texture = try {
                Texture.Builder()
                    .width(config.width)
                    .height(config.height)
                    .levels(1)
                    .sampler(Texture.Sampler.SAMPLER_2D)
                    .format(internalFormat)
                    .usage(Texture.Usage.COLOR_ATTACHMENT or Texture.Usage.SAMPLEABLE)
                    .external()
                    .build(targetEngine)
                    .also { it.setExternalImage(targetEngine, hardwareBuffer) }
            } catch (t: Throwable) {
                hardwareBuffer.close()
                return null
            }

            val renderTarget = try {
                RenderTarget.Builder()
                    .texture(RenderTarget.AttachmentPoint.COLOR, texture)
                    .build(targetEngine)
            } catch (t: Throwable) {
                targetEngine.destroyTexture(texture)
                hardwareBuffer.close()
                return null
            }

            return RenderEntry(hardwareBuffer, texture, renderTarget)
        }

        @RequiresApi(Build.VERSION_CODES.O)
        private fun destroyRenderEntry(entry: RenderEntry) {
            engine?.let { targetEngine ->
                targetEngine.destroyRenderTarget(entry.renderTarget)
                targetEngine.destroyTexture(entry.texture)
            }
            if (!entry.hardwareBuffer.isClosed) {
                entry.hardwareBuffer.close()
            }
        }

        @RequiresApi(Build.VERSION_CODES.O)
        private fun toFilamentInternalFormat(hardwareBufferFormat: Int): Texture.InternalFormat? =
            when (hardwareBufferFormat) {
                HardwareBuffer.RGBA_8888 -> Texture.InternalFormat.RGBA8
                HardwareBuffer.RGBX_8888 -> Texture.InternalFormat.RGBA8
                HardwareBuffer.RGB_888 -> Texture.InternalFormat.RGB8
                HardwareBuffer.RGB_565 -> Texture.InternalFormat.RGB565
                HardwareBuffer.RGBA_FP16 -> Texture.InternalFormat.RGBA16F
                HardwareBuffer.RGBA_1010102 -> Texture.InternalFormat.RGB10_A2
                else -> null
            }
    }

    /**
     *
     */
    @RequiresApi(Build.VERSION_CODES.O)
    private inner class RenderingTask(
        val renderEntry: RenderEntry
    ) : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            synchronized(vsync) {
                if (pendingRenderingTask == this) {
                    pendingRenderingTask = null
                }
            }

            renderFrame(renderEntry, frameTimeNanos)
        }
    }

    companion object {
        private const val TAG = "GalleryRenderingEngine"
        private const val BUFFER_COUNT = 3
    }

}
