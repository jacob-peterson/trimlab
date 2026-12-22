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

    func show(_ scan: WallScan) {
        childNodes.forEach { $0.removeFromParentNode() }
        scan.taps.forEach { addChildNode(dot(at: SIMD3($0))) }
        for line in scan.lines {
            guard let from = line.first, let to = line.second, from != to else { continue }
            addChildNode(self.line(from: SIMD3(from), to: SIMD3(to)))
        }
    }

    private func dot(at point: SIMD3<Float>) -> SCNNode {
        let node = SCNNode(geometry: SCNSphere(radius: Self.dotRadius))
        node.geometry?.materials = [material]
        node.simdPosition = point
        return node
    }

    private func line(from: SIMD3<Float>, to: SIMD3<Float>) -> SCNNode {
        let length = simd_distance(from, to)
        let node = SCNNode(geometry: SCNCylinder(radius: Self.lineRadius, height: CGFloat(length)))
        node.geometry?.materials = [material]
        node.simdPosition = (from + to) / 2
        node.simdOrientation = simd_quatf(from: [0, 1, 0], to: (to - from) / length)
        return node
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
