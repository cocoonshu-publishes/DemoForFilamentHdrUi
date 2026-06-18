package com.kmpabilities.business.composeexamplepage

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * 暴露给 SwiftUI / UIKit 的 UIViewController：
 *
 * ```swift
 * struct ComposeExampleView: UIViewControllerRepresentable {
 *     func makeUIViewController(context: Context) -> UIViewController {
 *         ComposeExampleViewControllerKt.makeComposeExampleViewController()
 *     }
 *     func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
 * }
 * ```
 */
fun makeComposeExampleViewController(): UIViewController =
    ComposeUIViewController { ComposeExamplePage() }
