import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // 触发 KMP 侧的统一启动：注册 Lease + 注册所有能力描述符
        StartAppKt.startApp()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
