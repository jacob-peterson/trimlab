package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import io.github.jacobpeterson.trimlab.measure.WallGeometry
import io.github.jacobpeterson.trimlab.measure.WallMeasurement
import io.github.jacobpeterson.trimlab.measure.WallPhoto
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.color.SavedColorStore
import io.github.jacobpeterson.trimlab.ui.color.SavedColors
import io.github.jacobpeterson.trimlab.ui.color.rememberSavedColors
import io.github.jacobpeterson.trimlab.ui.cutlist.CutListScreen
import io.github.jacobpeterson.trimlab.ui.design.DesignScreen
import io.github.jacobpeterson.trimlab.ui.design.HintStore
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import io.github.jacobpeterson.trimlab.ui.design.dimension
import io.github.jacobpeterson.trimlab.ui.design.rememberSavedHints
import io.github.jacobpeterson.trimlab.ui.designs.DesignsScreen
import io.github.jacobpeterson.trimlab.ui.layers.selectedLayer
import io.github.jacobpeterson.trimlab.ui.licences.LICENCES
import io.github.jacobpeterson.trimlab.ui.licences.LicencesScreen
import io.github.jacobpeterson.trimlab.ui.photo.CameraBlockedDialog
import io.github.jacobpeterson.trimlab.ui.photo.CornersScreen
import io.github.jacobpeterson.trimlab.ui.photo.ForegroundFinder
import io.github.jacobpeterson.trimlab.ui.photo.ForegroundScreen
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.rememberForegroundFinder
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoSharing
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme
import io.github.jacobpeterson.trimlab.ui.wallsize.ArScanning
import io.github.jacobpeterson.trimlab.ui.wallsize.MeasuredWallScreen
import io.github.jacobpeterson.trimlab.ui.wallsize.NoArScanning
import io.github.jacobpeterson.trimlab.ui.wallsize.WallSetupScreen
import io.github.jacobpeterson.trimlab.ui.wallsize.rememberArScanning
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun App(
    hints: HintStore = rememberSavedHints(),
    savedColors: SavedColorStore = rememberSavedColors(),
    scanning: ArScanning = rememberArScanning(),
    designs: DesignStore = rememberDesignStore(),
) {
    val opened by produceState<SavedDesign?>(null, designs) {
        value = designs.openLast(orStartWith = SampleDesigns.emptyWall)
    }
    val design = opened ?: return TrimLabTheme { Surface(Modifier.fillMaxSize()) {} }
    val finder = rememberForegroundFinder()
    val viewModel = viewModel { WallEditorViewModel(design, designs, finder) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val open by viewModel.open.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val saved = remember(designs) { designs.all() }
    TrimLabApp(
        state,
        viewModel::onAction,
        hints,
        savedColors,
        scanning,
        open,
        saved,
        photo,
        ::rememberPhotoPicking,
        rememberPhotoSharing(),
        finder,
    )
}

@Composable
internal expect fun rememberDesignStore(): DesignStore

@Composable
fun TrimLabApp(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    hints: HintStore = remember { InMemoryHints() },
    savedColors: SavedColorStore = remember { SavedColors() },
    scanning: ArScanning = NoArScanning,
    open: OpenDesign = OpenDesign(id = 0, name = DEFAULT_DESIGN_NAME),
    saved: Flow<List<SavedDesign>> = emptyFlow(),
    photo: WallPhoto? = null,
    photoPicking: @Composable (onPhoto: (ByteArray) -> Unit, onCameraBlocked: () -> Unit) -> PhotoPicking? =
        { _, _ -> null },
    onSharePhoto: ((jpeg: ByteArray) -> Unit)? = null,
    finder: ForegroundFinder? = null,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.DESIGN) }
    var scanFrom by rememberSaveable { mutableStateOf(Screen.WALL_SIZE) }
    var measured by remember { mutableStateOf<WallMeasurement?>(null) }
    var scannedPhoto by remember { mutableStateOf<WallPhoto?>(null) }
    var scanProblem by remember { mutableStateOf<ScanFailure?>(null) }
    var cameraBlocked by remember { mutableStateOf(false) }
    var inRoom by rememberSaveable(open.id) { mutableStateOf(false) }
    var placing by remember { mutableStateOf<WallPhoto?>(null) }
    val picking =
        photoPicking(
            {
                placing = WallPhoto(it, StartingCorners)
                screen = Screen.CORNERS
            },
            { cameraBlocked = true },
        )
    var measurement by rememberSaveable { mutableStateOf<Measurement?>(null) }
    var wallFocus by remember { mutableStateOf<Dimension?>(null) }
    val editing =
        measurement?.takeIf {
            state.selectedLayer
                ?.spec
                ?.measurements
                ?.containsKey(it) == true
        }
    LaunchedEffect(editing) { if (editing == null) measurement = null }
    val openWallSize = { focus: Dimension? ->
        wallFocus = focus
        scanProblem = null
        screen = Screen.WALL_SIZE
    }
    val startScan = { from: Screen ->
        scanFrom = from
        screen = Screen.SCAN
    }
    val scanned = { result: ScanResult ->
        val wall = (result as? ScanResult.Measured)?.let { runCatching { WallGeometry.measure(it.points) }.getOrNull() }
        scanProblem =
            when (result) {
                is ScanResult.Measured -> if (wall == null) ScanFailure.NO_WALL else null
                is ScanResult.Failed -> result.reason
                ScanResult.Cancelled -> null
            }
        measured = wall
        scannedPhoto = (result as? ScanResult.Measured)?.photo
        screen =
            when {
                wall != null -> Screen.MEASURED
                scanProblem != null -> Screen.WALL_SIZE
                else -> scanFrom
            }
    }
    val openMeasurement = { layer: LayerId, edited: Measurement ->
        if (state.selection != layer) onAction(EditorAction.Select(layer))
        measurement = edited
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled =
            screen != Screen.DESIGN || editing != null || state.selection != null ||
                state.selectedOpening != null,
        onBackCompleted = {
            when {
                screen == Screen.SCAN || screen == Screen.MEASURED -> screen = scanFrom
                screen != Screen.DESIGN -> screen = Screen.DESIGN
                editing != null -> measurement = null
                else -> onAction(EditorAction.Select(null))
            }
        },
    )

    TrimLabTheme {
        CompositionLocalProvider(LocalSavedColors provides savedColors) {
            if (cameraBlocked) CameraBlockedDialog(scanning.openSettings, onDismiss = { cameraBlocked = false })
            Surface(modifier = Modifier.fillMaxSize()) {
                if (screen == Screen.SCAN) {
                    scanning.scanner(scanned, Modifier.fillMaxSize())
                    return@Surface
                }
                BoxWithConstraints(
                    Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(TopAndSides))
                        .padding(top = 8.dp),
                ) {
                    val room = maxHeight - bottomInset
                    val wallHeight =
                        minOf(
                            maxOf(room - EditingControlsHeight, MinWallHeight),
                            room * MAX_WALL_SHARE,
                        )
                    val close = { screen = Screen.DESIGN }
                    val sides = PaddingValues(horizontal = ScreenPadding)
                    when (screen) {
                        Screen.WALL_SIZE -> {
                            WallSetupScreen(
                                state = state,
                                onAction = onAction,
                                onClose = close,
                                wallHeight = wallHeight,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = sides,
                                initialFocus = wallFocus,
                                onMeasure = { startScan(Screen.WALL_SIZE) }.takeIf { scanning.canMeasure },
                                scanProblem = scanProblem,
                                onOpenSettings = scanning.openSettings,
                            )
                        }

                        Screen.MEASURED -> {
                            measured?.let { wall ->
                                MeasuredWallScreen(
                                    measured = wall,
                                    state = state,
                                    onUse = {
                                        onAction(EditorAction.ApplyMeasurement(it))
                                        scannedPhoto?.let { onAction(EditorAction.SetPhoto(it)) }
                                        screen = Screen.DESIGN
                                    },
                                    onScanAgain = { screen = Screen.SCAN },
                                    onClose = { screen = scanFrom },
                                    wallHeight = wallHeight,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = sides,
                                )
                            } ?: LaunchedEffect(Unit) { screen = Screen.WALL_SIZE }
                        }

                        Screen.SCAN -> {}

                        Screen.CORNERS -> {
                            val placed = placing
                            if (placed == null) {
                                LaunchedEffect(Unit) { screen = Screen.DESIGN }
                            } else {
                                CornersScreen(
                                    scene = state.scene,
                                    units = state.design.units,
                                    photo = placed,
                                    onDone = {
                                        onAction(
                                            if (placed === photo) {
                                                EditorAction.SetPhotoCorners(it)
                                            } else {
                                                EditorAction.SetPhoto(WallPhoto(placed.image, it))
                                            },
                                        )
                                        inRoom = true
                                        screen = Screen.DESIGN
                                    },
                                    onCancel = close,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = sides,
                                )
                            }
                        }

                        Screen.FOREGROUND -> {
                            if (photo == null) {
                                LaunchedEffect(Unit) { screen = Screen.DESIGN }
                            } else {
                                ForegroundScreen(
                                    scene = state.scene,
                                    units = state.design.units,
                                    photo = photo,
                                    onDone = {
                                        onAction(EditorAction.SetPhotoForeground(it))
                                        screen = Screen.DESIGN
                                    },
                                    onCancel = close,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = sides,
                                    finder = finder,
                                )
                            }
                        }

                        Screen.CUT_LIST -> {
                            CutListScreen(
                                state = state,
                                onClose = close,
                                wallHeight = wallHeight,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = sides,
                            )
                        }

                        Screen.DESIGNS -> {
                            val listed by saved.collectAsStateWithLifecycle(emptyList())
                            DesignsScreen(
                                designs = listed,
                                open = open.id,
                                onDelete = { onAction(EditorAction.DeleteDesign(it)) },
                                onNew = {
                                    onAction(EditorAction.NewDesign(it))
                                    close()
                                },
                                onOpen = {
                                    onAction(EditorAction.OpenDesign(it))
                                    close()
                                },
                                onClose = close,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = sides,
                            )
                        }

                        Screen.LICENCES -> {
                            LicencesScreen(
                                onClose = close,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = sides,
                            )
                        }

                        Screen.DESIGN -> {
                            key(open.id) {
                                DesignScreen(
                                    state = state,
                                    onAction = onAction,
                                    wallHeight = maxHeight * DESIGN_WALL_SHARE,
                                    onWallSize = { openWallSize(null) },
                                    onCutList = { screen = Screen.CUT_LIST },
                                    onDimension = { dimension ->
                                        when (dimension) {
                                            Dimension.WallWidth, Dimension.WallHeight -> openWallSize(dimension)
                                            is Dimension.Of -> openMeasurement(dimension.layer, dimension.measurement)
                                        }
                                    },
                                    onCustom = { layer, edited -> openMeasurement(layer, edited) },
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = sides,
                                    keypad = editing,
                                    onCloseKeypad = { measurement = null },
                                    onLicences = { screen = Screen.LICENCES },
                                    hints = hints,
                                    onMeasure = { startScan(Screen.DESIGN) }.takeIf { scanning.canMeasure },
                                    name = open.name,
                                    onDesigns = { screen = Screen.DESIGNS },
                                    photo = photo,
                                    picking = picking,
                                    inRoom = inRoom,
                                    onRoom = { inRoom = it },
                                    onSharePhoto = onSharePhoto,
                                    onCorners = {
                                        placing = photo
                                        screen = Screen.CORNERS
                                    },
                                    onForeground = { screen = Screen.FOREGROUND },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun TrimLabAppPreview() = TrimLabApp(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {})

private enum class Screen {
    DESIGN,
    WALL_SIZE,
    SCAN,
    MEASURED,
    CORNERS,
    FOREGROUND,
    CUT_LIST,
    DESIGNS,
    LICENCES,
}

internal const val WALL = "wall"

private val ScreenPadding = 16.dp
private val TopAndSides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal

private val EditingControlsHeight = 440.dp
private val MinWallHeight = 160.dp
private const val MAX_WALL_SHARE = 0.45f
private const val DESIGN_WALL_SHARE = 0.6f
