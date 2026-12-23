import ARKit
import CoreImage
import Shared

struct WallPhotographer {
    private static let context = CIContext()
    private static let quality = 0.95

    private let frame: ARFrame
    private let camera: PhotoCamera
    private let corners: WallCorners

    init(frame: ARFrame, wall: WallPoints) {
        self.frame = frame
        camera = PhotoCamera(frame.camera)
        corners = wall.corners
    }

    var isWallInView: Bool { camera.onPhoto(corners: corners)?.areInView == true }

    func takePhoto() -> WallPhoto? {
        let turns = camera.turnsToUpright
        guard let onPhoto = camera.turnedClockwise(quarterTurns: turns).onPhoto(corners: corners),
              onPhoto.areInView,
              let jpeg = jpeg(turnedClockwise: Int(turns))
        else { return nil }
        return JpegDataKt.wallPhoto(jpeg: jpeg, corners: onPhoto)
    }

    private func jpeg(turnedClockwise turns: Int) -> Data? {
        let orientations: [CGImagePropertyOrientation] = [.up, .right, .down, .left]
        return Self.context.jpegRepresentation(
            of: CIImage(cvPixelBuffer: frame.capturedImage).oriented(orientations[turns]),
            colorSpace: CGColorSpace(name: CGColorSpace.sRGB)!,
            options: [CIImageRepresentationOption(rawValue: kCGImageDestinationLossyCompressionQuality as String): Self.quality]
        )
    }
}

private extension PhotoCamera {
    convenience init(_ camera: ARCamera) {
        let lens = camera.intrinsics
        self.init(
            place: Vec3(camera.transform.columns.3),
            right: Vec3(camera.transform.columns.0),
            up: Vec3(camera.transform.columns.1),
            lens: Lens(
                focalX: Double(lens.columns.0.x),
                focalY: Double(lens.columns.1.y),
                centerX: Double(lens.columns.2.x),
                centerY: Double(lens.columns.2.y),
                width: camera.imageResolution.width,
                height: camera.imageResolution.height
            )
        )
    }
}
