package com.kmpabilities.foundation.libfilament.renderer

import platform.UIKit.UIImage

/**
 *
 */
actual interface InstallScope

/**
 *
 */
actual interface FilamentRenderingSink

/**
 *
 */
interface IosRenderingImageData : FilamentRenderingAdapter.RenderingImageData {
    val data: UIImage
}