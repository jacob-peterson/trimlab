package io.github.jacobpeterson.trimlab.data

import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

const val DEFAULT_DESIGN_NAME = "My wall"

sealed interface ListedDesign {
    val id: Long
    val name: String
}

data class SavedDesign(
    override val id: Long,
    override val name: String,
    val design: WallDesign,
) : ListedDesign

data class UnreadableDesign(
    override val id: Long,
    override val name: String,
) : ListedDesign

interface DesignPhotos {
    suspend fun photo(id: Long): WallPhoto?

    suspend fun setPhoto(
        id: Long,
        photo: WallPhoto?,
    )

    suspend fun setPhotoCorners(
        id: Long,
        corners: PhotoCorners,
    )

    suspend fun setPhotoForeground(
        id: Long,
        foreground: ByteArray,
    )
}

interface DesignStore : DesignPhotos {
    fun all(): Flow<List<ListedDesign>>

    suspend fun openLast(orStartWith: WallDesign): SavedDesign

    suspend fun open(id: Long): SavedDesign?

    suspend fun create(
        name: String,
        design: WallDesign,
    ): SavedDesign

    suspend fun save(
        id: Long,
        design: WallDesign,
    )

    suspend fun rename(
        id: Long,
        name: String,
    )

    suspend fun delete(id: Long)
}

class RoomDesignStore(
    private val designs: DesignDao,
    private val photos: PhotoFiles,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : DesignStore {
    override fun all(): Flow<List<ListedDesign>> =
        designs
            .all()
            .map { rows ->
                rows.map { it.saved() ?: UnreadableDesign(it.id, it.name) }
            }.flowOn(Dispatchers.Default)

    override suspend fun openLast(orStartWith: WallDesign): SavedDesign =
        designs.lastOpened()?.saved() ?: create(DEFAULT_DESIGN_NAME, orStartWith)

    override suspend fun open(id: Long): SavedDesign? =
        designs.byId(id)?.saved()?.also { designs.setOpenedAt(id, now()) }

    override suspend fun save(
        id: Long,
        design: WallDesign,
    ) = designs.setDocument(id, design.toDocument(), now())

    override suspend fun rename(
        id: Long,
        name: String,
    ) = designs.setName(id, name)

    override suspend fun delete(id: Long) {
        val files = designs.byId(id)?.files.orEmpty()
        designs.delete(id)
        files.forEach { photos.delete(it) }
    }

    override suspend fun photo(id: Long): WallPhoto? {
        val row = designs.byId(id)
        val corners = row?.photoCorners?.let(::photoCornersFromText) ?: return null
        val image = row.photoFile?.let { photos.read(it) } ?: return null
        return WallPhoto(image, corners, row.photoForeground?.let { photos.read(it) })
    }

    override suspend fun setPhoto(
        id: Long,
        photo: WallPhoto?,
    ) {
        val before = designs.byId(id) ?: return
        val file = photo?.let { "wall-$id-${now()}.jpg".also { file -> photos.write(file, it.image) } }
        val foreground = photo?.foreground?.let { writeForeground(id, it) }
        designs.setPhoto(id, file, photo?.corners?.toText(), foreground)
        (before.files - setOfNotNull(file, foreground)).forEach { photos.delete(it) }
    }

    override suspend fun setPhotoCorners(
        id: Long,
        corners: PhotoCorners,
    ) {
        designs.byId(id)?.takeIf { it.photoFile != null }?.let {
            designs.setPhoto(id, it.photoFile, corners.toText(), it.photoForeground)
        }
    }

    override suspend fun setPhotoForeground(
        id: Long,
        foreground: ByteArray,
    ) {
        val before = designs.byId(id)?.takeIf { it.photoFile != null } ?: return
        val file = writeForeground(id, foreground)
        designs.setPhoto(id, before.photoFile, before.photoCorners, file)
        before.photoForeground?.takeIf { it != file }?.let { photos.delete(it) }
    }

    override suspend fun create(
        name: String,
        design: WallDesign,
    ): SavedDesign {
        val row = DesignRow(name = name, document = design.toDocument(), updatedAt = now(), openedAt = now())
        return SavedDesign(designs.insert(row), name, design)
    }

    private suspend fun writeForeground(
        id: Long,
        foreground: ByteArray,
    ): String = "front-$id-${now()}.png".also { photos.write(it, foreground) }

    private val DesignRow.files: Set<String> get() = setOfNotNull(photoFile, photoForeground)

    private fun DesignRow.saved(): SavedDesign? = designFromDocument(document)?.let { SavedDesign(id, name, it) }
}
