package io.github.jacobpeterson.trimlab.ui.wallsize

import android.Manifest.permission.CAMERA
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import io.github.jacobpeterson.trimlab.measure.OpeningTap
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import io.github.jacobpeterson.trimlab.measure.ScanTap
import io.github.jacobpeterson.trimlab.measure.Vec3
import io.github.jacobpeterson.trimlab.measure.WallScan
import io.github.jacobpeterson.trimlab.measure.WallTap
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.rememberARCameraNode
import io.github.sceneview.math.Position
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.utils.motionEventToRay

@Composable
internal actual fun ARWallScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val ask =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            when {
                allowed -> granted = true

                activity?.shouldShowRequestPermissionRationale(
                    CAMERA,
                ) == false -> onResult(ScanResult.Failed(ScanFailure.CAMERA_BLOCKED))

                else -> onResult(ScanResult.Failed(ScanFailure.CAMERA_DENIED))
            }
        }
    LaunchedEffect(Unit) { if (!granted) ask.launch(CAMERA) }

    if (granted) WallScan(onResult, modifier) else Box(modifier.background(Color.Black))
}

@Composable
private fun WallScan(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier,
) {
    var trouble by remember { mutableStateOf<TrackingFailureReason?>(null) }
    var scan by remember { mutableStateOf(WallScan()) }
    val dots = remember { mutableStateListOf<Anchor>() }
    val latest = remember { LatestFrame() }

    DisposableEffect(Unit) { onDispose { dots.forEach { it.detach() } } }

    Box(modifier) {
        val engine = rememberEngine()
        val camera = rememberARCameraNode(engine)
        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            cameraNode = camera,
            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL,
            onSessionUpdated = { session, frame ->
                latest.session = session
                latest.frame = frame
            },
            onTrackingFailureChanged = { trouble = it?.takeIf { reason -> reason != TrackingFailureReason.NONE } },
            onSessionFailed = { onResult(ScanResult.Failed(ScanFailure.AR_UNAVAILABLE)) },
            onGestureListener =
                rememberOnGestureListener(
                    onSingleTapConfirmed = { event, _ ->
                        val frame = latest.trackingFrame ?: return@rememberOnGestureListener
                        when (val tap = scan.next) {
                            is WallTap -> {
                                val hit =
                                    frame.hitTest(event).firstOrNull { it.landsOn(tap) }
                                        ?: return@rememberOnGestureListener
                                val point = hit.hitPose.position
                                scan =
                                    if (tap == WallTap.LEFT) {
                                        scan.startWall(point, (hit.trackable as Plane).centerPose.normal)
                                    } else {
                                        scan.tap(point)
                                    }
                                dots += hit.createAnchor()
                            }

                            is OpeningTap -> {
                                val ray =
                                    camera.view?.motionEventToRay(event) ?: return@rememberOnGestureListener
                                val corner =
                                    scan.onWall(ray.origin.toVec3(), ray.direction.toVec3())
                                        ?: return@rememberOnGestureListener
                                dots += latest.session?.createAnchor(corner.toPose())
                                    ?: return@rememberOnGestureListener
                                scan = scan.tap(corner)
                            }

                            null -> {}
                        }
                    },
                ),
        ) {
            val dot = remember(materialLoader) { materialLoader.createColorInstance(DotColor) }
            dots.forEach { anchor ->
                AnchorNode(anchor) { SphereNode(radius = DOT_RADIUS, materialInstance = dot) }
            }
            scan.lines.forEach { (from, to) ->
                LineNode(start = from.toPosition(), end = to.toPosition(), materialInstance = dot)
            }
        }
        ScannerControls(
            prompt = trouble?.prompt ?: scan.next?.prompt ?: "Add doors and windows, or tap Done",
            canUndo = scan.canUndo,
            canAddOpening = scan.canAddOpening,
            canFinish = scan.points != null,
            onCancel = { onResult(ScanResult.Cancelled) },
            onUndo = {
                scan = scan.undo()
                while (dots.size > scan.taps.size) dots.removeAt(dots.lastIndex).detach()
            },
            onAddOpening = { scan = scan.addOpening() },
            onDone = { scan.points?.let { onResult(ScanResult.Measured(it)) } },
        )
    }
}

