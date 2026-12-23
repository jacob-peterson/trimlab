package io.github.jacobpeterson.trimlab.ui.wallsize

import android.Manifest.permission.CAMERA
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import com.google.ar.core.CameraConfig
import com.google.ar.core.CameraConfigFilter
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import io.github.jacobpeterson.trimlab.measure.FlatSurface
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import io.github.jacobpeterson.trimlab.measure.Sightline
import io.github.jacobpeterson.trimlab.measure.Vec3
import io.github.jacobpeterson.trimlab.measure.WallPatch
import io.github.jacobpeterson.trimlab.measure.WallPoints
import io.github.jacobpeterson.trimlab.measure.WallScan
import io.github.jacobpeterson.trimlab.measure.bestFor
import io.github.jacobpeterson.trimlab.measure.corners
import io.github.jacobpeterson.trimlab.measure.fittedTo
import io.github.jacobpeterson.trimlab.measure.hasDrifted
import io.github.jacobpeterson.trimlab.measure.wallStandingOn
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.rememberARCameraNode
import io.github.sceneview.math.Position
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.utils.motionEventToRay
import java.util.EnumSet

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
    var picture by remember { mutableStateOf(Size(WIDE, HIGH)) }
    var measured by remember { mutableStateOf<WallPoints?>(null) }
    var inView by remember { mutableStateOf(false) }
    var shooting by remember { mutableStateOf(false) }
    val latest = remember { LatestFrame() }

    BoxWithConstraints(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        val longSide = picture.width.toFloat() / picture.height
        val aspect = if (maxWidth > maxHeight) longSide else 1 / longSide

        val engine = rememberEngine()
        val camera = rememberARCameraNode(engine)
        ARSceneView(
            modifier = Modifier.aspectRatio(aspect, matchHeightConstraintsFirst = maxWidth / maxHeight > aspect),
            engine = engine,
            sessionCameraConfig = ::widestCameraConfig,
            cameraNode = camera,
            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL,
            onSessionUpdated = { session, frame ->
                latest.session = session
                latest.frame = frame
                sight = if (sight == WallSight.UNRELIABLE) sight else latest.sightOf(sightlines)
                picture = session.cameraConfig.textureSize
                if (sight.canTap && sightlines.isNotEmpty()) {
                    val taken = sightlines.map { it.sightline }
                    val wall = latest.wallAlong(taken)
                    if (wall != null) scan = scan.fittedTo(listOf(wall), taken) ?: scan
                }
                val size = measured
                val corners = scan.points?.corners
                if (size != null && corners != null) {
                    inView = sight.canTap && frame.holds(corners)
                    shooting = shooting && inView
                    val photo = if (shooting) frame.photograph(corners) else null
                    if (photo != null) {
                        shooting = false
                        onResult(ScanResult.Measured(size, photo))
                    }
                }
            },
            onTrackingFailureChanged = { trouble = it ?: TrackingFailureReason.NONE },
            onSessionFailed = { onResult(ScanResult.Failed(ScanFailure.AR_UNAVAILABLE)) },
            onGestureListener =
                rememberOnGestureListener(
                    onSingleTapConfirmed = { event, _ ->
                        val session = latest.session
                        val ready = sight.canTap && latest.sightOf(sightlines).canTap && scan.next != null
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
        measured?.let { size ->
            PhotoControls(
                prompt = photoPrompt(sight, inView),
                canShoot = inView && !shooting,
                onBack = {
                    measured = null
                    shooting = false
                },
                onSkip = { onResult(ScanResult.Measured(size)) },
                onShoot = { shooting = true },
            )
        } ?: ScannerControls(
            prompt = scanPrompt(sight, trouble, missed, scan.next),
            unreliable = sight == WallSight.UNRELIABLE,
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
            onStartOver = {
                sightlines.forEach { it.forget() }
                sightlines = emptyList()
                scan = WallScan()
                missed = false
                sight = WallSight.NOT_TRACKING
            },
            onAddOpening = { scan = scan.addOpening() },
            onDone = {
                measured = scan.points
                inView = false
            },
        )
    }
}

private fun widestCameraConfig(session: Session): CameraConfig =
    session
        .getSupportedCameraConfigs(
            CameraConfigFilter(session)
                .setFacingDirection(CameraConfig.FacingDirection.BACK)
                .setTargetFps(EnumSet.of(CameraConfig.TargetFps.TARGET_FPS_30)),
        ).maxWithOrNull(
            compareBy<CameraConfig> { it.textureSize.height.toFloat() / it.textureSize.width }
                .thenBy { it.textureSize.width }
                .thenBy { it.imageSize.width },
        ) ?: session.cameraConfig

private class LatestFrame {
    var session: Session? = null
    var frame: Frame? = null
    private var chosen: Plane? = null
    private var distanceWhenChosen = 0.0

    private val current: Plane?
        get() {
            chosen = generateSequence(chosen) { it.subsumedBy }.lastOrNull()
            return chosen?.takeIf { it.trackingState == TrackingState.TRACKING }
        }

    fun wallAlong(sightlines: List<Sightline>): WallPatch? =
        current?.let { if (it.isWall) it.toWallPatch() else wallStandingOn(it.centerPose.position, sightlines) }

    private fun distanceFrom(sightline: Sightline): Double? =
        current?.centerPose?.let { FlatSurface(it.position, it.yAxis.toVec3()).distanceTo(sightline.origin) }

    private fun hasDriftedFrom(sightlines: List<AnchoredSightline>): Boolean =
        sightlines.firstOrNull()?.let { distanceFrom(it.sightline) }?.let { hasDrifted(distanceWhenChosen, it) }
            ?: false

    fun chooseWall(sightlines: List<Sightline>): WallPatch? {
        val before = current
        val first = sightlines.size == 1
        if (first || current?.isWall == true) {
            val patches = walls.associateBy { it.toWallPatch() }
            val best = patches.keys.toList().bestFor(sightlines)
            chosen = patches[best] ?: if (first) floor else chosen
        }
        if (first || current != before) distanceWhenChosen = distanceFrom(sightlines.first()) ?: 0.0
        return wallAlong(sightlines)
    }

    fun sightOf(sightlines: List<AnchoredSightline>): WallSight {
        val surface = if (sightlines.isEmpty()) walls.firstOrNull() ?: floor else current
        val tracking = frame?.camera?.trackingState == TrackingState.TRACKING
        val lost = !tracking || surface == null || sightlines.any { !it.isTracking }
        return when {
            sightlines.isNotEmpty() && (lost || hasDriftedFrom(sightlines)) -> WallSight.UNRELIABLE
            !tracking -> WallSight.NOT_TRACKING
            surface == null -> WallSight.NO_WALL
            surface.isWall -> WallSight.ON_WALL
            else -> WallSight.ON_FLOOR
        }
    }

    private val walls: List<Plane> get() = planes.filter { it.isWall }

    private val floor: Plane?
        get() {
            val eye = frame?.camera?.pose?.ty() ?: return null
            return planes
                .filter { it.type == Plane.Type.HORIZONTAL_UPWARD_FACING }
                .minByOrNull { it.centerPose.ty() }
                ?.takeIf { eye - it.centerPose.ty() > MIN_EYE_HEIGHT }
        }

    private val planes: List<Plane>
        get() =
            session
                ?.getAllTrackables(Plane::class.java)
                .orEmpty()
                .filter { it.trackingState == TrackingState.TRACKING && it.subsumedBy == null }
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

private val Plane.isWall: Boolean get() = type == Plane.Type.VERTICAL

private fun Plane.toWallPatch() =
    WallPatch(
        center = centerPose.position,
        normal = centerPose.yAxis.toVec3(),
        across = centerPose.xAxis.toVec3(),
        width = extentX.toDouble(),
        height = extentZ.toDouble(),
    )

internal val Pose.position: Vec3 get() = Vec3(tx().toDouble(), ty().toDouble(), tz().toDouble())

internal fun FloatArray.toVec3() = Vec3(this[0].toDouble(), this[1].toDouble(), this[2].toDouble())

private fun Vec3.toFloats() = floatArrayOf(x.toFloat(), y.toFloat(), z.toFloat())

private fun Vec3.toPose() = Pose.makeTranslation(toFloats())

private fun Vec3.toPosition() = Position(x.toFloat(), y.toFloat(), z.toFloat())

private fun Position.toVec3() = Vec3(x.toDouble(), y.toDouble(), z.toDouble())

@Composable
private fun ScannerControls(
    prompt: String,
    unreliable: Boolean,
    canUndo: Boolean,
    canAddOpening: Boolean,
    canFinish: Boolean,
    onCancel: () -> Unit,
    onUndo: () -> Unit,
    onStartOver: () -> Unit,
    onAddOpening: () -> Unit,
    onDone: () -> Unit,
) = OverCamera(prompt) {
    if (canAddOpening && !unreliable) FilledTonalButton(onClick = onAddOpening) { Text("Add opening") }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilledTonalButton(onClick = onCancel) { Text("Cancel") }
        if (unreliable) {
            Button(onClick = onStartOver) { Text("Start over") }
        } else {
            FilledTonalButton(onClick = onUndo, enabled = canUndo) { Text("Undo") }
            Button(onClick = onDone, enabled = canFinish) { Text("Done") }
        }
    }
}

@Composable
private fun PhotoControls(
    prompt: String,
    canShoot: Boolean,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onShoot: () -> Unit,
) = OverCamera(prompt) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilledTonalButton(onClick = onBack) { Text("Back") }
        FilledTonalButton(onClick = onSkip) { Text("Skip") }
        Button(onClick = onShoot, enabled = canShoot) { Text("Take photo") }
    }
}

