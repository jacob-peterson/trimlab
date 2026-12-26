package io.github.jacobpeterson.trimlab.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.editor.applyStyle
import io.github.jacobpeterson.trimlab.editor.cancelScrub
import io.github.jacobpeterson.trimlab.editor.endScrub
import io.github.jacobpeterson.trimlab.editor.setBayCount
import io.github.jacobpeterson.trimlab.editor.setBorderFinish
import io.github.jacobpeterson.trimlab.editor.setBuiltInStyle
import io.github.jacobpeterson.trimlab.editor.setFinish
import io.github.jacobpeterson.trimlab.editor.setFurnishing
import io.github.jacobpeterson.trimlab.editor.setLowerWallFinish
import io.github.jacobpeterson.trimlab.editor.setMantelStyle
import io.github.jacobpeterson.trimlab.editor.setPhotoLight
import io.github.jacobpeterson.trimlab.editor.setShelfContents
import io.github.jacobpeterson.trimlab.editor.setShelfCount
import io.github.jacobpeterson.trimlab.editor.setSpeakerStyle
import io.github.jacobpeterson.trimlab.editor.setUnits
import io.github.jacobpeterson.trimlab.editor.setWallFinish
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.ui.photo.FoundInPhoto
import io.github.jacobpeterson.trimlab.ui.photo.PhotoFinder
import io.github.jacobpeterson.trimlab.ui.photo.photoOrRoom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class OpenDesign(
    val id: Long,
    val name: String,
)

