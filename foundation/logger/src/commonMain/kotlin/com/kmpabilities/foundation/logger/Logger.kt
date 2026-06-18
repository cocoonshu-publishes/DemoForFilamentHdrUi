package com.kmpabilities.foundation.logger

/**
 * 跨平台日志门面（脚手架示例，用于演示 KMP commonMain + androidMain + iosMain 三源码集协作）。
 *
 * 使用方式：
 * ```kotlin
 * Logger.d("AppTag", "hello")
 * ```
 *
 * 平台映射：
 *  - Android: android.util.Log
 *  - iOS:     NSLog
 */
expect object Logger {
    fun v(tag: String, message: String, throwable: Throwable? = null)
    fun d(tag: String, message: String, throwable: Throwable? = null)
    fun i(tag: String, message: String, throwable: Throwable? = null)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}
