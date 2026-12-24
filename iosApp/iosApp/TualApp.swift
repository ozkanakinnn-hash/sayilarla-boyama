import Shared
import SwiftUI

@main
struct TualIOSApp: App {
  @Environment(\.scenePhase) private var phase

  var body: some Scene {
    WindowGroup { ComposeRoot().ignoresSafeArea() }
      .onChange(of: phase) { value in
        if value != .active { MainViewControllerKt.saveNow() } // ilerleme arka plana geçerken yazılır
      }
  }
}

private struct ComposeRoot: UIViewControllerRepresentable {
  func makeUIViewController(context: Context) -> UIViewController { MainViewControllerKt.MainViewController() }
  func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
