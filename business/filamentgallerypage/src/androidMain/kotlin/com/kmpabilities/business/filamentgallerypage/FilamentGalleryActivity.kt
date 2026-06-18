package com.kmpabilities.business.filamentgallerypage

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.kmpabilities.foundation.logger.Logger

/**
 * Android 端 FilamentGalleryPage 的 Activity 包装，供 app 模块通过 Intent 拉起。
 */
class FilamentGalleryActivity : ComponentActivity() {
    private val viewModel: FilamentGalleryPageViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHdrWindowMode()
        setContent { FilamentGalleryPage(viewModel = viewModel) }
    }

    private fun setupHdrWindowMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.colorMode = ActivityInfo.COLOR_MODE_HDR
        } else {
            Logger.e(TAG, "[setupHdrWindowMode] COLOR_MODE_HDR cannot support below Android O, " +
                    "current Android SDK API is ${Build.VERSION.SDK_INT}")
        }
    }

    companion object {
        private const val TAG = "FilamentGalleryActivity"
    }
}
