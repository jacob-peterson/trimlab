package io.github.jacobpeterson.trimlab.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.editor.addOpeningsAt
import io.github.jacobpeterson.trimlab.editor.applyStyle
import io.github.jacobpeterson.trimlab.editor.setBorderFinish
import io.github.jacobpeterson.trimlab.editor.setBoxRows
import io.github.jacobpeterson.trimlab.editor.setColor
import io.github.jacobpeterson.trimlab.editor.setFinish
import io.github.jacobpeterson.trimlab.editor.setLowerWallFinish
import io.github.jacobpeterson.trimlab.editor.setMeasurement
import io.github.jacobpeterson.trimlab.editor.setOverPhoto
import io.github.jacobpeterson.trimlab.editor.setPhotoLight
import io.github.jacobpeterson.trimlab.editor.setSpec
import io.github.jacobpeterson.trimlab.editor.setUnits
import io.github.jacobpeterson.trimlab.editor.setWall
import io.github.jacobpeterson.trimlab.editor.setWallFinish
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.ui.photo.FoundInPhoto
import io.github.jacobpeterson.trimlab.ui.photo.PhotoFinder
import io.github.jacobpeterson.trimlab.ui.photo.PhotoHistory
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class WallEditorViewModel(
    initial: SavedDesign,
    store: DesignStore? = null,
    finder: PhotoFinder? = null,
    photo: WallPhoto? = null,
) : ViewModel() {
    constructor(design: WallDesign) : this(SavedDesign(id = 0, name = DEFAULT_DESIGN_NAME, design = design))

    private val editor = WallEditor(initial.design)

    val state: StateFlow<EditorState> = editor.state

    private val photos = PhotoHistory(photo)
    val photo: StateFlow<WallPhoto?> = photos.current

    private val session = DesignSession(initial, store, editor, photos)
    val open: StateFlow<OpenDesign> = session.open

    init {
        launch { session.autosave() }
        if (finder != null) {
            launch {
                photos.current
                    .map { photo -> photo?.takeIf { it.foreground == null } }
                    .distinctUntilChanged { before, after -> before?.image === after?.image }
                    .collectLatest { photo ->
                        if (photo != null) finder.find(photo)?.let { keep(it, foundIn = photo.image) }
                    }
            }
        }
    }

    fun onAction(action: EditorAction) {
        when (action) {
            is EditorAction.OpenDesign -> launch { session.open(action.id) }
            is EditorAction.NewDesign -> launch { session.startNew(action.name) }
            is EditorAction.DeleteDesign -> launch { session.delete(action.id) }
            is EditorAction.RenameDesign -> rename(action.name)
            is EditorAction.Select -> editor.select(action.layer)
            is EditorAction.AddLayer -> editor.addLayer(action.spec, action.finish)
            is EditorAction.ApplyStyle -> editor.applyStyle(action.style)
            is EditorAction.AddOpening -> editor.addOpening(action.kind, action.color)
            is EditorAction.AddOpeningsAt -> editor.addOpeningsAt(action.holes)
            is EditorAction.DeleteOpening -> editor.deleteOpening(action.opening)
            is EditorAction.DeleteLayer -> editor.deleteLayer(action.layer)
            EditorAction.ClearDesign -> movingThePhoto { editor.clear(evenIfBlank = photos.current.value != null) }
            is EditorAction.SetWall -> setWall(action.width, action.height)
            is EditorAction.SetPhoto -> changePhoto(action.photo, action.wall)
            is EditorAction.SetPhotoCorners -> launch { session.setPhotoCorners(action.corners) }
            is EditorAction.SetPhotoForeground -> launch { session.setPhotoForeground(action.foreground) }
            is EditorAction.SetPhotoLight -> editor.setPhotoLight(action.light)
            is EditorAction.SetColor -> editor.setColor(action.surface, action.color)
            is EditorAction.SetSpec -> editor.setSpec(action.layer, action.spec)
            is EditorAction.SetOverPhoto -> editor.setOverPhoto(action.surface, action.shown)
            is EditorAction.SetUnits -> editor.setUnits(action.units)
            is EditorAction.SetWallFinish -> editor.setWallFinish(action.finish)
            is EditorAction.SetLowerWallFinish -> editor.setLowerWallFinish(action.finish)
            is EditorAction.SelectOpening -> editor.selectOpening(action.opening)
            is EditorAction.SetBorderFinish -> editor.setBorderFinish(action.opening, action.finish)
            is EditorAction.SetHandle -> editor.setHandle(action.handle, action.to)
            is EditorAction.SetLayerFinish -> editor.setFinish(action.layer, action.finish)
            is EditorAction.SetMeasurement -> editor.setMeasurement(action.layer, action.measurement, action.value)
            is EditorAction.SetBoxRows -> editor.setBoxRows(action.layer, action.rows)
            is EditorAction.BeginDrag -> editor.beginDrag(action.handle)
            is EditorAction.DragTo -> editor.dragTo(action.handle, action.value, action.pull, action.across)
            EditorAction.EndDrag -> editor.endDrag()
            is EditorAction.StepHandle -> editor.stepHandle(action.handle, action.steps)
            EditorAction.CancelDrag -> editor.cancelDrag()
            is EditorAction.BeginScrub -> editor.beginScrub(action.layer, action.measurement)
            is EditorAction.ScrubTo -> editor.scrubTo(action.value)
            EditorAction.EndScrub -> editor.endScrub()
            EditorAction.CancelScrub -> editor.cancelScrub()
            EditorAction.Undo -> movingThePhoto { editor.undo() }
            EditorAction.Redo -> movingThePhoto { editor.redo() }
        }
    }

    private fun rename(name: String) {
        if (name.isBlank()) return
        val renamed = session.rename(name)
        launch { session.saveName(renamed) }
    }

    private fun movingThePhoto(move: () -> Unit) {
        move()
        launch { session.followPhoto() }
    }

    private fun changePhoto(
        photo: WallPhoto,
        wall: Wall?,
    ) = movingThePhoto {
        editor.changePhoto(wall)
        photos.add(state.value.photoVersion, photo)
    }

    private fun setWall(
        width: Length,
        height: Length,
    ) = editor.setWall(width, height, openingsStretch = photos.current.value != null)

    private suspend fun keep(
        found: FoundInPhoto,
        foundIn: ByteArray,
    ) {
        state.first { it.settled }
        if (photos.current.value?.image === foundIn) editor.addOpeningsAt(found.openings)
        session.setPhotoForeground(found.foreground, foundIn)
    }

    private fun launch(work: suspend () -> Unit) {
        viewModelScope.launch { work() }
    }
}
