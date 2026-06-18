package com.kmpabilities.foundation.libfilament.renderer

import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.Scene
import com.google.android.filament.View

/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - SceneRendering.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/6/4
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/6/4     1.0           create this module
 ******************************************************************************/
/**
 *
 */
interface SceneRendering {

    val engine: Engine

    val camera: Camera

    val presentationView: View

    val rootScene: Scene

    fun onCreateScene()

    fun onResize(width: Int, height: Int)

    fun onDrawFrame()

    fun onDestroyScene()
}

/**
 *
 */
internal abstract class FilamentSceneRendering : SceneRendering {

    var renderingAdapter: FilamentRenderingAdapterCtrl? = null

    var onGetEngine: () -> Engine? = { null }
    var onGetCamera: () -> Camera? = { null }
    var onGetScene: () -> Scene? = { null }
    var onGetView: () -> View? = { null }

    /**
     * 由渲染循环注入：场景内部因数据变更 / 滚动 / 贴图上传完成等需要重绘时调用，
     * 触发下一帧渲染（最终落到 [FilamentRenderingLoop.requestRender]）。
     */
    var onRequestRender: () -> Unit = {}

    override val engine: Engine get() = onGetEngine()!!
    override val camera: Camera get() = onGetCamera()!!
    override val rootScene: Scene get() = onGetScene()!!
    override val presentationView: View get() = onGetView()!!
}