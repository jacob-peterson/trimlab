package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.SingleTask
import io.github.jacobpeterson.trimlab.ui.beneath
import io.github.jacobpeterson.trimlab.ui.bottomControlsLift
import io.github.jacobpeterson.trimlab.ui.canvas.WallPadding
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.layers.measuresSelected
import io.github.jacobpeterson.trimlab.ui.photo.CHANGE_PHOTO
import io.github.jacobpeterson.trimlab.ui.photo.DecodedPhoto
import io.github.jacobpeterson.trimlab.ui.photo.FIND_OPENINGS
import io.github.jacobpeterson.trimlab.ui.photo.IN_FRONT
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPickingDialog
import io.github.jacobpeterson.trimlab.ui.photo.PhotoSection
import io.github.jacobpeterson.trimlab.ui.photo.PhotoTool
import io.github.jacobpeterson.trimlab.ui.photo.WALL_CORNERS
import io.github.jacobpeterson.trimlab.ui.photo.WALL_SIZE
import io.github.jacobpeterson.trimlab.ui.photo.photoWithTrim
import io.github.jacobpeterson.trimlab.ui.photo.rememberDecoded
import io.github.jacobpeterson.trimlab.ui.photo.toJpeg
import io.github.jacobpeterson.trimlab.ui.photo.wallPicture
import io.github.jacobpeterson.trimlab.ui.rememberPreviewPhoto
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.trimlab.ui.theme.behindGlass
import io.github.jacobpeterson.trimlab.ui.theme.rememberBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DesignScreen(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onWallSize: () -> Unit,
    onCutList: () -> Unit,
    onDimension: (Dimension) -> Unit,
    onCustom: (LayerId, Measurement) -> Unit,
    modifier: Modifier = Modifier,
    clearOfEdges: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    keypad: Measurement? = null,
    onCloseKeypad: () -> Unit = {},
    onLicences: () -> Unit = {},
    hints: HintStore = remember { InMemoryHints() },
    name: String = DEFAULT_DESIGN_NAME,
    onDesigns: () -> Unit = {},
    photo: DesignPhoto = DesignPhoto(),
) {
    val snackbar = remember { SnackbarHostState() }
    val sheetScroll = rememberScrollState()
    val sheet = rememberSheet()
    val scope = rememberCoroutineScope()
    var wallOpen by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var pickingPhoto by rememberSaveable { mutableStateOf(false) }
    val picking = photo.picking
    val decoded = rememberDecoded(photo.wall)
    val inRoom = photo.wall != null
    val starting = picking != null && !inRoom
    var touched by remember { mutableStateOf<Dimension?>(null) }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = adding,
        onBackCompleted = { adding = false },
    )
    LaunchedEffect(state.selection, state.selectedOpening) {
        if (state.selection != null || state.selectedOpening != null) {
            wallOpen = false
            photo.onOpen(false)
            if (state.still && sheet.targetValue == SheetStop.LOW) sheet.animateTo(SheetStop.HALF)
        }
    }
    val shaping = { action: EditorAction ->
        if (action is EditorAction.DragTo || action is EditorAction.ScrubTo ||
            action is EditorAction.StepHandle
        ) {
            hints.markSeen(Hint.DRAG)
        }
        onAction(action)
    }
    val offerUndo = { message: String ->
        scope.launch {
            val result = snackbar.showSnackbar(message, actionLabel = "Undo", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) onAction(EditorAction.Undo)
        }
        Unit
    }
    val finding = remember(scope) { SingleTask(scope) }
    val find =
        photo.findOpenings?.let { search ->
            {
                finding.start {
                    val holes = search()
                    onAction(EditorAction.AddOpeningsAt(holes))
                    scope.launch { snackbar.showSnackbar(if (holes.isEmpty()) NO_OPENINGS else OPENINGS_MARKED) }
                }
            }
        }
    val sharing = remember(scope) { SingleTask(scope) }
    val share =
        photo.onShare?.takeUnless { starting || (inRoom && decoded == null) }?.let { send ->
            { sharing.start { send(state.scene.toPicture(decoded)) } }
        }
    val nothingSelected = state.selection == null && state.selectedOpening == null
    val showWall = wallOpen && !photo.open && nothingSelected
    val showPhoto = photo.open && nothingSelected
    val openWall = { open: Boolean ->
        if (open) onAction(EditorAction.Select(null))
        wallOpen = open
        photo.onOpen(false)
    }
    val typing =
        keypad?.takeIf { state.measuresSelected(it) }
    if (pickingPhoto && picking != null) {
        PhotoPickingDialog(picking, photo.onRoom, onDismiss = { pickingPhoto = false })
    }
    val menu = remember { MutableTransitionState(adding) }
    menu.targetState = adding
    val backdrop = rememberBackdrop()
    val window = LocalWindowInfo.current.containerSize
    Box(modifier) {
        Scaffold(
            modifier =
                Modifier
                    .fillMaxSize()
                    .beneath(menu)
                    .then(clearOfEdges),
            topBar = {
                DesignTopBar(
                    state,
                    onAction,
                    onWallSize,
                    onCutList,
                    onLicences,
                    name = name,
                    onDesigns = onDesigns,
                    onClear = {
                        onAction(EditorAction.ClearDesign)
                        offerUndo("Design cleared")
                    },
                    hasPhoto = inRoom,
                    onShare = share,
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                val useful = !starting || state.canUndo || state.canRedo
                if (typing == null && useful) {
                    DesignControls(
                        state,
                        onAction,
                        onAdd = { adding = true }.takeUnless { starting },
                        backdrop = backdrop,
                        modifier = Modifier.padding(bottom = bottomControlsLift),
                    )
                }
            },
            floatingActionButtonPosition = if (window.width > window.height) FabPosition.End else FabPosition.Center,
            contentWindowInsets = WindowInsets(0),
        ) { padding ->
            if (starting) {
                StartScreen(
                    picking,
                    onRoom = photo.onRoom,
                    modifier = Modifier.padding(padding).fillMaxSize().behindGlass(backdrop),
                    contentPadding = contentPadding,
                )
                return@Scaffold
            }
            val hinting = typing == null && !hints.seen(Hint.DRAG) && state.offersHandles
            WallAndPanel(
                sheet = sheet,
                typing = typing != null,
                wallHeight = { decoded?.image?.heightToFill(it) ?: state.design.wall.heightToFill(it) },
                modifier = Modifier.padding(padding).fillMaxSize().behindGlass(backdrop),
                wall = { placed ->
                    WallSpot(
                        state = state,
                        onAction = shaping,
                        onDimension = onDimension,
                        onAdd = { adding = true },
                        inRoom = inRoom,
                        photo = decoded,
                        wallHandles = showWall,
                        highlight = touched,
                        modifier = placed,
                        contentPadding = contentPadding,
                        onDismissHint = { hints.markSeen(Hint.DRAG) }.takeIf { hinting },
                    )
                },
                panel = { placed, shape, beside ->
                    Surface(
                        modifier = placed,
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shadowElevation = 6.dp,
                    ) {
                        if (typing != null) {
                            KeypadSheet(
                                state = state,
                                measurement = typing,
                                onAction = onAction,
                                onClose = onCloseKeypad,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = contentPadding,
                            )
                        } else {
                            LayerSheet(
                                state = state,
                                onAction = shaping,
                                onCustom = onCustom,
                                onDeleted = { name -> offerUndo("$name deleted") },
                                wallOpen = showWall,
                                onToggleWall = { openWall(!showWall) },
                                onTouchSetting = { touched = it },
                                onDimension = onDimension,
                                scroll = sheetScroll,
                                inRoom = inRoom,
                                contentPadding = contentPadding,
                                handle = sheet.takeUnless { beside },
                            ) {
                                if (decoded != null) {
                                    PhotoSection(
                                        photo = decoded.image,
                                        open = showPhoto,
                                        onToggle = {
                                            if (!showPhoto) onAction(EditorAction.Select(null))
                                            photo.onOpen(!showPhoto)
                                        },
                                        tools =
                                            listOfNotNull(
                                                PhotoTool(WALL_CORNERS, photo.onCorners),
                                                PhotoTool(IN_FRONT, photo.onForeground),
                                                find?.let { PhotoTool(FIND_OPENINGS, it) },
                                                PhotoTool(WALL_SIZE, onWallSize),
                                                picking?.let { PhotoTool(CHANGE_PHOTO) { pickingPhoto = true } },
                                            ),
                                        light = state.design.photoLight,
                                        onLight = { onAction(EditorAction.SetPhotoLight(it)) },
                                        contentPadding = contentPadding,
                                    )
                                }
                            }
                        }
                    }
                },
            )
        }
        AddMenu(
            menu = menu,
            state = state,
            onAction = { action ->
                onAction(action)
                if (action is EditorAction.ApplyStyle) offerUndo("${action.style.displayName} applied")
            },
            onClose = { adding = false },
            contentPadding = contentPadding,
            photo = decoded?.let { rememberPreviewPhoto(it.image, it.corners, it.foreground) },
        )
    }
}

