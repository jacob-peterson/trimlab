package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.ui.photo.PhotoHistory
import io.github.jacobpeterson.trimlab.ui.photo.photoOrRoom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class OpenDesign(
    val id: Long,
    val name: String,
)

internal class DesignSession(
    initial: SavedDesign,
    private val store: DesignStore?,
    private val editor: WallEditor,
    private val photos: PhotoHistory,
) {
    private val _open = MutableStateFlow(OpenDesign(initial.id, initial.name))
    val open: StateFlow<OpenDesign> = _open.asStateFlow()

    private val saving = Mutex()
    private var saved = initial.design

    suspend fun autosave() {
        if (store == null) return
        editor.state
            .filter { it.settled }
            .map { it.design }
            .distinctUntilChanged()
            .collect {
                saving.withLock {
                    photos.keepOnly(editor.reachablePhotos)
                    store.saveEdit()
                }
            }
    }

    suspend fun open(id: Long) {
        if (id != _open.value.id) switchTo { open(id) }
    }

    suspend fun startNew(name: String) {
        if (name.isNotBlank()) switchTo { create(name.trim(), blankWall()) }
    }

    suspend fun delete(id: Long) {
        if (store == null) return
        saving.withLock {
            store.delete(id)
            if (id == _open.value.id) store.show(store.openLast(orStartWith = blankWall()))
        }
    }

    fun rename(name: String): OpenDesign = _open.updateAndGet { it.copy(name = name.trim()) }

    suspend fun saveName(renamed: OpenDesign) {
        store?.rename(renamed.id, renamed.name)
    }

    suspend fun followPhoto() =
        saving.withLock {
            if (photos.moveTo(editor.state.value.photoVersion)) {
                photos.keepOnly(editor.reachablePhotos)
                store?.setPhoto(_open.value.id, photos.current.value)
            }
        }

    suspend fun setPhotoCorners(corners: PhotoCorners) =
        saving.withLock {
            photos.change { it.copy(corners = corners) }
            store?.setPhotoCorners(_open.value.id, corners)
        }

    suspend fun setPhotoForeground(
        foreground: ByteArray,
        foundIn: ByteArray? = null,
    ) = saving.withLock {
        val photo = photos.current.value ?: return@withLock
        if (foundIn != null && (photo.foreground != null || photo.image !== foundIn)) return@withLock
        photos.change { it.copy(foreground = foreground) }
        store?.setPhotoForeground(_open.value.id, foreground)
    }

    private suspend fun switchTo(next: suspend DesignStore.() -> SavedDesign?) {
        if (store == null) return
        saving.withLock {
            editor.endDrag()
            store.saveEdit()
            store.next()?.let { store.show(it) }
        }
    }

    private suspend fun DesignStore.show(design: SavedDesign) {
        val photo = photoOrRoom(design)
        saved = design.design
        _open.value = OpenDesign(design.id, design.name)
        editor.open(design.design)
        photos.startOver(photo)
    }

    private suspend fun DesignStore.saveEdit() {
        val edited =
            editor.state.value
                .takeIf { it.settled }
                ?.design ?: return
        if (edited == saved) return
        save(_open.value.id, edited)
        saved = edited
    }

    private fun blankWall() = WallDesign.blank(editor.state.value.design.units)
}

internal val EditorState.settled: Boolean get() = dragging == null && scrubbing == null
