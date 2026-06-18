/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - AndroidFilamentInstallConfigs.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/5/28
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/5/28     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.renderer

/**
 *
 */
internal class AndroidFilamentInstallManager {

    /**
     *
     */
    var onConfigsChanged: (InstallConfigs) -> Unit = {}

    /**
     *
     */
    val configs: InstallConfigs get() = _configs
    private val _configs = AndroidFilamentInstallConfigs()

    /**
     *
     */
    fun install(scope: InstallScope.() -> Unit) {
        _configs.apply(scope)
        onConfigsChanged(configs)
    }
}

/**
 *
 */
private class AndroidFilamentInstallConfigs : InstallScope {
    override var renderingSink: FilamentRenderingSink? = null
    override var renderingAdapter: FilamentRenderingAdapter? = null
}