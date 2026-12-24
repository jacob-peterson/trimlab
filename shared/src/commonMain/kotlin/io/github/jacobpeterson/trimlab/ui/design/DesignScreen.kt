package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.view.WallHole
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WALL
import io.github.jacobpeterson.trimlab.ui.bottomControlsLift
import io.github.jacobpeterson.trimlab.ui.canvas.WallPadding
import io.github.jacobpeterson.trimlab.ui.layers.AddTrimSheet
import io.github.jacobpeterson.trimlab.ui.layers.LayerPanel
import io.github.jacobpeterson.trimlab.ui.layers.PreviewPhoto
import io.github.jacobpeterson.trimlab.ui.layers.WallSection
import io.github.jacobpeterson.trimlab.ui.layers.measuresSelected
import io.github.jacobpeterson.trimlab.ui.layers.rememberPreviewPhoto
import io.github.jacobpeterson.trimlab.ui.photo.CHANGE_PHOTO
import io.github.jacobpeterson.trimlab.ui.photo.FIND_OPENINGS
import io.github.jacobpeterson.trimlab.ui.photo.IN_FRONT
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPickingDialog
import io.github.jacobpeterson.trimlab.ui.photo.PhotoSection
import io.github.jacobpeterson.trimlab.ui.photo.PhotoTool
import io.github.jacobpeterson.trimlab.ui.photo.WALL_CORNERS
import io.github.jacobpeterson.trimlab.ui.photo.WALL_SIZE
import io.github.jacobpeterson.trimlab.ui.photo.photoWithTrim
import io.github.jacobpeterson.trimlab.ui.photo.rememberImage
import io.github.jacobpeterson.trimlab.ui.photo.toJpeg
import io.github.jacobpeterson.trimlab.ui.photo.wallPicture
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.trimlab.ui.theme.behindGlass
import io.github.jacobpeterson.trimlab.ui.theme.rememberBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignScreen(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onWallSize: () -> Unit,
    onCutList: () -> Unit,
    onDimension: (Dimension) -> Unit,
    onCustom: (LayerId, Measurement) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    keypad: Measurement? = null,
    onCloseKeypad: () -> Unit = {},
    onLicences: () -> Unit = {},
    hints: HintStore = remember { InMemoryHints() },
    name: String = DEFAULT_DESIGN_NAME,
    onDesigns: () -> Unit = {},
    photo: WallPhoto? = null,
    picking: PhotoPicking? = null,
    photoShown: Boolean = true,
    onPhotoShown: (Boolean) -> Unit = {},
    photoOpen: Boolean = false,
    onPhotoOpen: (Boolean) -> Unit = {},
    drawnWall: Boolean = true,
    onDrawnWall: (Boolean) -> Unit = {},
    onCorners: () -> Unit = {},
    onForeground: () -> Unit = {},
    onSharePhoto: ((jpeg: ByteArray) -> Unit)? = null,
    findOpenings: (suspend () -> List<WallHole>)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val sheetScroll = rememberScrollState()
    val sheet = rememberSheet()
    val scope = rememberCoroutineScope()
    var wallOpen by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var pickingPhoto by rememberSaveable { mutableStateOf(false) }
    val image = rememberImage(photo?.image)
    val foreground = rememberImage(photo?.foreground)
    val inRoom = photo != null && photoShown
    val starting = picking != null && photo == null && !drawnWall && state.design.isBlank
    var touched by remember { mutableStateOf<Dimension?>(null) }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = adding,
        onBackCompleted = { adding = false },
    )
    LaunchedEffect(state.selection, state.selectedOpening) {
        if (state.selection != null || state.selectedOpening != null) {
            wallOpen = false
            onPhotoOpen(false)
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
    var finding by remember { mutableStateOf(false) }
    val find: (() -> Unit)? =
        findOpenings?.let { search ->
            {
                if (!finding) {
                    finding = true
                    scope.launch {
                        val holes = search()
                        finding = false
                        onAction(EditorAction.AddOpeningsAt(holes))
                        snackbar.showSnackbar(if (holes.isEmpty()) NO_OPENINGS else OPENINGS_MARKED)
                    }
                }
            }
        }
    var sharing by remember { mutableStateOf(false) }
    val share: (() -> Unit)? =
        onSharePhoto?.takeUnless { starting || (inRoom && image == null) }?.let { send ->
            {
                if (!sharing) {
                    sharing = true
                    scope.launch {
                        val picture =
                            withContext(Dispatchers.Default) {
                                if (inRoom && image != null) {
                                    photoWithTrim(state.scene, image, photo.corners, foreground)
                                } else {
                                    wallPicture(state.scene)
                                }.toJpeg()
                            }
                        sharing = false
                        send(picture)
                    }
                }
            }
        }
    val pickPhoto: (() -> Unit)? =
        picking?.let { { if (it.take == null) it.choose() else pickingPhoto = true } }
    val nothingSelected = state.selection == null && state.selectedOpening == null
    val showWall = wallOpen && !photoOpen && nothingSelected
    val showPhoto = photoOpen && nothingSelected
    val openWall = { open: Boolean ->
        if (open) onAction(EditorAction.Select(null))
        wallOpen = open
        onPhotoOpen(false)
    }
    val typing =
        keypad?.takeIf { state.measuresSelected(it) }
    val take = picking?.take
    if (pickingPhoto && take != null) {
        PhotoPickingDialog(take, picking.choose, onDismiss = { pickingPhoto = false })
    }
    val menu = remember { MutableTransitionState(adding) }
    menu.targetState = adding
    val covered = menu.isIdle && menu.currentState
    val backdrop = rememberBackdrop()
    val window = LocalWindowInfo.current.containerSize
    Box(modifier) {
        Scaffold(
            modifier =
                Modifier
                    .fillMaxSize()
                    .then(if (adding) Modifier.clearAndSetSemantics {} else Modifier)
                    .drawWithContent { if (!covered) drawContent() },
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
                        onDrawnWall(photo == null)
                        onAction(EditorAction.ClearDesign)
                        offerUndo("Design cleared")
                    },
                    hasPhoto = photo != null,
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
                    onDrawnWall = { onDrawnWall(true) },
                    modifier = Modifier.padding(padding).fillMaxSize().behindGlass(backdrop),
                    contentPadding = contentPadding,
                )
                return@Scaffold
            }
            BoxWithConstraints(Modifier.padding(padding).fillMaxSize().behindGlass(backdrop)) {
                val hinting =
                    !hints.seen(Hint.DRAG) && typing == null &&
                        state.scene.handles.any {
                            val id = it.id
                            (id.layer != null && id.layer == state.selection) ||
                                (id is HandleId.OfOpening && id.opening == state.selectedOpening)
                        }
                val picture =
                    image?.takeIf { inRoom }?.heightToFill(maxWidth) ?: state.design.wall.heightToFill(maxWidth)
                val tops = SheetTops(maxHeight, picture, ClearOfTheControls + bottomControlsLift)
                val settled = sheet.topWithin(tops)
                val keypadTop = with(LocalDensity.current) { (maxHeight - KeypadSheetHeight).roundToPx() }
                val fullTop = with(LocalDensity.current) { tops.full.roundToPx() }
                val top = {
                    when {
                        typing != null -> maxOf(keypadTop, fullTop)
                        else -> settled()
                    }
                }
                val beside = maxWidth > maxHeight
                val sideWidth = minOf(SidePanelWidth, maxWidth / 2)
                val wallSpot: @Composable (Modifier) -> Unit = { placed ->
                    Box(placed) {
                        if (photo != null && photoShown) {
                            if (image != null) {
                                EditablePhoto(
                                    state = state,
                                    onAction = shaping,
                                    photo = image,
                                    corners = photo.corners,
                                    modifier = Modifier.fillMaxSize().testTag(WALL),
                                    foreground = foreground,
                                    highlight = touched,
                                    onDimension = onDimension,
                                )
                            }
                        } else {
                            EditableWall(
                                state = state,
                                onAction = shaping,
                                modifier = Modifier.fillMaxSize().testTag(WALL),
                                wallHandles = showWall,
                                highlight = touched,
                                onDimension = onDimension,
                            )
                            if (state.design.isBlank) {
                                EmptyWallInvite(
                                    onAdd = { adding = true },
                                    modifier = Modifier.align(Alignment.Center).padding(contentPadding),
                                )
                            }
                        }
                        if (hinting) {
                            DragHint(
                                onDismiss = { hints.markSeen(Hint.DRAG) },
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 8.dp)
                                        .padding(contentPadding),
                            )
                        }
                    }
                }
                val panel: @Composable (Modifier, Shape) -> Unit = { placed, shape ->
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
                                if (image != null) {
                                    PhotoSection(
                                        photo = image,
                                        shown = photoShown,
                                        onShown = onPhotoShown,
                                        open = showPhoto,
                                        onToggle = {
                                            if (!showPhoto) onAction(EditorAction.Select(null))
                                            onPhotoOpen(!showPhoto)
                                        },
                                        tools =
                                            listOfNotNull(
                                                PhotoTool(WALL_CORNERS, onCorners),
                                                PhotoTool(IN_FRONT, onForeground),
                                                find?.let { PhotoTool(FIND_OPENINGS, it) },
                                                PhotoTool(WALL_SIZE, onWallSize),
                                                pickPhoto?.let { PhotoTool(CHANGE_PHOTO, it) },
                                            ),
                                        light = state.design.photoLight,
                                        onLight = { onAction(EditorAction.SetPhotoLight(it)) },
                                        onDelete = {
                                            onDrawnWall(true)
                                            onPhotoOpen(false)
                                            onAction(EditorAction.DeletePhoto)
                                            offerUndo("Photo deleted")
                                        },
                                        contentPadding = contentPadding,
                                    )
                                }
                            }
                        }
                    }
                }
                if (beside) {
                    Row(Modifier.fillMaxSize()) {
                        wallSpot(Modifier.weight(1f).fillMaxHeight())
                        panel(
                            Modifier
                                .width(
                                    sideWidth,
                                ).fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End)),
                            SidePanelShape,
                        )
                    }
                } else {
                    Box(Modifier.fillMaxSize()) {
                        wallSpot(Modifier.fillMaxWidth().between({ 0 }) { top() })
                        panel(Modifier.fillMaxWidth().between(top) { it }, BottomSheetDefaults.ExpandedShape)
                    }
                }
            }
        }
        AddMenu(
            menu = menu,
            state = state,
            onAction = onAction,
            onClose = { adding = false },
            contentPadding = contentPadding,
            photo =
                if (photo != null && photoShown && image != null) {
                    rememberPreviewPhoto(image, photo.corners, foreground)
                } else {
                    null
                },
            onPhoto = pickPhoto.takeIf { photo == null },
        )
    }
}

