import ARKit
import Shared

extension WallScan {
    static var empty: WallScan { WallScan(taps: [], wallNormal: nil, openingStarted: false) }

    func fitted(to planes: [ARPlaneAnchor], along sightlines: [Sightline]) -> WallScan? {
        fittedTo(patches: planes.filter { $0.alignment == .vertical }.map(WallPatch.init), sightlines: sightlines)
    }
}

extension Sightline {
    convenience init(_ query: ARRaycastQuery) {
        self.init(origin: Vec3(query.origin), direction: Vec3(query.direction))
    }
}

private extension WallPatch {
    convenience init(_ plane: ARPlaneAnchor) {
        let turn = simd_float4x4(simd_quatf(angle: plane.planeExtent.rotationOnYAxis, axis: [0, 1, 0]))
        self.init(
            center: Vec3(plane.transform * SIMD4(plane.center, 1)),
            normal: Vec3(plane.transform.columns.1),
            across: Vec3((plane.transform * turn).columns.0),
            width: Double(plane.planeExtent.width),
            height: Double(plane.planeExtent.height)
        )
    }
}