@Composable
private fun OverCamera(
    prompt: String,
    buttons: @Composable ColumnScope.() -> Unit,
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
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = buttons,
        )
    }
}

private const val PROMPT_ALPHA = 0.85f
private const val DOT_RADIUS = 0.015f
private const val MIN_EYE_HEIGHT = 0.7f
private const val WIDE = 1920
private const val HIGH = 1080
private val DotColor = Color(0xFFFFB300)

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun ScannerControlsPreview() = ScannerControlsPreview(WallSight.ON_WALL)

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun UnreliableScanPreview() = ScannerControlsPreview(WallSight.UNRELIABLE)

@Composable
private fun ScannerControlsPreview(sight: WallSight) =
    TrimLabPreview {
        Box(Modifier.fillMaxSize()) {
            ScannerControls(
                prompt = scanPrompt(sight, TrackingFailureReason.NONE, missed = false, next = null),
                unreliable = sight == WallSight.UNRELIABLE,
                canUndo = true,
                canAddOpening = true,
                canFinish = true,
                onCancel = {},
                onUndo = {},
                onStartOver = {},
                onAddOpening = {},
                onDone = {},
            )
        }
    }

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun PhotoControlsPreview() =
    TrimLabPreview {
        Box(Modifier.fillMaxSize()) {
            PhotoControls(
                prompt = photoPrompt(WallSight.ON_WALL, inView = true),
                canShoot = true,
                onBack = {},
                onSkip = {},
                onShoot = {},
            )
        }
    }
