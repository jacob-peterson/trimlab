package io.github.jacobpeterson.trimlab.ui

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.rememberCoroutineScope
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
import io.github.jacobpeterson.trimlab.data.ListedDesign
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.handles.dimension
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.color.SavedColorStore
import io.github.jacobpeterson.trimlab.ui.color.SavedColors
import io.github.jacobpeterson.trimlab.ui.color.rememberSavedColors
import io.github.jacobpeterson.trimlab.ui.components.ModalScreen
import io.github.jacobpeterson.trimlab.ui.components.beneath
import io.github.jacobpeterson.trimlab.ui.components.topAndSideInsets
import io.github.jacobpeterson.trimlab.ui.design.DesignPhoto
import io.github.jacobpeterson.trimlab.ui.design.DesignScreen
import io.github.jacobpeterson.trimlab.ui.design.HintStore
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import io.github.jacobpeterson.trimlab.ui.design.rememberSavedHints
import io.github.jacobpeterson.trimlab.ui.layers.measuresSelected
import io.github.jacobpeterson.trimlab.ui.licences.LICENCES
import io.github.jacobpeterson.trimlab.ui.photo.CameraBlockedDialog
import io.github.jacobpeterson.trimlab.ui.photo.PhotoFinder
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.photoOrRoom
import io.github.jacobpeterson.trimlab.ui.photo.rememberOpenAppSettings
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoFinder
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.rememberPhotoSharing
import io.github.jacobpeterson.trimlab.ui.photo.wallIn
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

@Composable
fun App(
    hints: HintStore = rememberSavedHints(),
    savedColors: SavedColorStore = rememberSavedColors(),
    designs: DesignStore = rememberDesignStore(),
) {
    val opened by produceState<Pair<SavedDesign, WallPhoto?>?>(null, designs) {
        val last = designs.openLast(orStartWith = WallDesign.blank())
        value = last to designs.photoOrRoom(last)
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
        designs::photo,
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
    saved: Flow<List<ListedDesign>> = emptyFlow(),
    photo: WallPhoto? = null,
    photoPicking: @Composable (onPhoto: (ByteArray) -> Unit, onCameraBlocked: () -> Unit) -> PhotoPicking? =
        { _, _ -> null },
    onSharePhoto: (suspend (jpeg: ByteArray) -> Unit)? = null,
    finder: PhotoFinder? = null,
    openSettings: (() -> Unit)? = null,
    photoOf: suspend (Long) -> WallPhoto? = { null },
) {
    val navigation = rememberAppNavigation()
    val designing = navigation.screen == Screen.DESIGN
    val modalOpen = remember { MutableTransitionState(!designing) }
    modalOpen.targetState = !designing
    val scope = rememberCoroutineScope()
    var cameraBlocked by remember { mutableStateOf(false) }
    var photoOpen by rememberSaveable(open.id) { mutableStateOf(false) }
    val picking =
        photoPicking(
            { navigation.showCorners(WallPhoto(it, StartingCorners)) },
            { cameraBlocked = true },
        )
    val typing = navigation.typing?.takeIf { state.measuresSelected(it) }
    LaunchedEffect(typing) { if (typing == null) navigation.typing = null }
    val openMeasurement = { layer: LayerId, edited: Measurement ->
        if (state.selection != layer) onAction(EditorAction.Select(layer))
        navigation.typing = edited
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !designing || typing != null || state.selection != null || state.selectedOpening != null,
        onBackCompleted = {
            when {
                !designing -> navigation.close()
                typing != null -> navigation.typing = null
                else -> onAction(EditorAction.Select(null))
            }
        },
    )

    TrimLabTheme {
        CompositionLocalProvider(LocalSavedColors provides savedColors) {
            if (cameraBlocked) CameraBlockedDialog(openSettings, onDismiss = { cameraBlocked = false })
            Surface(modifier = Modifier.fillMaxSize()) {
                val sides = PaddingValues(horizontal = ScreenPadding)
                key(open.id) {
                    DesignScreen(
                        state = state,
                        onAction = onAction,
                        onWallSize = { navigation.showWallSize() },
                        onCutList = { navigation.show(Screen.CUT_LIST) },
                        onDimension = { dimension ->
                            when (dimension) {
                                Dimension.WallWidth, Dimension.WallHeight -> navigation.showWallSize(dimension)
                                is Dimension.Of -> openMeasurement(dimension.layer, dimension.measurement)
                            }
                        },
                        onCustom = openMeasurement,
                        modifier = Modifier.fillMaxSize().beneath(modalOpen),
                        clearOfEdges = Modifier.windowInsetsPadding(topAndSideInsets).padding(top = 8.dp),
                        contentPadding = sides,
                        keypad = typing.takeIf { designing },
                        onCloseKeypad = { navigation.typing = null },
                        onLicences = { navigation.show(Screen.LICENCES) },
                        hints = hints,
                        name = open.name,
                        onDesigns = { navigation.show(Screen.DESIGNS) },
                        photo =
                            DesignPhoto(
                                wall = photo,
                                picking = picking,
                                open = photoOpen,
                                onOpen = { photoOpen = it },
                                onRoom = { room ->
                                    val wall = state.design.wallIn(room)
                                    scope.launch { onAction(EditorAction.SetPhoto(room.photo(), wall)) }
                                },
                                onCorners = { navigation.showCorners(photo) },
                                onForeground = { navigation.show(Screen.FOREGROUND) },
                                onShare = onSharePhoto,
                                findOpenings =
                                    photo?.let { searched ->
                                        finder?.let { { it.find(searched)?.openings.orEmpty() } }
                                    },
                            ),
                    )
                }
                ModalScreen(modalOpen) {
                    AppScreens(
                        navigation = navigation,
                        state = state,
                        onAction = onAction,
                        open = open,
                        saved = saved,
                        photo = photo,
                        onPhotoPlaced = {
                            photoOpen = true
                            onAction(EditorAction.Select(null))
                        },
                        contentPadding = sides,
                        finder = finder,
                        photoOf = photoOf,
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun TrimLabAppPreview() = TrimLabApp(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {})

private val ScreenPadding = 16.dp
