package com.kmpabilities.business.composeexamplepage

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

/**
 * Android 端 ComposeExamplePage 的 Activity 包装，供 app 模块通过 Intent 拉起。
 */
class ComposeExampleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ComposeExamplePage() }
    }
}
