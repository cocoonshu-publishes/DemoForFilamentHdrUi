/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - FilamentPresentingLoop.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/6/1
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/6/1     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer

import android.graphics.PixelFormat
import android.hardware.DataSpace
import android.hardware.HardwareBuffer
import android.os.Build
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.graphics.surface.SurfaceControlCompat
import com.kmpabilities.foundation.libfilament.misc.androidSdkVersionAtLeast
import com.kmpabilities.foundation.libfilament.misc.changable
import com.kmpabilities.foundation.logger.Logger
import kotlin.properties.Delegates

/**
 *
 */
internal class FilamentPresentingLoop {

    var onPresentationCreated: () -> Unit = {}

    var onPresentationReconfiged: (Int, Int, Int) -> Unit = { pixelFormat, width, height -> }

    var onPresentationNeedRedraw: () -> Unit = {}

    var onPresentationDestroy: () -> Unit = {}

    /**
     * 当一帧 HardwareBuffer 不再用于上屏（被新帧顶替、Surface 重建/销毁、上屏失败）时回调，
     * 由外部（FilamentRenderingLoop）负责把 buffer 归还到自己的池中。
     */
    var onPresentingBufferRetired: (HardwareBuffer) -> Unit = {}

    var renderingSink: FilamentRenderingSink? by Delegates.changable(null) { _, oldValue, newValue ->
        oldValue?.let { sink ->
            sink.presentation?.holder?.removeCallback(surfaceHolderCallback)
            androidSdkVersionAtLeast(Build.VERSION_CODES.O) {
                surfaceControl?.releaseActiveBuffer()
            }
        }
        newValue?.let { sink ->
            sink.presentation?.let { surfaceView ->
                // STEP1 HDR Headroom
                androidSdkVersionAtLeast(Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    surfaceView.setDesiredHdrHeadroom(1000f)
                }

                // STEP2 PixelFormat
                // 用 FP16(half float)做上屏缓冲：唯一能携带 >1.0(亮于 SDR 白)的格式。
                // RGBA_1010102 是 [0,1] 定点,无法表达 UHDR 的高光提亮,故这里改用 RGBA_F16。
                androidSdkVersionAtLeast(Build.VERSION_CODES.O,
                    `if` = {
                        surfaceView.holder.setFormat(PixelFormat.RGBA_F16)
                    },
                    `else` = {
                        surfaceView.holder.setFormat(PixelFormat.RGBA_8888)
                    }
                )

                // STEP3 Callback
                surfaceView.holder.addCallback(surfaceHolderCallback)
            }
        }
    }

    private var surfaceControl: SurfaceControl? = null

    private val surfaceHolderCallback = object : SurfaceHolder.Callback2 {
        override fun surfaceRedrawNeeded(holder: SurfaceHolder) {
            holder.ensureSurfaceHolder {
                onPresentationNeedRedraw()
            }
        }

        override fun surfaceCreated(holder: SurfaceHolder) {
             Logger.d(TAG, "surfaceCreated: holder=$holder, isCurrent=${holder == renderingSink?.presentation?.holder}")
             holder.ensureSurfaceHolder {
                 // createEngine() 已幂等（引擎离屏渲染、不绑定 Surface），可安全在每次 surfaceCreated 调用，
                 // 跨新旧 holder 替换复用同一引擎，不会泄漏。
                 onPresentationCreated()
                 androidSdkVersionAtLeast(Build.VERSION_CODES.Q) {
                     surfaceControl?.let { oldCtrl ->
                         if (oldCtrl.bindingSurfaceHolder != holder) {
                             oldCtrl.surfaceControl.release()
                             surfaceControl = null
                         }
                     }

                     renderingSink?.presentation?.let { surfaceView ->
                         surfaceControl = SurfaceControl(
                             surfaceControl = SurfaceControlCompat.Builder()
                                 .setParent(surfaceView)
                                 .setName("GLFrameBufferRendererTarget")
                                 .build(),
                             bindingSurfaceHolder = holder,
                             bindingSurfaceView = surfaceView
                         )
                     }
                 }
             }
        }

        override fun surfaceChanged(holder: SurfaceHolder, pixelFormat: Int, width: Int, height: Int) {
            Logger.d(TAG, "surfaceChanged: format=$pixelFormat, ${width}x$height, surfaceControl=${surfaceControl != null}")
            holder.ensureSurfaceHolder {
                surfaceControl?.surfacePixelFormat = pixelFormat
                onPresentationReconfiged(pixelFormat, width, height)
            }
        }

        override fun surfaceDestroyed(holder: SurfaceHolder) {
            // Demo不可靠新旧holder替换的泄露问题
            // onPresentationDestroy()
            androidSdkVersionAtLeast(Build.VERSION_CODES.Q) {
                surfaceControl?.let { oldCtrl ->
                    if (oldCtrl.bindingSurfaceHolder == holder) {
                        androidSdkVersionAtLeast(Build.VERSION_CODES.O) {
                            oldCtrl.releaseActiveBuffer()
                        }
                        oldCtrl.surfaceControl.release()
                        surfaceControl = null
                    }
                }
            }
        }

        private fun <R> SurfaceHolder.ensureSurfaceHolder(scope: (SurfaceHolder) -> R): R? {
            return if (this == renderingSink?.presentation?.holder) scope(this) else null
        }
    }

