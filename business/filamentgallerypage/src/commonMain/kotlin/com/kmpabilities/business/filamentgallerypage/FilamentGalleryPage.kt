package com.kmpabilities.business.filamentgallerypage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kmpabilities.foundation.libfilament.FilamentBootstrap

/**
 * Compose Multiplatform 共享页面：Filament Gallery。
 *
 * 当前仅完成 [FilamentBootstrap] 的初始化与状态展示，后续将在该页面集成模型预览、
 * 材质画廊等基于 Filament 的 3D 渲染示例。
 */
@Composable
fun FilamentGalleryPage(
    modifier: Modifier = Modifier,
    viewModel: FilamentGalleryPageViewModel
) {
    var status by remember { mutableStateOf("Initializing Filament...") }

    LaunchedEffect(Unit) {
        status = runCatching {
            FilamentBootstrap.init()
            if (FilamentBootstrap.isSupported) {
                "Filament ready (v${FilamentBootstrap.version})"
            } else {
                "Filament not supported on this platform (stub v${FilamentBootstrap.version})"
            }
        }.getOrElse { t -> "Filament init failed: ${t.message}" }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        FilamentSurface(
            modifier = Modifier.fillMaxSize(),
            viewModel.galleryRenderingAdapter
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Filament Gallery", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Text(status, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Placeholder for the Filament-powered 3D gallery.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
