import ARKit
import Shared

extension WallScan {
    static func fitting(_ sightlines: [ARRaycastQuery], to planes: [ARPlaneAnchor]) -> WallScan? {
        planes
            .filter { $0.alignment == .vertical }
            .compactMap { plane in plane.points(along: sightlines).map { (plane, $0) } }
            .min { $0.0.overshoot(of: $0.1) < $1.0.overshoot(of: $1.1) }
            .flatMap { plane, points in
                guard let first = points.first else { return nil }
                return points.dropFirst().reduce(empty.startWall(point: first, normal: plane.normal)) {
                    $0.tap(point: $1)
                }
            }
    }

    static var empty: WallScan { WallScan(taps: [], wallNormal: nil, openingStarted: false) }
}

private extension ARPlaneAnchor {
    var normal: Vec3 { Vec3(transform.columns.1) }

    func points(along sightlines: [ARRaycastQuery]) -> [Vec3]? {
        let wall = WallScan.empty.startWall(point: Vec3(transform.columns.3), normal: normal)
        let points = sightlines.compactMap {
            wall.onWall(rayOrigin: Vec3($0.origin), rayDirection: Vec3($0.direction))
        }
        return points.count == sightlines.count ? points : nil
    }

    func overshoot(of points: [Vec3]) -> Float {
        let turn = simd_float4x4(simd_quatf(angle: planeExtent.rotationOnYAxis, axis: [0, 1, 0]))
        var patch = transform
        patch.columns.3 = transform * SIMD4(center, 1)
        let toPatch = (patch * turn).inverse
        return points.reduce(0) { total, point in
            let local = toPatch * SIMD4(SIMD3<Float>(point), 1)
            let outside = SIMD2(abs(local.x) - planeExtent.width / 2, abs(local.z) - planeExtent.height / 2)
            return total + simd_length(simd_max(outside, .zero))
        }
    }
}
