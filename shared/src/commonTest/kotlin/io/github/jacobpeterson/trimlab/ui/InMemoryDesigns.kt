package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.measure.WallPhoto
import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class InMemoryDesigns(
    vararg designs: SavedDesign,
) : DesignStore {
    private val stored = MutableStateFlow(designs.toList())
    var saved by stored::value
        private set
    private var lastOpen = designs.lastOrNull()?.id
    val saves = mutableListOf<WallDesign>()
    val photos = mutableMapOf<Long, WallPhoto>()

    override fun all(): Flow<List<SavedDesign>> = stored

    override suspend fun openLast(orStartWith: WallDesign): SavedDesign =
        (saved.find { it.id == lastOpen } ?: saved.lastOrNull()) ?: create(DEFAULT_DESIGN_NAME, orStartWith)

    override suspend fun open(id: Long): SavedDesign? = saved.find { it.id == id }?.also { lastOpen = id }

    override suspend fun create(
        name: String,
        design: WallDesign,
    ): SavedDesign =
        SavedDesign((saved.maxOfOrNull { it.id } ?: 0) + 1, name, design).also {
            saved += it
            lastOpen = it.id
        }

    override suspend fun save(
        id: Long,
        design: WallDesign,
    ) {
        saves += design
        saved = saved.map { if (it.id == id) it.copy(design = design) else it }
    }

    override suspend fun rename(
        id: Long,
        name: String,
    ) {
        saved = saved.map { if (it.id == id) it.copy(name = name) else it }
    }

    override suspend fun delete(id: Long) {
        saved = saved.filterNot { it.id == id }
        photos -= id
    }

    override suspend fun photo(id: Long): WallPhoto? = photos[id]

    override suspend fun setPhoto(
        id: Long,
        photo: WallPhoto?,
    ) {
        if (photo == null) photos -= id else photos[id] = photo
    }

    override suspend fun setPhotoCorners(
        id: Long,
        corners: PhotoCorners,
    ) {
        photos[id]?.let { photos[id] = it.copy(corners = corners) }
    }

    override suspend fun setPhotoForeground(
        id: Long,
        foreground: ByteArray,
    ) {
        photos[id]?.let { photos[id] = it.copy(foreground = foreground) }
    }
}
