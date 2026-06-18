/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - FilamentGalleryPageViewModel.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/6/3
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/6/3     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.business.filamentgallerypage

import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingAdapter

/**
 *
 */
expect class FilamentGalleryPageViewModel {

    /**
     *
     */
    val galleryRenderingAdapter: FilamentRenderingAdapter
}