package com.kmpabilities.foundation.libfilament

import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderer
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingSink
import com.kmpabilities.foundation.logger.Logger

private const val TAG = "FilamentBootstrap"

/**
 * iOS 端占位实现：
 *  - Google Filament 在 iOS 上以 `Filament.framework` 形式发布，目前 Kotlin/Native 端尚未通过
 *    cinterop 接入；接入完成前 [isSupported] = false，[init] 仅记录日志。
 *  - 调用方在使用 3D 能力前应先检查 [isSupported]，业务层可据此渲染降级 UI。
 */
actual object FilamentBootstrap {

    actual val version: String = FILAMENT_LIB_VERSION

    actual val isSupported: Boolean = false

    actual fun init() {
        Logger.w(TAG, "FilamentBootstrap.init() on iOS is a no-op until cinterop binding is wired up")
    }

    actual fun createRenderer(identity: FilamentRenderer.FilamentRendererName): FilamentRenderer {
        TODO("Not yet implemented")
    }

    actual fun createRenderingSink(): FilamentRenderingSink {
        TODO("Not yet implemented")
    }
}
