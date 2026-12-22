import ARKit

final class PlaneGrid: SCNNode {
    private static let spacing: CGFloat = 0.1

    private static let dot = UIGraphicsImageRenderer(size: CGSize(width: 64, height: 64)).image { context in
        UIColor.white.setFill()
        context.cgContext.fillEllipse(in: CGRect(x: 27, y: 27, width: 10, height: 10))
    }

    private let sheet = SCNPlane()

    convenience init(_ anchor: ARPlaneAnchor) {
        self.init()
        let material = SCNMaterial()
        material.lightingModel = .constant
        material.diffuse.contents = Self.dot
        material.diffuse.wrapS = .repeat
        material.diffuse.wrapT = .repeat
        material.diffuse.mipFilter = .linear
        material.isDoubleSided = true
        material.writesToDepthBuffer = false
        sheet.materials = [material]
        let flat = SCNNode(geometry: sheet)
        flat.eulerAngles.x = -.pi / 2
        flat.renderingOrder = -1
        addChildNode(flat)
        cover(anchor)
    }

    func cover(_ anchor: ARPlaneAnchor) {
        sheet.width = CGFloat(anchor.planeExtent.width)
        sheet.height = CGFloat(anchor.planeExtent.height)
        sheet.firstMaterial?.diffuse.contentsTransform = SCNMatrix4MakeScale(
            Float(sheet.width / Self.spacing),
            Float(sheet.height / Self.spacing),
            1
        )
        simdPosition = anchor.center
        eulerAngles.y = anchor.planeExtent.rotationOnYAxis
    }
}