private class LatestFrame {
    var session: Session? = null
    var frame: Frame? = null

    val trackingFrame: Frame? get() = frame?.takeIf { it.camera.trackingState == TrackingState.TRACKING }
}

private fun HitResult.landsOn(tap: WallTap): Boolean {
    val plane = trackable as? Plane ?: return false
    return plane.trackingState == TrackingState.TRACKING &&
        plane.isPoseInPolygon(hitPose) &&
        (!tap.onWall || plane.type == Plane.Type.VERTICAL)
}

private val Pose.position: Vec3 get() = Vec3(tx().toDouble(), ty().toDouble(), tz().toDouble())

private val Pose.normal: Vec3 get() = yAxis.let { Vec3(it[0].toDouble(), it[1].toDouble(), it[2].toDouble()) }

private fun Vec3.toPosition() = Position(x.toFloat(), y.toFloat(), z.toFloat())

private fun Vec3.toPose() = Pose.makeTranslation(x.toFloat(), y.toFloat(), z.toFloat())

private fun Position.toVec3() = Vec3(x.toDouble(), y.toDouble(), z.toDouble())

private val ScanTap.prompt: String
    get() =
        when (this) {
            WallTap.LEFT -> "Tap the wall's left edge"
            WallTap.RIGHT -> "Tap the wall's right edge"
            WallTap.FLOOR -> "Tap where the wall meets the floor"
            WallTap.CEILING -> "Tap where the wall meets the ceiling"
            OpeningTap.TOP_LEFT -> "Tap the opening's top left corner"
            OpeningTap.TOP_RIGHT -> "Tap its top right corner"
            OpeningTap.BOTTOM_RIGHT -> "Tap its bottom right corner"
            OpeningTap.BOTTOM_LEFT -> "Tap its bottom left corner"
        }

@Composable
private fun ScannerControls(
    prompt: String,
    canUndo: Boolean,
    canAddOpening: Boolean,
    canFinish: Boolean,
    onCancel: () -> Unit,
    onUndo: () -> Unit,
    onAddOpening: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = PROMPT_ALPHA),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                prompt,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
            )
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (canAddOpening) FilledTonalButton(onClick = onAddOpening) { Text("Add opening") }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = onCancel) { Text("Cancel") }
                FilledTonalButton(onClick = onUndo, enabled = canUndo) { Text("Undo") }
                Button(onClick = onDone, enabled = canFinish) { Text("Done") }
            }
        }
    }
}

private val TrackingFailureReason.prompt: String
    get() =
        when (this) {
            TrackingFailureReason.INSUFFICIENT_LIGHT -> "Turn on a light so the camera can see the wall"
            TrackingFailureReason.EXCESSIVE_MOTION -> "Move your phone more slowly"
            TrackingFailureReason.INSUFFICIENT_FEATURES -> "Point at a part of the wall with some detail"
            TrackingFailureReason.CAMERA_UNAVAILABLE -> "Another app is using the camera"
            TrackingFailureReason.NONE, TrackingFailureReason.BAD_STATE -> "Hold still for a moment"
        }

private const val PROMPT_ALPHA = 0.85f
private const val DOT_RADIUS = 0.015f
private val DotColor = Color(0xFFFFB300)

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun ScannerControlsPreview() =
    TrimLabPreview {
        Box(Modifier.fillMaxSize()) {
            ScannerControls(
                prompt = "Add doors and windows, or tap Done",
                canUndo = true,
                canAddOpening = true,
                canFinish = true,
                onCancel = {},
                onUndo = {},
                onAddOpening = {},
                onDone = {},
            )
        }
    }
