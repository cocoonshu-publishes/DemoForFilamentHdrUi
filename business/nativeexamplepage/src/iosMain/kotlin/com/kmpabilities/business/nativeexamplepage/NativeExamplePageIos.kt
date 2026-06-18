package com.kmpabilities.business.nativeexamplepage

/**
 * 暴露给 iOS 端 SwiftUI/UIKit 的工厂函数。
 *
 * Swift 端通过 `NativeExamplePageIosKt.makeNativePageController()` 拿到 controller，
 * 然后用纯 SwiftUI / UIKit 自由组合 UI。这是"原生 UI per platform"模式：
 * 业务逻辑共享在 commonMain，UI 各自原生实现。
 */
fun makeNativePageController(): NativePageController = NativePageController()
