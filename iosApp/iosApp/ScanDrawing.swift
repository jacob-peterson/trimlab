import SceneKit
import Shared

final class ScanDrawing: SCNNode {
    private static let dotRadius: CGFloat = 0.015
    private static let lineRadius: CGFloat = 0.004

    private let material: SCNMaterial = {
        let material = SCNMaterial()
        material.lightingModel = .constant
        material.diffuse.contents = UIColor(red: 1, green: 0.7, blue: 0, alpha: 1)
        return material
    }()

    private var dots: [SCNNode] = []
    private var lines: [SCNNode] = []

    func show(_ scan: WallScan) {
        SCNTransaction.begin()
        SCNTransaction.disableActions = true
        match(&dots, count: scan.taps.count) { SCNSphere(radius: Self.dotRadius) }
        match(&lines, count: scan.lines.count) { SCNCylinder(radius: Self.lineRadius, height: 1) }
        for (dot, tap) in zip(dots, scan.taps) {
            dot.simdPosition = SIMD3(tap)
        }
        for (line, ends) in zip(lines, scan.lines) {
            guard let from = ends.first, let to = ends.second else { continue }
            line.stretch(from: SIMD3(from), to: SIMD3(to))
        }
        SCNTransaction.commit()
    }

    private func match(_ nodes: inout [SCNNode], count: Int, shape: () -> SCNGeometry) {
        while nodes.count > count {
            nodes.removeLast().removeFromParentNode()
        }
        while nodes.count < count {
            let node = SCNNode(geometry: shape())
            node.geometry?.materials = [material]
            addChildNode(node)
            nodes.append(node)
        }
    }
}

private extension SCNNode {
    func stretch(from: SIMD3<Float>, to: SIMD3<Float>) {
        let length = simd_distance(from, to)
        isHidden = length == 0
        guard length > 0 else { return }
        simdPosition = (from + to) / 2
        simdOrientation = simd_quatf(from: [0, 1, 0], to: (to - from) / length)
        simdScale = [1, length, 1]
    }
}

extension SIMD3<Float> {
    init(_ point: Vec3) {
        self.init(Float(point.x), Float(point.y), Float(point.z))
    }
}

extension Vec3 {
    convenience init(_ vector: SIMD3<Float>) {
        self.init(x: Double(vector.x), y: Double(vector.y), z: Double(vector.z))
    }

    convenience init(_ column: SIMD4<Float>) {
        self.init(SIMD3(column.x, column.y, column.z))
    }
}