private val EditorState.offersHandles: Boolean
    get() =
        scene.handles.any {
            val id = it.id
            (id.layer != null && id.layer == selection) ||
                (id is HandleId.OfOpening && id.opening == selectedOpening)
        }

private suspend fun Scene.toPicture(photo: DecodedPhoto?): ByteArray =
    withContext(Dispatchers.Default) {
        val picture = photo?.let { photoWithTrim(this@toPicture, it.image, it.corners, it.foreground) }
        (picture ?: wallPicture(this@toPicture)).toJpeg()
    }

private fun Wall.heightToFill(width: Dp): Dp =
    if (this.width <=
        Length.Zero
    ) {
        Dp.Infinity
    } else {
        (width - WallPadding * 2) * (height.ticks.toFloat() / this.width.ticks) +
            WallPadding * 2
    }

private fun ImageBitmap.heightToFill(width: Dp): Dp = width * (height.toFloat() / this.width)

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun DesignScreenPreview() = DesignScreenPreview(SampleDesigns.state(selection = SampleDesigns.baseboard))

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun EmptyDesignScreenPreview() = DesignScreenPreview(SampleDesigns.state(SampleDesigns.emptyWall))

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun TypingDesignScreenPreview() =
    DesignScreenPreview(
        SampleDesigns.state(selection = SampleDesigns.chairRail),
        keypad = Measurement.RAIL_CENTER_HEIGHT,
    )

@Preview(widthDp = 860, heightDp = 400)
@Composable
private fun LandscapeDesignScreenPreview() =
    DesignScreenPreview(SampleDesigns.state(SampleDesigns.pictureFrameWall, selection = SampleDesigns.pictureFrames))

@Composable
private fun DesignScreenPreview(
    state: EditorState,
    keypad: Measurement? = null,
) = TrimLabPreview {
    DesignScreen(
        state = state,
        onAction = {},
        onWallSize = {},
        onCutList = {},
        onDimension = {},
        onCustom = { _, _ -> },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        keypad = keypad,
    )
}

internal const val NO_OPENINGS = "No openings found"
internal const val OPENINGS_MARKED = "Openings marked on the wall"
