package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.designs.NameDesignDialog
import io.github.jacobpeterson.trimlab.ui.designs.NewDesignDialog
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.licences.licences
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPickingDialog
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.trimlab.ui.wallsize.MEASURE_WITH_CAMERA

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignTopBar(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onWallSize: () -> Unit,
    onCutList: () -> Unit,
    onLicences: () -> Unit,
    modifier: Modifier = Modifier,
    menuOpen: Boolean = false,
    onMeasure: (() -> Unit)? = null,
    name: String = DEFAULT_DESIGN_NAME,
    onDesigns: () -> Unit = {},
    onClear: () -> Unit = {},
    picking: PhotoPicking? = null,
    hasPhoto: Boolean = false,
) {
    var naming by rememberSaveable { mutableStateOf(false) }
    var startingNew by rememberSaveable { mutableStateOf(false) }
    var pickingPhoto by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(menuOpen) }
    TopAppBar(
        title = {
            Text(
                name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(onClickLabel = "Rename", role = Role.Button) { naming = true },
            )
        },
        modifier = modifier,
        actions = {
            if (onMeasure != null) {
                IconButton(onClick = onMeasure) {
                    AppIcon(AppIcon.MEASURE, MEASURE_WITH_CAMERA, tint = MaterialTheme.colorScheme.primary)
                }
            }
            IconButton(
                onClick = { onAction(EditorAction.Undo) },
                enabled = state.canUndo,
            ) { AppIcon(AppIcon.UNDO, "Undo") }
            IconButton(
                onClick = { onAction(EditorAction.Redo) },
                enabled = state.canRedo,
            ) { AppIcon(AppIcon.REDO, "Redo") }
            Box {
                IconButton(onClick = { menu = true }) { AppIcon(AppIcon.MORE, "More") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Designs") }, onClick = {
                        menu = false
                        onDesigns()
                    })
                    DropdownMenuItem(text = { Text("New design") }, onClick = {
                        menu = false
                        startingNew = true
                    })
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Wall size") }, onClick = {
                        menu = false
                        onWallSize()
                    })
                    DropdownMenuItem(text = { Text("Cut list") }, onClick = {
                        menu = false
                        onCutList()
                    })
                    if (picking != null) {
                        DropdownMenuItem(text = { Text(if (hasPhoto) CHANGE_PHOTO else ADD_PHOTO) }, onClick = {
                            menu = false
                            if (picking.take == null) picking.choose() else pickingPhoto = true
                        })
                    }
                    DropdownMenuItem(
                        text = { Text("Clear design") },
                        enabled = hasPhoto || state.design != state.design.cleared(),
                        onClick = {
                            menu = false
                            onClear()
                        },
                    )
                    HorizontalDivider()
                    UnitSystem.entries.forEach { units ->
                        val chosen = units == state.design.units
                        DropdownMenuItem(
                            text = { Text(units.displayName) },
                            leadingIcon = { RadioButton(selected = chosen, onClick = null) },
                            onClick = {
                                menu = false
                                if (!chosen) onAction(EditorAction.SetUnits(units))
                            },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Open-source licences") }, onClick = {
                        menu = false
                        onLicences()
                    })
                }
            }
        },
    )
    val take = picking?.take
    if (pickingPhoto && take != null) {
        PhotoPickingDialog(take, picking.choose, onDismiss = { pickingPhoto = false })
    }
    if (startingNew) {
        NewDesignDialog(
            onDismiss = { startingNew = false },
            onName = {
                startingNew = false
                onAction(EditorAction.NewDesign(it))
            },
        )
    }
    if (naming) {
        NameDesignDialog(
            title = "Name this design",
            confirm = "Save",
            onDismiss = { naming = false },
            initialName = name,
            onName = {
                naming = false
                onAction(EditorAction.RenameDesign(it))
            },
        )
    }
}

internal const val ADD_PHOTO = "Add a photo of the wall"
internal const val CHANGE_PHOTO = "Change the photo of the wall"

internal val UnitSystem.displayName: String
    get() =
        when (this) {
            UnitSystem.IMPERIAL -> "Inches"
            UnitSystem.METRIC -> "Millimetres"
        }

@Preview(widthDp = 400)
@Composable
private fun DesignTopBarPreview() =
    TrimLabPreview {
        val edited =
            WallEditorViewModel(SampleDesigns.chairRailWall).apply {
                onAction(EditorAction.DeleteLayer(SampleDesigns.baseboard))
            }
        DesignTopBar(
            edited.state.value,
            onAction = {},
            onWallSize = {},
            onCutList = {},
            onLicences = {},
            onMeasure = {},
        )
    }

@Preview(widthDp = 400, heightDp = 560)
@Composable
private fun DesignTopBarMenuPreview() =
    TrimLabPreview {
        DesignTopBar(
            SampleDesigns.state(),
            onAction = {},
            onWallSize = {},
            onCutList = {},
            onLicences = {},
            menuOpen = true,
            picking = PhotoPicking(take = {}, choose = {}),
        )
    }
