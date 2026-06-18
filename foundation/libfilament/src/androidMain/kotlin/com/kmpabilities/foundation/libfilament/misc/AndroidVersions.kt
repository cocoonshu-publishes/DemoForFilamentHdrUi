/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - AndroidVersions.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/6/2
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/6/2     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.misc

import android.os.Build

/**
 *
 */
inline fun <T, R> T.androidSdkVersionAtLeast(version: Int, scope: T.() -> R) : R? =
    if (Build.VERSION.SDK_INT >= version) {
        scope()
    } else null

inline fun <T, R> T.androidSdkVersionAtLeast(version: Int, `if`: T.() -> R, `else`: T.() -> R) : R? =
    if (Build.VERSION.SDK_INT >= version) {
        `if`()
    } else `else`()

/**
 *
 */
inline fun <T, R> T.androidSdkVersionAtMost(version: Int, scope: T.() -> R): R? =
    if (Build.VERSION.SDK_INT <= version) {
        scope()
    } else null

inline fun <T, R> T.androidSdkVersionAtMost(version: Int, `if`: T.() -> R, `else`: T.() -> R): R? =
    if (Build.VERSION.SDK_INT <= version) {
        `if`()
    } else `else`()