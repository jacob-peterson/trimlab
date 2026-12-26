package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.data.ListedDesign
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.ui.components.bottomInset
import io.github.jacobpeterson.trimlab.ui.cutlist.CutListScreen
import io.github.jacobpeterson.trimlab.ui.designs.DesignsScreen
import io.github.jacobpeterson.trimlab.ui.licences.LICENCES
import io.github.jacobpeterson.trimlab.ui.licences.LicencesScreen
import io.github.jacobpeterson.trimlab.ui.photo.CornersScreen
import io.github.jacobpeterson.trimlab.ui.photo.ForegroundScreen
import io.github.jacobpeterson.trimlab.ui.photo.PhotoFinder
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.trimlab.ui.wallsize.WallSetupScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
internal fun AppScreens(
    navigation: AppNavigation,
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    open: OpenDesign,
    saved: Flow<List<ListedDesign>>,
    photo: WallPhoto?,
    onPhotoPlaced: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    finder: PhotoFinder? = null,
    photoOf: suspend (Long) -> WallPhoto? = { null },
) {
    val close = navigation::close
    BoxWithConstraints(modifier) {
        val room = maxHeight - bottomInset
        val wallHeight =
            minOf(
                maxOf(room - EditingControlsHeight, MinWallHeight),
                room * MAX_WALL_SHARE,
            )
        when (navigation.modal) {
            Screen.WALL_SIZE -> {
                WallSetupScreen(
                    state = state,
                    onAction = onAction,
                    onClose = close,
                    wallHeight = wallHeight,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                    initialFocus = navigation.wallFocus,
                )
            }

            Screen.CORNERS -> {
                val placed = navigation.placing
                if (placed == null) {
                    LaunchedEffect(Unit) { close() }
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
                            onPhotoPlaced()
                            close()
                        },
                        onCancel = close,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = contentPadding,
                    )
                }
            }

            Screen.FOREGROUND -> {
                val painted = remember { photo }
                if (painted == null) {
                    LaunchedEffect(Unit) { close() }
                } else {
                    ForegroundScreen(
                        scene = state.scene,
                        units = state.design.units,
                        photo = painted,
                        onDone = {
                            onAction(EditorAction.SetPhotoForeground(it))
                            close()
                        },
                        onCancel = close,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = contentPadding,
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
                    contentPadding = contentPadding,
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
                    contentPadding = contentPadding,
                    photoOf = photoOf,
                )
            }

            Screen.LICENCES -> {
                LicencesScreen(
                    onClose = close,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                )
            }

            Screen.DESIGN -> {}
        }
    }
}

private val EditingControlsHeight = 440.dp
private val MinWallHeight = 160.dp
private const val MAX_WALL_SHARE = 0.45f

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun AppScreensPreview() =
    TrimLabPreview {
        AppScreens(
            navigation = rememberAppNavigation().apply { show(Screen.CUT_LIST) },
            state = SampleDesigns.state(),
            onAction = {},
            open = OpenDesign(id = 0, name = DEFAULT_DESIGN_NAME),
            saved = emptyFlow(),
            photo = null,
            onPhotoPlaced = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
