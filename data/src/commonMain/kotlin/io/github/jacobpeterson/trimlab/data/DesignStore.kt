package io.github.jacobpeterson.trimlab.data

import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

const val DEFAULT_DESIGN_NAME = "My wall"

data class SavedDesign(
    val id: Long,
    val name: String,
    val design: WallDesign,
)

interface DesignStore {
    fun all(): Flow<List<SavedDesign>>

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
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : DesignStore {
    override fun all(): Flow<List<SavedDesign>> =
        designs.all().map { rows -> rows.mapNotNull { it.saved() } }.flowOn(Dispatchers.Default)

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

    override suspend fun delete(id: Long) = designs.delete(id)

    override suspend fun create(
        name: String,
        design: WallDesign,
    ): SavedDesign {
        val row = DesignRow(name = name, document = design.toDocument(), updatedAt = now(), openedAt = now())
        return SavedDesign(designs.insert(row), name, design)
    }

    private fun DesignRow.saved(): SavedDesign? = designFromDocument(document)?.let { SavedDesign(id, name, it) }
}
