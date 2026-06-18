/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - FilamentSurface.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/5/21
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/5/21     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.business.filamentgallerypage

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingAdapter

@Composable
expect fun FilamentSurface(
   modifier: Modifier = Modifier,
   renderingAdapter: FilamentRenderingAdapter
)