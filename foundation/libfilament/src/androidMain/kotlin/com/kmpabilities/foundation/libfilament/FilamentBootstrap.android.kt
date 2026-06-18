package com.kmpabilities.foundation.libfilament

import com.google.android.filament.Filament
import com.google.android.filament.gltfio.Gltfio
import com.google.android.filament.utils.Utils
import com.kmpabilities.foundation.libfilament.renderer.AndroidFilamentRenderingSink
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderer
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingSink
import com.kmpabilities.foundation.libfilament.renderer.galleryrenderer.GalleryAndroidFilamentRenderer
import com.kmpabilities.foundation.logger.Logger

private const val TAG = "FilamentBootstrap"

/**
 *
 */
actual object FilamentBootstrap {

    @Volatile
    private var initialized: Boolean = false
    private val lock = Any()

    actual val version: String = FILAMENT_LIB_VERSION

    actual val isSupported: Boolean = true

    actual fun init() {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            runCatching {
                Filament.init()
                Gltfio.init()
                Utils.init()
            }.onFailure { t ->
                Logger.e(TAG, "Filament native init failed", t)
                throw t
            }
            initialized = true
            Logger.i(TAG, "Filament initialized, version=$version")
        }
    }

    actual fun createRenderer(identity: FilamentRenderer.FilamentRendererName): FilamentRenderer =
        when (identity) {
            FilamentRenderer.FilamentRendererName.GALLERY -> {
                GalleryAndroidFilamentRenderer()
            }
            FilamentRenderer.FilamentRendererName.PHOTO -> {
                TODO("PhotoAndroidFilamentRenderer()")
            }
        }

    actual fun createRenderingSink(): FilamentRenderingSink =
        AndroidFilamentRenderingSink()
}
