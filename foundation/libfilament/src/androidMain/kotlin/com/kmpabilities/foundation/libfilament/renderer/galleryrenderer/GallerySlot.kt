/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - GallerySlot.kt
 * Description: 画廊单个格子的可视资源（Entity / MaterialInstance / Texture）与加载状态。
 *
 * Version: 1.0
 * Date: 2026/6/4
 * Author: Cocoonshu
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer.galleryrenderer

import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.android.TextureHelper
import com.kmpabilities.foundation.libfilament.misc.androidSdkVersionAtLeast
import com.kmpabilities.foundation.libfilament.renderer.AndroidRenderingImageData
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingAdapterCtrl
import com.kmpabilities.foundation.logger.Logger

/**
 * 表示画廊中一个格子的全部 Filament 可视资源：一个共享四边形的 renderable entity、
 * 一个独立的 [MaterialInstance]、以及当前显示的 [Texture]（placeholder 或缩略图）。
 *
 * 缩略图通过 [loadThumbnailIfNeeded] 异步上传；上传完成回调里才 `returnBack()` 归还
 * Bitmap 并切换纹理，避免在 GPU 拷贝完成前回收数据导致花屏。
 */
internal class GallerySlot(
    val index: Int,
    private val engine: Engine,
    private val scene: Scene,
    private val geometry: GalleryQuadGeometry,
    private val materialInstance: MaterialInstance,
    private val uploadHandler: Handler,
    private val onNeedRender: () -> Unit
) {

    val entity: Int = EntityManager.get().create()

    private var baseTexture: Texture? = null
    private var gainTexture: Texture? = null
    private var disposed: Boolean = false
    private var thumbnailRequested: Boolean = false

    private val sampler = TextureSampler(
        TextureSampler.MinFilter.LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE
    )

    /** 用 placeholder 位图初始化纹理与 renderable，并加入场景。 */
    fun init(placeholder: Bitmap) {
        val placeholderTexture = GalleryTextures.createTexture(engine, placeholder)
        baseTexture = placeholderTexture
        TextureHelper.setBitmap(engine, placeholderTexture, 0, placeholder, uploadHandler) {
            Logger.v(TAG, "slot[$index]: placeholder texture uploaded")
            placeholder.recycle()
            // placeholder 上传完成后也请求一次重绘，否则首帧可能在贴图就绪前渲染成空白。
            if (!disposed) onNeedRender()
        }
        // placeholder 无 gainmap：两个采样器都绑到 base（gainMap 必须有效绑定，否则材质校验失败），
        // 并关闭增益。
        materialInstance.setParameter("baseMap", placeholderTexture, sampler)
        materialInstance.setParameter("gainMap", placeholderTexture, sampler)
        materialInstance.setParameter("gainMaxRatio", 1.0f, 1.0f, 1.0f)
        materialInstance.setParameter("hdrWeight", 1.0f)
        materialInstance.setParameter("hasGainmap", 0)

        RenderableManager.Builder(1)
            .boundingBox(
                Box(0f, 0f, 0f, geometry.halfExtent, geometry.halfExtent, geometry.halfExtent)
            )
            .geometry(
                0, geometry.primitiveType,
                geometry.vertexBuffer, geometry.indexBuffer, 0, geometry.indexCount
            )
            .material(0, materialInstance)
            .culling(false)
            .castShadows(false)
            .receiveShadows(false)
            .build(engine, entity)

        engine.transformManager.create(entity)
        scene.addEntity(entity)
    }

    fun setTransform(matrix: FloatArray) {
        val transformManager = engine.transformManager
        val instance = transformManager.getInstance(entity)
        if (instance != 0) {
            transformManager.setTransform(instance, matrix)
        }
    }

    /**
     * 第一次进入缓冲区时向 adapter 取一次缩略图并异步上传；幂等，不会重复请求。
     */
    fun loadThumbnailIfNeeded(adapter: FilamentRenderingAdapterCtrl) {
        if (thumbnailRequested || disposed) return
        thumbnailRequested = true

        val receipt = adapter.onGetSlotThumbnail(index)
        val bitmap = (receipt.payload as? AndroidRenderingImageData)?.data
        if (bitmap == null) {
            Logger.w(TAG, "slot[$index]: thumbnail payload is null, keep placeholder")
            receipt.returnBack()
            return
        }

        // base 图像携带的 gainmap（API 34+）：内容图作为第二张纹理，ratioMax 作为提亮上限。
        val gainmapContents: Bitmap? =
            androidSdkVersionAtLeast(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) { bitmap.gainmap?.gainmapContents }
        val gainMaxRatio: FloatArray? =
            androidSdkVersionAtLeast(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) { bitmap.gainmap?.ratioMax }

        val newBase = GalleryTextures.createTexture(engine, bitmap)
        val newGain = gainmapContents?.let { GalleryTextures.createTexture(engine, it) }

        // base 与 gain 两张纹理各自异步上传；两者都拷贝完成后才归还 receipt 并切换绑定，
        // 否则可能在 GPU 拷贝前回收 bitmap（gain 内容图随 base bitmap 一起被回收）导致花屏。
        val pending = intArrayOf(if (newGain != null) 2 else 1)
        val onUploaded: () -> Unit = {
            pending[0]--
            if (pending[0] == 0) {
                receipt.returnBack()
                if (disposed) {
                    engine.destroyTexture(newBase)
                    newGain?.let(engine::destroyTexture)
                } else {
                    val previousBase = baseTexture
                    val previousGain = gainTexture
                    baseTexture = newBase
                    gainTexture = newGain
                    materialInstance.setParameter("baseMap", newBase, sampler)
                    // gainMap 采样器必须始终绑定到有效纹理；无 gainmap 时回退绑 base 并关闭增益。
                    materialInstance.setParameter("gainMap", newGain ?: newBase, sampler)
                    if (newGain != null && gainMaxRatio != null && gainMaxRatio.size >= 3) {
                        materialInstance.setParameter(
                            "gainMaxRatio", gainMaxRatio[0], gainMaxRatio[1], gainMaxRatio[2]
                        )
                        materialInstance.setParameter("hasGainmap", 1)
                    } else {
                        materialInstance.setParameter("gainMaxRatio", 1.0f, 1.0f, 1.0f)
                        materialInstance.setParameter("hasGainmap", 0)
                    }
                    materialInstance.setParameter("hdrWeight", 1.0f)
                    previousBase?.let(engine::destroyTexture)
                    previousGain?.let(engine::destroyTexture)
                    Logger.v(TAG, "slot[$index]: thumbnail uploaded & bound (gainmap=${newGain != null})")
                    onNeedRender()
                }
            }
        }

        TextureHelper.setBitmap(engine, newBase, 0, bitmap, uploadHandler) { onUploaded() }
        if (newGain != null) {
            TextureHelper.setBitmap(engine, newGain, 0, gainmapContents, uploadHandler) { onUploaded() }
        }
    }

    fun dispose() {
        if (disposed) return
        disposed = true

        scene.removeEntity(entity)
        engine.renderableManager.destroy(entity)
        val transformManager = engine.transformManager
        if (transformManager.getInstance(entity) != 0) {
            transformManager.destroy(entity)
        }
        EntityManager.get().destroy(entity)
        engine.destroyMaterialInstance(materialInstance)
        baseTexture?.let(engine::destroyTexture)
        baseTexture = null
        gainTexture?.let(engine::destroyTexture)
        gainTexture = null
    }

    companion object {
        private const val TAG = "GallerySlot"
    }
}