class WallEditorViewModel(
    initial: SavedDesign,
    private val store: DesignStore? = null,
    finder: PhotoFinder? = null,
    photo: WallPhoto? = null,
) : ViewModel() {
    constructor(design: WallDesign) : this(SavedDesign(id = 0, name = DEFAULT_DESIGN_NAME, design = design))

    private val editor = WallEditor(initial.design)

    val state: StateFlow<EditorState> = editor.state

    private val _open = MutableStateFlow(OpenDesign(initial.id, initial.name))
    val open: StateFlow<OpenDesign> = _open.asStateFlow()

    private val _photo = MutableStateFlow(photo)
    val photo: StateFlow<WallPhoto?> = _photo.asStateFlow()

    private val saving = Mutex()
    private var saved = initial.design
    private var photoVersion = 0
    private val photosByVersion = mutableMapOf<Int, WallPhoto?>()

    init {
        if (store != null) {
            viewModelScope.launch {
                state
                    .filter { it.settled }
                    .map { it.design }
                    .distinctUntilChanged()
                    .collect { saving.withLock { store.saveEdit() } }
            }
        }
        if (finder != null) {
            viewModelScope.launch {
                _photo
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
            is EditorAction.OpenDesign -> open(action.id)
            is EditorAction.NewDesign -> startNew(action.name)
            is EditorAction.DeleteDesign -> delete(action.id)
            is EditorAction.RenameDesign -> rename(action.name)
            is EditorAction.Select -> editor.select(action.layer)
            is EditorAction.AddLayer -> editor.addLayer(action.spec, action.finish)
            is EditorAction.ApplyStyle -> editor.applyStyle(action.style)
            is EditorAction.AddOpening -> editor.addOpening(action.kind, action.color)
            is EditorAction.AddOpeningsAt -> editor.addOpeningsAt(action.holes)
            is EditorAction.DeleteOpening -> editor.deleteOpening(action.opening)
            is EditorAction.DeleteLayer -> editor.deleteLayer(action.layer)
            EditorAction.ClearDesign -> movingThePhoto { editor.clear(evenIfBlank = _photo.value != null) }
            is EditorAction.SetWall -> setWall(action.width, action.height)
            is EditorAction.SetPhoto -> changePhoto(action.photo, action.wall)
            is EditorAction.SetPhotoCorners -> setPhotoCorners(action.corners)
            is EditorAction.SetPhotoForeground -> setPhotoForeground(action.foreground)
            is EditorAction.SetPhotoLight -> editor.setPhotoLight(action.light)
            is EditorAction.SetOverPhoto -> editor.setOverPhoto(action.surface, action.shown)
            is EditorAction.SetUnits -> editor.setUnits(action.units)
            is EditorAction.SetWallColor -> editor.setColor(Surface.Wall, action.color)
            is EditorAction.SetLowerWallColor -> editor.setColor(Surface.LowerWall, action.color)
            is EditorAction.SetShelfCount -> editor.setShelfCount(action.layer, action.count)
            is EditorAction.SetBuiltInStyle -> editor.setBuiltInStyle(action.layer, action.style)
            is EditorAction.SetShelfContents -> editor.setShelfContents(action.layer, action.contents)
            is EditorAction.SetBayCount -> editor.setBayCount(action.layer, action.count)
            is EditorAction.SetSpeakerStyle -> editor.setSpeakerStyle(action.layer, action.style)
            is EditorAction.SetFurnishing -> editor.setFurnishing(action.layer, action.furnishing)
            is EditorAction.SetMantelStyle -> editor.setMantelStyle(action.layer, action.style)
            is EditorAction.SetWallFinish -> editor.setWallFinish(action.finish)
            is EditorAction.SetLowerWallFinish -> editor.setLowerWallFinish(action.finish)
            is EditorAction.SelectOpening -> editor.selectOpening(action.opening)
            is EditorAction.SetBorderFinish -> editor.setBorderFinish(action.opening, action.finish)
            is EditorAction.SetOpeningColor -> editor.setColor(Surface.Opening(action.opening), action.color)
            is EditorAction.SetHandle -> editor.setHandle(action.handle, action.to)
            is EditorAction.SetLayerColor -> editor.setColor(Surface.Layer(action.layer), action.color)
            is EditorAction.SetLayerFinish -> editor.setFinish(action.layer, action.finish)
            is EditorAction.SetMeasurement -> editor.setMeasurement(action.layer, action.measurement, action.value)
            is EditorAction.SetRegion -> editor.setRegion(action.layer, action.region)
            is EditorAction.SetBalance -> editor.setBalance(action.layer, action.balance)
            is EditorAction.SetProfile -> editor.setProfile(action.layer, action.profile)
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

    private fun open(id: Long) {
        if (store == null || id == _open.value.id) return
        viewModelScope.launch { switchTo(store) { store.open(id) } }
    }

    private fun startNew(name: String) {
        if (store == null || name.isBlank()) return
        val blank = blankWall()
        viewModelScope.launch { switchTo(store) { store.create(name.trim(), blank) } }
    }

    private suspend fun switchTo(
        store: DesignStore,
        next: suspend () -> SavedDesign?,
    ) = saving.withLock {
        editor.endDrag()
        store.saveEdit()
        next()?.let { store.show(it) }
    }

    private fun delete(id: Long) {
        if (store == null) return
        viewModelScope.launch {
            saving.withLock {
                store.delete(id)
                if (id == _open.value.id) store.show(store.openLast(orStartWith = blankWall()))
            }
        }
    }

    private fun movingThePhoto(move: () -> Unit) {
        move()
        viewModelScope.launch {
            saving.withLock {
                val version = state.value.photoVersion
                if (version != photoVersion) {
                    photosByVersion[photoVersion] = _photo.value
                    photoVersion = version
                    _photo.value = photosByVersion[version]
                    store?.setPhoto(_open.value.id, _photo.value)
                }
            }
        }
    }

    private fun changePhoto(
        photo: WallPhoto,
        wall: Wall?,
    ) = movingThePhoto {
        editor.changePhoto(wall)
        photosByVersion[state.value.photoVersion] = photo
    }

    private fun setWall(
        width: Length,
        height: Length,
    ) = editor.setWall(width, height, openingsStretch = _photo.value != null)

    private suspend fun keep(
        found: FoundInPhoto,
        foundIn: ByteArray,
    ) {
        state.first { it.settled }
        if (_photo.value?.image === foundIn) editor.addOpeningsAt(found.openings)
        setPhotoForeground(found.foreground, foundIn)
    }

    private fun setPhotoCorners(corners: PhotoCorners) {
        viewModelScope.launch {
            saving.withLock {
                _photo.update { photo -> photo?.copy(corners = corners) }
                store?.setPhotoCorners(_open.value.id, corners)
            }
        }
    }

    private fun setPhotoForeground(
        foreground: ByteArray,
        foundIn: ByteArray? = null,
    ) {
        viewModelScope.launch {
            saving.withLock {
                val photo = _photo.value ?: return@withLock
                if (foundIn != null && (photo.foreground != null || photo.image !== foundIn)) return@withLock
                _photo.value = photo.copy(foreground = foreground)
                store?.setPhotoForeground(_open.value.id, foreground)
            }
        }
    }

    private suspend fun DesignStore.show(design: SavedDesign) {
        val photo = photoOrRoom(design)
        saved = design.design
        photoVersion = 0
        photosByVersion.clear()
        _open.value = OpenDesign(design.id, design.name)
        editor.open(design.design)
        _photo.value = photo
    }

    private fun blankWall() = SampleDesigns.emptyWall.copy(units = state.value.design.units)

    private suspend fun DesignStore.saveEdit() {
        val edited = state.value.takeIf { it.settled }?.design ?: return
        if (edited == saved) return
        save(_open.value.id, edited)
        saved = edited
    }

    private fun rename(name: String) {
        if (name.isBlank()) return
        val renamed = _open.updateAndGet { it.copy(name = name.trim()) }
        viewModelScope.launch { store?.rename(renamed.id, renamed.name) }
    }
}

private val EditorState.settled: Boolean get() = dragging == null && scrubbing == null
