import ARKit
import Shared

final class ARWallScannerFactory: WallScannerFactory {
    var isSupported: Bool { ARWorldTrackingConfiguration.isSupported }

    func makeScanner(onResult: @escaping (any ScanResult) -> Void) -> UIViewController {
        WallScannerViewController(onResult: onResult)
    }
}