    fun requestRender(presentingBuffer: HardwareBuffer) {
        val ctrl = surfaceControl
        if (ctrl == null) {
            // 没有可上屏的 SurfaceControl，把 buffer 直接退回池中，避免泄漏。
            Logger.w(TAG, "present: surfaceControl null, buffer retired without showing")
            onPresentingBufferRetired(presentingBuffer)
            return
        }
        // ctrl 仅在 Q+ 创建，故此处一定满足 SurfaceControlCompat 的 API 要求。
        androidSdkVersionAtLeast(Build.VERSION_CODES.Q) {
            ctrl.activePresentingBuffer = presentingBuffer
            SurfaceControlCompat.Transaction().apply {
                setBuffer(ctrl.surfaceControl, presentingBuffer) { releaseFence ->
                    // 合成器已不再使用该 buffer：关闭 release fence 并把 buffer 归还到渲染侧的池。
                    runCatching { releaseFence.close() }
                    onPresentingBufferRetired(presentingBuffer)
                }
                setVisibility(ctrl.surfaceControl, true)
                // FP16 缓冲按 scRGB-linear(extended range)解释：1.0=SDR 白,>1.0=亮于白的 HDR。
                androidSdkVersionAtLeast(Build.VERSION_CODES.TIRAMISU) {
                    setDataSpace(ctrl.surfaceControl, DataSpace.DATASPACE_SCRGB_LINEAR)
                }
                // 告知合成器本帧的最大 HDR/SDR 倍率,使 >1.0 的像素真正被提亮(API 34+)。
                androidSdkVersionAtLeast(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    setExtendedRangeBrightness(ctrl.surfaceControl, HDR_MAX_RATIO, HDR_MAX_RATIO)
                }
                commit()
            }
            Logger.d(TAG, "present: transaction committed (setBuffer + dataSpace + extendedRange)")
        }
    }

    /**
     *
     */
    private inner class SurfaceControl(
        val surfaceControl: SurfaceControlCompat,
        val bindingSurfaceHolder: SurfaceHolder,
        val bindingSurfaceView: SurfaceView
    ) {
        var surfacePixelFormat: Int = 0
        var activePresentingBuffer: HardwareBuffer? = null

        /**
         * 释放当前在屏的 HardwareBuffer 引用：仅做"退役"通知，由外部池负责真正回收/关闭。
         */
        fun releaseActiveBuffer() {
            val previous = activePresentingBuffer ?: return
            activePresentingBuffer = null
            onPresentingBufferRetired(previous)
        }
    }

    companion object {
        private const val TAG = "FilamentPresentingLoop"

        /**
         * 缩略图数字的最大提亮倍率(相对 SDR 白)。需与 ViewModel 侧 Gainmap.setRatioMax 保持一致,
         * 既作为本帧声明给合成器的 HDR/SDR 上限,也是 desiredRatio 的取值。
         */
        private const val HDR_MAX_RATIO = 4.0f
    }
}
