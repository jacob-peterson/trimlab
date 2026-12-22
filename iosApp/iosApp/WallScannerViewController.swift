import ARKit
import Shared
import UIKit

final class WallScannerViewController: UIViewController {
    private let sceneView = ARSCNView()
    private let coaching = ARCoachingOverlayView()
    private let controls = ScannerControls()
    private var onResult: ((any ScanResult) -> Void)?

    init(onResult: @escaping (any ScanResult) -> Void) {
        self.onResult = onResult
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is unavailable")
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        sceneView.session.delegate = self
        coaching.session = sceneView.session
        coaching.delegate = self
        coaching.goal = .verticalPlane
        view.addFilling(sceneView)
        view.addFilling(coaching)
        view.addFilling(controls)
        controls.onCancel = { [weak self] in self?.finish(ScanResultCancelled.shared) }
        updateControls()
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        UIApplication.shared.isIdleTimerDisabled = true
        let configuration = ARWorldTrackingConfiguration()
        configuration.planeDetection = [.horizontal, .vertical]
        sceneView.session.run(configuration)
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        UIApplication.shared.isIdleTimerDisabled = false
        sceneView.session.pause()
    }

    private func updateControls() {
        controls.prompt = coaching.isActive ? nil : sceneView.session.currentFrame?.camera.trackingState.prompt
    }

    private func finish(_ result: any ScanResult) {
        onResult?(result)
        onResult = nil
    }
}

extension WallScannerViewController: ARSessionDelegate {
    func session(_ session: ARSession, cameraDidChangeTrackingState camera: ARCamera) {
        updateControls()
    }

    func session(_ session: ARSession, didFailWithError error: Error) {
        let cameraRefused = (error as? ARError)?.code == .cameraUnauthorized
        finish(ScanResultFailed(reason: cameraRefused ? .cameraBlocked : .arUnavailable))
    }

    func sessionShouldAttemptRelocalization(_ session: ARSession) -> Bool {
        true
    }
}

extension WallScannerViewController: ARCoachingOverlayViewDelegate {
    func coachingOverlayViewWillActivate(_ coachingOverlayView: ARCoachingOverlayView) {
        updateControls()
    }

    func coachingOverlayViewDidDeactivate(_ coachingOverlayView: ARCoachingOverlayView) {
        updateControls()
    }
}

private extension ARCamera.TrackingState {
    var prompt: String? {
        switch self {
        case .normal: nil
        case .notAvailable: "Hold still for a moment"
        case .limited(.insufficientFeatures): "Point at a part of the wall with some detail and light"
        case .limited(.excessiveMotion): "Move your phone more slowly"
        case .limited(.relocalizing): "Point at the part of the wall you scanned before"
        case .limited: "Hold still for a moment"
        }
    }
}

private extension UIView {
    func addFilling(_ child: UIView) {
        child.frame = bounds
        child.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        addSubview(child)
    }
}