@Composable
private fun AddMenu(
    menu: MutableTransitionState<Boolean>,
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onClose: () -> Unit,
    contentPadding: PaddingValues,
    photo: PreviewPhoto?,
    onPhoto: (() -> Unit)?,
) {
    val open = menu.targetState
    var offered by remember { mutableStateOf(state) }
    LaunchedEffect(open, state) { if (open) offered = state }
    AnimatedVisibility(
        visibleState = menu,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
    ) {
        Surface(Modifier.fillMaxSize()) {
            AddTrimSheet(
                state = if (open) state else offered,
                onAction = { if (open) onAction(it) },
                onClose = onClose,
                contentPadding = contentPadding,
                photo = photo,
                onPhoto = onPhoto,
            )
        }
    }
}

private fun Modifier.between(
    top: () -> Int,
    bottom: (height: Int) -> Int,
): Modifier =
    layout { measurable, constraints ->
        val start = top()
        val height = (bottom(constraints.maxHeight) - start).coerceAtLeast(0)
        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
        layout(placeable.width, constraints.maxHeight) { placeable.place(0, start) }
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

@Composable
private fun LayerSheet(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onCustom: (LayerId, Measurement) -> Unit,
    onDeleted: (String) -> Unit,
    wallOpen: Boolean,
    onToggleWall: () -> Unit,
    onTouchSetting: (Dimension?) -> Unit,
    onDimension: (Dimension) -> Unit,
    scroll: ScrollState,
    inRoom: Boolean,
    contentPadding: PaddingValues,
    handle: AnchoredDraggableState<SheetStop>?,
    photoLayer: @Composable () -> Unit,
) {
    val clearOfTheControls = ClearOfTheControls + bottomControlsLift
    Column(Modifier.fillMaxSize().testTag(LAYER_SHEET)) {
        if (handle != null) SheetHandle(handle)
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .then(if (handle == null) Modifier else Modifier.tuckedBelow(handle, clearOfTheControls))
                .verticalScroll(scroll)
                .padding(top = if (handle == null) 16.dp else 0.dp, bottom = clearOfTheControls),
        ) {
            LayerPanel(
                state = state,
                onAction = onAction,
                modifier = Modifier.fillMaxWidth(),
                onEditMeasurement = onCustom,
                onDeleted = onDeleted,
                inRoom = inRoom,
                contentPadding = contentPadding,
                onTouchSetting = { measurement ->
                    onTouchSetting(measurement?.let { m -> state.selection?.let { Dimension.Of(it, m) } })
                },
            )
            WallSection(
                state = state,
                open = wallOpen,
                onToggle = onToggleWall,
                onAction = onAction,
                modifier = Modifier.padding(vertical = 2.dp),
                contentPadding = contentPadding,
                onDimension = onDimension,
                onTouchSetting = onTouchSetting,
                inRoom = inRoom,
            )
            photoLayer()
        }
    }
}

internal const val LAYER_SHEET = "layer-sheet"

private val ClearOfTheControls = 96.dp
private val KeypadSheetHeight = 440.dp
private val SidePanelWidth = 380.dp
private val SidePanelShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)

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

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun AddMenuPreview() =
    TrimLabPreview {
        AddMenu(
            menu = MutableTransitionState(true),
            state = SampleDesigns.state(),
            onAction = {},
            onClose = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
            photo = null,
            onPhoto = {},
        )
    }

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
