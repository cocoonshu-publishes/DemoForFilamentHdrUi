package com.kmpabilities.foundation.logger

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSLog
import platform.Foundation.NSString
import platform.Foundation.create

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual object Logger {

    private fun log(level: String, tag: String, message: String, throwable: Throwable?) {
        val composed = buildString {
            append('[').append(level).append("] ")
            append(tag).append(" - ").append(message)
            if (throwable != null) {
                append('\n').append(throwable.stackTraceToString())
            }
        }
        // NSLog("%@", …) 需要 Objective-C 对象；Kotlin String 不能直接作为 %@ 参数，否则会 SIGSEGV。
        NSLog("%@", NSString.create(string = composed))
    }

    actual fun v(tag: String, message: String, throwable: Throwable?) = log("V", tag, message, throwable)
    actual fun d(tag: String, message: String, throwable: Throwable?) = log("D", tag, message, throwable)
    actual fun i(tag: String, message: String, throwable: Throwable?) = log("I", tag, message, throwable)
    actual fun w(tag: String, message: String, throwable: Throwable?) = log("W", tag, message, throwable)
    actual fun e(tag: String, message: String, throwable: Throwable?) = log("E", tag, message, throwable)
}
