/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - GalleryAndroidFilamentRenderer.kt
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
package com.kmpabilities.foundation.libfilament.renderer.galleryrenderer

import com.kmpabilities.foundation.libfilament.renderer.AndroidFilamentInstallManager
import com.kmpabilities.foundation.libfilament.renderer.FilamentPresentingLoop
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderer
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingAdapter
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingAdapterCtrl
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingLoop
import com.kmpabilities.foundation.libfilament.renderer.InstallScope
import com.kmpabilities.foundation.logger.Logger

/**
 *
 */
class GalleryAndroidFilamentRenderer : FilamentRenderer {

    private val installManager = AndroidFilamentInstallManager()
    private val renderingLoop = FilamentRenderingLoop(GallerySceneRendering())
    private val presentingLoop = FilamentPresentingLoop()

    init {
        installManager.onConfigsChanged = { configs ->
            Logger.d(TAG, "onConfigsChanged: sink=${configs.renderingSink != null}, adapter=${configs.renderingAdapter}")
            presentingLoop.renderingSink = configs.renderingSink
            renderingLoop.sceneRendering.renderingAdapter = configs.renderingAdapter as FilamentRenderingAdapterCtrl
        }
        presentingLoop.let {
            it.onPresentationCreated = {
                renderingLoop.createEngine()
            }
            it.onPresentationReconfiged = { pixelFormat, width, height ->
                renderingLoop.configurePresentSurface(pixelFormat, width, height)
            }
            it.onPresentationNeedRedraw = {
                renderingLoop.requestRender()
            }
            it.onPresentingBufferRetired = { buffer ->
                renderingLoop.recyclePresentingBuffer(buffer)
            }
            it.onPresentationDestroy = {
                renderingLoop.destroyEngine()
            }
        }
        renderingLoop.let {
            it.onRenderingFinished = { renderBuffer ->
                presentingLoop.requestRender(renderBuffer)
            }
        }
    }

    override fun install(scope: InstallScope.() -> Unit) =
        installManager.install(scope)

    companion object {
        private const val TAG = "GalleryAndroidFilamentRenderer"
    }
}
