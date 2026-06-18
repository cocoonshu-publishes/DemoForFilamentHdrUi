package com.kmpabilities.business.filamentgallerypage

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * 暴露给 SwiftUI / UIKit 的 UIViewController：
 *
 * ```swift
 * struct FilamentGalleryView: UIViewControllerRepresentable {
 *     func makeUIViewController(context: Context) -> UIViewController {
 *         FilamentGalleryViewControllerKt.makeFilamentGalleryViewController()
 *     }
 *     func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
 * }
 * ```
 */
fun makeFilamentGalleryViewController(): UIViewController =
    ComposeUIViewController { FilamentGalleryPage() }
