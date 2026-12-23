package io.github.jacobpeterson.trimlab.ui.photo

import io.github.jacobpeterson.trimlab.scene.view.DepthMap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UShortVar
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.get
import kotlinx.cinterop.reinterpret
import platform.CoreML.MLComputeUnitsCPUOnly
import platform.CoreML.MLModel
import platform.CoreML.MLModelConfiguration
import platform.CoreVideo.CVPixelBufferGetBaseAddress
import platform.CoreVideo.CVPixelBufferGetBytesPerRow
import platform.CoreVideo.CVPixelBufferGetHeight
import platform.CoreVideo.CVPixelBufferGetWidth
import platform.CoreVideo.CVPixelBufferLockBaseAddress
import platform.CoreVideo.CVPixelBufferRef
import platform.CoreVideo.CVPixelBufferUnlockBaseAddress
import platform.CoreVideo.kCVPixelBufferLock_ReadOnly
import platform.Foundation.NSBundle
import platform.Vision.VNCoreMLModel
import platform.Vision.VNCoreMLRequest
import platform.Vision.VNImageCropAndScaleOptionScaleFill
import platform.Vision.VNImageRequestHandler
import platform.Vision.VNPixelBufferObservation

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun depthOf(image: ByteArray): DepthMap? =
    autoreleasepool {
        val file = NSBundle.mainBundle.URLForResource(DEPTH_MODEL, withExtension = "mlmodelc")
        val onTheCpu = MLModelConfiguration().apply { computeUnits = MLComputeUnitsCPUOnly }
        val model =
            file
                ?.let { MLModel.modelWithContentsOfURL(it, configuration = onTheCpu, error = null) }
                ?.let { VNCoreMLModel.modelForMLModel(it, error = null) }
        if (model == null) {
            null
        } else {
            val request = VNCoreMLRequest(model)
            request.imageCropAndScaleOption = VNImageCropAndScaleOptionScaleFill
            VNImageRequestHandler(data = image.toNSData(), options = emptyMap<Any?, Any?>())
                .performRequests(listOf(request), error = null)
            (request.results?.firstOrNull() as? VNPixelBufferObservation)?.pixelBuffer?.toDepthMap()
        }
    }

@OptIn(ExperimentalForeignApi::class)
internal fun CVPixelBufferRef.toDepthMap(): DepthMap? {
    CVPixelBufferLockBaseAddress(this, kCVPixelBufferLock_ReadOnly)
    try {
        val halves: CPointer<UShortVar> = CVPixelBufferGetBaseAddress(this)?.reinterpret() ?: return null
        val rowLength = CVPixelBufferGetBytesPerRow(this).toInt() / Short.SIZE_BYTES
        val width = CVPixelBufferGetWidth(this).toInt()
        val height = CVPixelBufferGetHeight(this).toInt()
        val nearness = FloatArray(width * height) { halves[it / width * rowLength + it % width].halfToFloat() }
        return DepthMap(width, height, nearness)
    } finally {
        CVPixelBufferUnlockBaseAddress(this, kCVPixelBufferLock_ReadOnly)
    }
}

private fun UShort.halfToFloat(): Float =
    if (this == 0.toUShort()) 0f else Float.fromBits((toInt() shl MANTISSA_GAP) + (EXPONENT_GAP shl FLOAT_MANTISSA))

private const val DEPTH_MODEL = "DepthAnythingV2SmallF16"
private const val MANTISSA_GAP = 13
private const val EXPONENT_GAP = 112
private const val FLOAT_MANTISSA = 23
