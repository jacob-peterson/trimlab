import Shared
import SwiftUI
import UIKit

@main
struct TrimLabApp: App {
    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea()
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(scannerFactory: nil)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
