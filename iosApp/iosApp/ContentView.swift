import SwiftUI

struct ContentView: View {
    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                Text("KMP Abilities Demo")
                    .font(.title)

                NavigationLink("Open Compose Example Page") {
                    ComposeExampleView()
                        .ignoresSafeArea()
                }

                NavigationLink("Open Native Example Page") {
                    NativeExampleView()
                }
            }
            .padding()
        }
    }
}

#Preview {
    ContentView()
}
