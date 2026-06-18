import SwiftUI
import UIKit
import Shared

/// SwiftUI 中嵌入 KMP Compose Multiplatform 页面的 UIViewControllerRepresentable。
struct ComposeExampleView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        ComposeExampleViewControllerKt.makeComposeExampleViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        // no-op
    }
}
