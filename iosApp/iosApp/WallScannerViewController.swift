import ARKit
import Shared
import UIKit

final class WallScannerViewController: UIViewController {
    private let sceneView = ARSCNView()
    private let coaching = ARCoachingOverlayView()
    private let controls = ScannerControls()
    private let drawing = ScanDrawing()
    private var scan = WallScan(taps: [], wallNormal: nil, openingStarted: false) {
        didSet {
            drawing.show(scan)
            updateControls()
        }
    }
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
        sceneView.scene.rootNode.addChildNode(drawing)
        sceneView.addGestureRecognizer(UITapGestureRecognizer(target: self, action: #selector(placeTap)))
        controls.onCancel = { [weak self] in self?.finish(ScanResultCancelled.shared) }
        controls.onUndo = { [weak self] in self?.undo() }
        controls.onDone = { [weak self] in self?.finishMeasuring() }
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

    @objc private func placeTap(_ gesture: UITapGestureRecognizer) {
        guard case .normal = sceneView.session.currentFrame?.camera.trackingState,
              let tap = scan.next as? WallTap,
              let query = sceneView.raycastQuery(
                  from: gesture.location(in: sceneView),
                  allowing: .existingPlaneGeometry,
                  alignment: tap.onWall ? .vertical : .any
              )
        else { return }
        let hit = sceneView.session.raycast(query).first?.worldTransform
        if tap == .left {
            guard let hit else { return }
            scan = scan.startWall(point: Vec3(hit.columns.3), normal: Vec3(hit.columns.1))
        } else if let point = hit.map({ Vec3($0.columns.3) }) ?? scan.onWall(query) {
            scan = scan.tap(point: point)
        }
    }

    private func undo() {
        scan = scan.undo()
    }

    private func finishMeasuring() {
        guard let points = scan.points else { return }
        finish(ScanResultMeasured(points: points))
    }

    private func updateControls() {
        let trouble = sceneView.session.currentFrame?.camera.trackingState.prompt
        controls.prompt = coaching.isActive ? nil : trouble ?? scan.prompt
        controls.canUndo = scan.canUndo
        controls.canFinish = scan.points != nil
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

private extension WallScan {
    var prompt: String {
        switch next as? WallTap {
        case .left: "Tap the wall's left edge"
        case .right: "Tap the wall's right edge"
        case .floor: "Tap where the wall meets the floor"
        case .ceiling: "Tap where the wall meets the ceiling"
        default: "Tap Done to use these measurements"
        }
    }

    func onWall(_ query: ARRaycastQuery) -> Vec3? {
        onWall(rayOrigin: Vec3(query.origin), rayDirection: Vec3(query.direction))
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
