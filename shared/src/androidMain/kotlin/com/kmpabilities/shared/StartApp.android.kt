package com.kmpabilities.shared

/**
 * Android 端无需 KSP 生成 Lease——AbilityRegistry 在 androidMain 走 JVM Proxy 路径。
 */
internal actual fun initIosLeases() {
    // no-op on Android
}
