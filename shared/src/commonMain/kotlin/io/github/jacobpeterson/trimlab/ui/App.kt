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
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.WallPhoto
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
import io.github.jacobpeterson.trimlab.ui.photo.ForegroundScreen
import io.github.jacobpeterson.trimlab.ui.photo.PhotoFinder
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.rememberOpenAppSettings
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoFinder
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoSharing
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme
import io.github.jacobpeterson.trimlab.ui.wallsize.WallSetupScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun App(
    hints: HintStore = rememberSavedHints(),
    savedColors: SavedColorStore = rememberSavedColors(),
    designs: DesignStore = rememberDesignStore(),
) {
    val opened by produceState<Pair<SavedDesign, WallPhoto?>?>(null, designs) {
        val last = designs.openLast(orStartWith = SampleDesigns.emptyWall)
        value = last to designs.photo(last.id)
    }
    val (design, savedPhoto) = opened ?: return TrimLabTheme { Surface(Modifier.fillMaxSize()) {} }
    val finder = rememberPhotoFinder()
    val viewModel = viewModel { WallEditorViewModel(design, designs, finder, savedPhoto) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val open by viewModel.open.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val saved = remember(designs) { designs.all() }
    TrimLabApp(
        state,
        viewModel::onAction,
        hints,
        savedColors,
        open,
        saved,
        photo,
        ::rememberPhotoPicking,
        rememberPhotoSharing(),
        finder,
        rememberOpenAppSettings(),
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
    open: OpenDesign = OpenDesign(id = 0, name = DEFAULT_DESIGN_NAME),
    saved: Flow<List<SavedDesign>> = emptyFlow(),
    photo: WallPhoto? = null,
    photoPicking: @Composable (onPhoto: (ByteArray) -> Unit, onCameraBlocked: () -> Unit) -> PhotoPicking? =
        { _, _ -> null },
    onSharePhoto: ((jpeg: ByteArray) -> Unit)? = null,
    finder: PhotoFinder? = null,
    openSettings: (() -> Unit)? = null,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.DESIGN) }
    var cameraBlocked by remember { mutableStateOf(false) }
    var photoShown by rememberSaveable(open.id) { mutableStateOf(true) }
    var photoOpen by rememberSaveable(open.id) { mutableStateOf(false) }
    var drawnWall by rememberSaveable(open.id) { mutableStateOf(!state.design.isBlank) }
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
        screen = Screen.WALL_SIZE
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
                screen != Screen.DESIGN -> screen = Screen.DESIGN
                editing != null -> measurement = null
                else -> onAction(EditorAction.Select(null))
            }
        },
    )

    TrimLabTheme {
        CompositionLocalProvider(LocalSavedColors provides savedColors) {
            if (cameraBlocked) CameraBlockedDialog(openSettings, onDismiss = { cameraBlocked = false })
            Surface(modifier = Modifier.fillMaxSize()) {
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
                            )
                        }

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
                                        photoShown = true
                                        photoOpen = true
                                        onAction(EditorAction.Select(null))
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
                                onDelete = {
                                    if (it == open.id) drawnWall = false
                                    onAction(EditorAction.DeleteDesign(it))
                                },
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
                                    name = open.name,
                                    onDesigns = { screen = Screen.DESIGNS },
                                    photo = photo,
                                    picking = picking,
                                    photoShown = photoShown,
                                    onPhotoShown = { photoShown = it },
                                    photoOpen = photoOpen,
                                    onPhotoOpen = { photoOpen = it },
                                    drawnWall = drawnWall,
                                    onDrawnWall = { drawnWall = it },
                                    onSharePhoto = onSharePhoto,
                                    onCorners = {
                                        placing = photo
                                        screen = Screen.CORNERS
                                    },
                                    onForeground = { screen = Screen.FOREGROUND },
                                    findOpenings =
                                        photo?.let { searched ->
                                            finder?.let { { it.find(searched)?.openings.orEmpty() } }
                                        },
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
