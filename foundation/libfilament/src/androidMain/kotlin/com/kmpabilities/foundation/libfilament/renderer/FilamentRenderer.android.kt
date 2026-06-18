package com.kmpabilities.foundation.libfilament.renderer

import android.graphics.Bitmap
import android.view.SurfaceView

/**
 *
 */
actual interface InstallScope : InstallConfigs {
    override var renderingSink: FilamentRenderingSink?
    override var renderingAdapter: FilamentRenderingAdapter?
}

interface InstallConfigs {
    val renderingSink: FilamentRenderingSink?
    val renderingAdapter: FilamentRenderingAdapter?
}

/**
 *
 */
actual interface FilamentRenderingSink {
    var presentation: SurfaceView?
}

/**
 *
 */
interface AndroidRenderingImageData : FilamentRenderingAdapter.RenderingImageData {
    val data: Bitmap
}
//////////////////////// implementation ////////////////////////

/**
 *
 */
class AndroidFilamentRenderingSink : FilamentRenderingSink {
    override var presentation: SurfaceView? = null
}
