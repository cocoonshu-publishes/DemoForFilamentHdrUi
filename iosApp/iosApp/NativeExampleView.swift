import Combine
import SwiftUI
import Shared

/// iOS 端原生 UI 示例：用 SwiftUI 写 UI，业务逻辑走 KMP 共享的 NativePageController。
///
/// 与 ComposeExampleView 不同，这里 UI 完全是 SwiftUI 原生，
/// 演示"原生 UI per platform"模式。
struct NativeExampleView: View {

    @StateObject private var model = NativePageViewModel()

    var body: some View {
        VStack(spacing: 16) {
            Text("iOS Native Example Page")
                .font(.title2)

            Text(model.status)
                .foregroundColor(.secondary)

            Text(model.title ?? "(no media loaded yet)")

            Button("Reload Random Media") {
                model.refresh(id: "ios-\(Int.random(in: 0...9999))")
            }
            .buttonStyle(.borderedProminent)
        }
        .padding()
        .onAppear { model.refresh(id: "initial") }
    }
}

@MainActor
final class NativePageViewModel: ObservableObject {

    private let controller = NativeExamplePageIosKt.makeNativePageController()

    @Published var status: String = "Idle"
    @Published var title: String? = nil

    func refresh(id: String) {
        Task {
            // KMP 把 suspend 函数桥接成 Swift async；refresh 是 suspend 函数返回 Bool。
            do {
                let ok = try await controller.refresh(id: id).boolValue
                status = ok ? "ok" : "DataAbility not registered"
                title = controller.current?.title
            } catch {
                status = "error: \(error.localizedDescription)"
            }
        }
    }
}
