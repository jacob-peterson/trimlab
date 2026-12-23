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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import io.github.jacobpeterson.trimlab.measure.Sightline
import io.github.jacobpeterson.trimlab.measure.Vec3
import io.github.jacobpeterson.trimlab.measure.WallPatch
import io.github.jacobpeterson.trimlab.measure.WallScan
import io.github.jacobpeterson.trimlab.measure.bestFor
import io.github.jacobpeterson.trimlab.measure.fittedTo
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
    var trouble by remember { mutableStateOf(TrackingFailureReason.NONE) }
    var sight by remember { mutableStateOf(WallSight.NOT_TRACKING) }
    var missed by remember { mutableStateOf(false) }
    var scan by remember { mutableStateOf(WallScan()) }
    var sightlines by remember { mutableStateOf(emptyList<AnchoredSightline>()) }
    val latest = remember { LatestFrame() }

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
                sight = latest.sightOf(sightlines)
                if (sight == WallSight.READY && sightlines.isNotEmpty()) {
                    val wall = latest.chosenWall
                    if (wall != null) scan = scan.fittedTo(listOf(wall), sightlines.map { it.sightline }) ?: scan
                }
            },
            onTrackingFailureChanged = { trouble = it ?: TrackingFailureReason.NONE },
            onSessionFailed = { onResult(ScanResult.Failed(ScanFailure.AR_UNAVAILABLE)) },
            onGestureListener =
                rememberOnGestureListener(
                    onSingleTapConfirmed = { event, _ ->
                        val session = latest.session
                        val ready = latest.sightOf(sightlines) == WallSight.READY && scan.next != null
                        if (session == null || !ready) return@rememberOnGestureListener
                        val ray = camera.view?.motionEventToRay(event) ?: return@rememberOnGestureListener
                        val tapped = Sightline(ray.origin.toVec3(), ray.direction.toVec3())
                        val taken = sightlines.map { it.sightline } + tapped
                        val wall = latest.chooseWall(taken)
                        val fitted = wall?.let { WallScan().fittedTo(listOf(it), taken) }
                        missed = fitted == null
                        if (fitted == null) return@rememberOnGestureListener
                        sightlines = sightlines + AnchoredSightline(session, tapped)
                        scan = fitted
                    },
                ),
        ) {
            val dot = remember(materialLoader) { materialLoader.createColorInstance(DotColor) }
            scan.taps.forEach { tap ->
                SphereNode(radius = DOT_RADIUS, materialInstance = dot, position = tap.toPosition())
            }
            scan.lines.forEach { (from, to) ->
                LineNode(start = from.toPosition(), end = to.toPosition(), materialInstance = dot)
            }
        }
        ScannerControls(
            prompt = scanPrompt(sight, trouble, missed, scan.next),
            canUndo = scan.canUndo,
            canAddOpening = scan.canAddOpening,
            canFinish = scan.points != null,
            onCancel = { onResult(ScanResult.Cancelled) },
            onUndo = {
                scan = scan.undo()
                missed = false
                sightlines.drop(scan.taps.size).forEach { it.forget() }
                sightlines = sightlines.take(scan.taps.size)
            },
            onAddOpening = { scan = scan.addOpening() },
            onDone = { scan.points?.let { onResult(ScanResult.Measured(it)) } },
        )
    }
}

private class LatestFrame {
    var session: Session? = null
    var frame: Frame? = null
    private var chosen: Plane? = null

    val chosenWall: WallPatch?
        get() {
            chosen = generateSequence(chosen) { it.subsumedBy }.lastOrNull()
            return chosen?.takeIf { it.trackingState == TrackingState.TRACKING }?.toWallPatch()
        }

    fun chooseWall(sightlines: List<Sightline>): WallPatch? {
        val patches = walls.associateBy { it.toWallPatch() }
        val best = patches.keys.toList().bestFor(sightlines) ?: return null
        chosen = patches[best]
        return best
    }

    fun sightOf(sightlines: List<AnchoredSightline>): WallSight =
        when {
            frame?.camera?.trackingState != TrackingState.TRACKING -> WallSight.NOT_TRACKING
            sightlines.any { !it.isTracking } -> WallSight.LOST_PLACE
            walls.isEmpty() -> WallSight.NO_WALL
            else -> WallSight.READY
        }

    private val walls: List<Plane>
        get() =
            session
                ?.getAllTrackables(Plane::class.java)
                .orEmpty()
                .filter {
                    it.type == Plane.Type.VERTICAL &&
                        it.trackingState == TrackingState.TRACKING &&
                        it.subsumedBy == null
                }
}

private class AnchoredSightline(
    session: Session,
    tapped: Sightline,
) {
    private val anchor = session.createAnchor(tapped.origin.toPose())
    private val direction = anchor.pose.inverse().rotateVector(tapped.direction.toFloats())

    val isTracking: Boolean get() = anchor.trackingState == TrackingState.TRACKING

    val sightline: Sightline
        get() = anchor.pose.let { Sightline(it.position, it.rotateVector(direction).toVec3()) }

    fun forget() = anchor.detach()
}

private fun Plane.toWallPatch() =
    WallPatch(
        center = centerPose.position,
        normal = centerPose.yAxis.toVec3(),
        across = centerPose.xAxis.toVec3(),
        width = extentX.toDouble(),
        height = extentZ.toDouble(),
    )

private val Pose.position: Vec3 get() = Vec3(tx().toDouble(), ty().toDouble(), tz().toDouble())

private fun FloatArray.toVec3() = Vec3(this[0].toDouble(), this[1].toDouble(), this[2].toDouble())

private fun Vec3.toFloats() = floatArrayOf(x.toFloat(), y.toFloat(), z.toFloat())

private fun Vec3.toPose() = Pose.makeTranslation(toFloats())

private fun Vec3.toPosition() = Position(x.toFloat(), y.toFloat(), z.toFloat())

private fun Position.toVec3() = Vec3(x.toDouble(), y.toDouble(), z.toDouble())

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
