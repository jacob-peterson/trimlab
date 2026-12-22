import simd

struct CameraTravel {
    private static let enoughMetres: Float = 1

    private var low = SIMD2<Float>(repeating: .infinity)
    private var high = SIMD2<Float>(repeating: -.infinity)

    var isEnough: Bool { simd_distance(low, high) >= Self.enoughMetres && low.x.isFinite }

    mutating func visit(_ camera: simd_float4x4) {
        let floorPosition = SIMD2(camera.columns.3.x, camera.columns.3.z)
        low = simd_min(low, floorPosition)
        high = simd_max(high, floorPosition)
    }
}
