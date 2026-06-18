package com.kmpabilities.business.nativeexamplepage

import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/**
 * Android 原生 UI 示例：使用纯 View / 代码布局，演示"原生 UI per platform"模式。
 *
 * 业务逻辑在 commonMain 的 [NativePageController]，Android 端只负责 UI 与生命周期。
 */
class NativeExampleActivity : AppCompatActivity() {

    private val controller = NativePageController()
    private lateinit var status: TextView
    private lateinit var title: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        TextView(this).apply {
            text = "Android Native Example Page"
            textSize = 22f
        }.also(root::addView)

        status = TextView(this).apply {
            text = "Idle"
            setPadding(0, 24, 0, 24)
        }.also(root::addView)

        title = TextView(this).apply { text = "(no media loaded yet)" }.also(root::addView)

        Button(this).apply {
            text = "Reload Random Media"
            setOnClickListener {
                lifecycleScope.launch {
                    val ok = controller.refresh("native-${(0..9999).random()}")
                    status.text = if (ok) "ok" else "DataAbility not registered"
                    title.text = controller.current?.title ?: "(null)"
                }
            }
        }.also(root::addView)

        setContentView(root)

        lifecycleScope.launch {
            val ok = controller.refresh("initial")
            status.text = if (ok) "ok" else "DataAbility not registered"
            title.text = controller.current?.title ?: "(null)"
        }
    }
}
