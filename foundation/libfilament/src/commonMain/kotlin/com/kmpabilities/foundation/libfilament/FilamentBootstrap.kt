package com.kmpabilities.foundation.libfilament

import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderer
import com.kmpabilities.foundation.libfilament.renderer.FilamentRenderingSink

/**
 * Google Filament 接入门面（foundation 层）。
 *
 * 设计目标：
 *  - 提供跨平台一致的初始化入口，业务层无需关心各平台的库加载/版本差异；
 *  - Android 端封装官方 `com.google.android.filament:filament-android` 的 `Filament.init()` 等启动调用；
 *  - iOS 端目前为占位实现（Kotlin/Native 暂未通过 cinterop 接入 Filament.framework），
 *    后续可在 iosMain 通过 def 文件桥接 Filament 的 C++/Obj-C API。
 *
 * 使用方式：
 * ```kotlin
 * FilamentBootstrap.init()
 * if (FilamentBootstrap.isSupported) {
 *     // 使用 Engine/Scene/Renderer 等原生 API
 * }
 * ```
 */
expect object FilamentBootstrap {
    /** 当前 Filament 库版本号（来自 libs.versions.toml）。 */
    val version: String

    /** 当前平台是否已具备可用的 Filament 运行时。 */
    val isSupported: Boolean

    /**
     * 初始化 Filament 原生库。幂等：多次调用只生效一次。
     *
     * Android 端会触发 `com.google.android.filament.Filament.init()` 加载 `.so`；
     * iOS 端目前为 no-op。
     */
    fun init()

    /**
     *
     */
    fun createRenderer(identity: FilamentRenderer.FilamentRendererName): FilamentRenderer

    /**
     *
     */
    fun createRenderingSink(): FilamentRenderingSink
}
