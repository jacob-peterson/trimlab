package io.github.jacobpeterson.trimlab.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.editor.cancelScrub
import io.github.jacobpeterson.trimlab.editor.endScrub
import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.measure.WallPhoto
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.ui.photo.ForegroundFinder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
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
    finder: ForegroundFinder? = null,
) : ViewModel() {
    constructor(design: WallDesign) : this(SavedDesign(id = 0, name = DEFAULT_DESIGN_NAME, design = design))

    private val editor = WallEditor(initial.design)

    val state: StateFlow<EditorState> = editor.state

    private val _open = MutableStateFlow(OpenDesign(initial.id, initial.name))
    val open: StateFlow<OpenDesign> = _open.asStateFlow()

    private val _photo = MutableStateFlow<WallPhoto?>(null)
    val photo: StateFlow<WallPhoto?> = _photo.asStateFlow()

    private val saving = Mutex()
    private var saved = initial.design
    private var photoClear = 0
    private val photosByClear = mutableMapOf<Int, WallPhoto?>()

    init {
        if (store != null) {
            viewModelScope.launch { saving.withLock { _photo.value = store.photo(initial.id) } }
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
                        if (photo != null) finder.find(photo)?.let { setPhotoForeground(it, foundIn = photo.image) }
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
            is EditorAction.AddLayer -> editor.addLayer(action.spec, action.color)
            is EditorAction.AddOpening -> editor.addOpening(action.kind, action.color)
            is EditorAction.DeleteOpening -> editor.deleteOpening(action.opening)
            is EditorAction.DeleteLayer -> editor.deleteLayer(action.layer)
            EditorAction.ClearDesign -> movingThePhoto { editor.clear(evenIfBlank = _photo.value != null) }
            is EditorAction.SetWall -> editor.setWall(action.width, action.height)
            is EditorAction.ApplyMeasurement -> editor.applyMeasurement(action.measurement)
            is EditorAction.SetPhoto -> setPhoto(action.photo)
            is EditorAction.SetPhotoCorners -> setPhotoCorners(action.corners)
            is EditorAction.SetPhotoForeground -> setPhotoForeground(action.foreground)
            is EditorAction.SetOverPhoto -> editor.setOverPhoto(action.surface, action.shown)
            is EditorAction.SetUnits -> editor.setUnits(action.units)
            is EditorAction.SetWallColor -> editor.setColor(Surface.Wall, action.color)
            is EditorAction.SetLowerWallColor -> editor.setColor(Surface.LowerWall, action.color)
            is EditorAction.SelectOpening -> editor.selectOpening(action.opening)
            is EditorAction.SetOpeningColor -> editor.setColor(Surface.Opening(action.opening), action.color)
            is EditorAction.SetHandle -> editor.setHandle(action.handle, action.to)
            is EditorAction.SetLayerColor -> editor.setColor(Surface.Layer(action.layer), action.color)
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
                val clear = state.value.clear
                if (clear != photoClear) {
                    photosByClear[photoClear] = _photo.value
                    photoClear = clear
                    _photo.value = photosByClear[clear]
                    store?.setPhoto(_open.value.id, _photo.value)
                }
            }
        }
    }

    private fun setPhoto(photo: WallPhoto) {
        viewModelScope.launch {
            saving.withLock {
                _photo.value = photo
                store?.setPhoto(_open.value.id, photo)
            }
        }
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
        saved = design.design
        _photo.value = null
        photoClear = 0
        photosByClear.clear()
        _open.value = OpenDesign(design.id, design.name)
        editor.open(design.design)
        _photo.value = photo(design.id)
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
