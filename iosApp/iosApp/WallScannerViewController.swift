import ARKit
import Shared
import UIKit

final class WallScannerViewController: UIViewController {
    private let sceneView = ARSCNView()
    private let coaching = ARCoachingOverlayView()
    private let controls = ScannerControls()
    private let drawing = ScanDrawing()
    private var travel = CameraTravel()
    private var sightlines: [Sightline] = []
    private var scan = WallScan.empty {
        didSet {
            drawing.show(scan)
            updateControls()
        }
    }
    private var measured: WallPoints?
    private var isWallInView = false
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
        sceneView.delegate = self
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
        controls.onAddOpening = { [weak self] in self?.addOpening() }
        controls.onDone = { [weak self] in self?.offerPhoto() }
        controls.onBack = { [weak self] in self?.returnToTaps() }
        controls.onSkip = { [weak self] in self?.finishMeasuring(with: nil) }
        controls.onShoot = { [weak self] in self?.takePhoto() }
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
              travel.isEnough,
              scan.next != nil,
              let query = sceneView.raycastQuery(
                  from: gesture.location(in: sceneView),
                  allowing: .existingPlaneInfinite,
                  alignment: .vertical
              )
        else { return }
        let taken = sightlines + [Sightline(query)]
        guard let fitted = WallScan.empty.fitted(to: planes, along: taken) else { return }
        sightlines = taken
        scan = fitted
    }

    private func undo() {
        let undone = scan.undo()
        sightlines = Array(sightlines.prefix(undone.taps.count))
        scan = undone
        refit()
    }

    private func addOpening() {
        scan = scan.addOpening()
    }

    private func refit() {
        guard !sightlines.isEmpty, let fitted = scan.fitted(to: planes, along: sightlines) else { return }
        scan = fitted
    }

    private var planes: [ARPlaneAnchor] {
        (sceneView.session.currentFrame?.anchors ?? []).compactMap { $0 as? ARPlaneAnchor }
    }

    private func offerPhoto() {
        measured = scan.points
        isWallInView = false
        updateControls()
    }

    private func returnToTaps() {
        measured = nil
        updateControls()
    }

    private func takePhoto() {
        guard let photo = photographer?.takePhoto() else { return }
        finishMeasuring(with: photo)
    }

    private func finishMeasuring(with photo: WallPhoto?) {
        guard let measured else { return }
        finish(ScanResultMeasured(points: measured, photo: photo))
    }

    private var photographer: WallPhotographer? {
        guard let frame = sceneView.session.currentFrame,
              case .normal = frame.camera.trackingState,
              let points = scan.points
        else { return nil }
        return WallPhotographer(frame: frame, wall: points)
    }

    private func checkWallIsInView() {
        guard measured != nil else { return }
        let inView = photographer?.isWallInView == true
        guard inView != isWallInView else { return }
        isWallInView = inView
        updateControls()
    }

    private func updateControls() {
        let trouble = sceneView.session.currentFrame?.camera.trackingState.prompt
        let step = if measured != nil {
            isWallInView
                ? "Take a photo to see your trim in the room"
                : "For a photo of the wall, step back until all four corners are in view"
        } else {
            travel.isEnough ? scan.prompt : "Step to the left, then to the right, facing the wall"
        }
        controls.prompt = coaching.isActive ? nil : trouble ?? step
        controls.canUndo = scan.canUndo
        controls.canAddOpening = scan.canAddOpening
        controls.canFinish = scan.points != nil
        controls.isTakingPhoto = measured != nil
        controls.canShoot = isWallInView
    }

    private func finish(_ result: any ScanResult) {
        onResult?(result)
        onResult = nil
    }
}

extension WallScannerViewController: ARSCNViewDelegate {
    func renderer(_ renderer: any SCNSceneRenderer, didAdd node: SCNNode, for anchor: ARAnchor) {
        guard let plane = anchor as? ARPlaneAnchor else { return }
        node.addChildNode(PlaneGrid(plane))
    }

    func renderer(_ renderer: any SCNSceneRenderer, didUpdate node: SCNNode, for anchor: ARAnchor) {
        guard let plane = anchor as? ARPlaneAnchor else { return }
        node.childNodes.compactMap { $0 as? PlaneGrid }.forEach { $0.cover(plane) }
    }
}

extension WallScannerViewController: ARSessionDelegate {
    func session(_ session: ARSession, cameraDidChangeTrackingState camera: ARCamera) {
        updateControls()
    }

    func session(_ session: ARSession, didUpdate frame: ARFrame) {
        checkWallIsInView()
        guard !travel.isEnough, case .normal = frame.camera.trackingState else { return }
        travel.visit(frame.camera.transform)
        if travel.isEnough { updateControls() }
    }

    func session(_ session: ARSession, didUpdate anchors: [ARAnchor]) {
        refit()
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
        switch next {
        case let tap as WallTap: tap.prompt
        case let tap as OpeningTap: tap.prompt
        default: "Add doors and windows, or tap Done"
        }
    }
}

private extension WallTap {
    var prompt: String {
        switch self {
        case .left: "Tap the wall's left edge"
        case .right: "Tap the wall's right edge"
        case .floor: "Tap where the wall meets the floor"
        default: "Tap where the wall meets the ceiling"
        }
    }
}

private extension OpeningTap {
    var prompt: String {
        switch self {
        case .topLeft: "Tap the opening's top left corner"
        case .topRight: "Tap its top right corner"
        case .bottomRight: "Tap its bottom right corner"
        default: "Tap its bottom left corner"
        }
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
