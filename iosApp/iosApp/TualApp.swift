import Shared
import SwiftUI

@main
struct TualIOSApp: App {
  @Environment(\.scenePhase) private var phase

  var body: some Scene {
    WindowGroup { ComposeRoot().ignoresSafeArea() }
      .onChange(of: phase) { value in
        switch value {
        case .background: MainViewControllerKt.onBackground() // ilerleme yazılır
        case .active: MainViewControllerKt.onForeground() // reklamlı sürümde dönüş reklamı
        default: break
        }
      }
  }
}

private struct ComposeRoot: UIViewControllerRepresentable {
  func makeUIViewController(context: Context) -> UIViewController {
    #if canImport(GoogleMobileAds)
      return MainViewControllerKt.MainViewController(ads: AdMobBridge())
    #else
      return MainViewControllerKt.MainViewController(ads: nil)
    #endif
  }
  func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
