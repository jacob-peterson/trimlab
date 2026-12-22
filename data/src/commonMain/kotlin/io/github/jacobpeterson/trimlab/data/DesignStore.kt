package io.github.jacobpeterson.trimlab.data

import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlin.time.Clock

const val DEFAULT_DESIGN_NAME = "My wall"

data class SavedDesign(
    val id: Long,
    val name: String,
    val design: WallDesign,
)

interface DesignStore {
    suspend fun openLast(orStartWith: WallDesign): SavedDesign

    suspend fun save(
        id: Long,
        design: WallDesign,
    )

    suspend fun rename(
        id: Long,
        name: String,
    )
}

class RoomDesignStore(
    private val designs: DesignDao,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : DesignStore {
    override suspend fun openLast(orStartWith: WallDesign): SavedDesign =
        designs.latest()?.saved() ?: create(DEFAULT_DESIGN_NAME, orStartWith)

    override suspend fun save(
        id: Long,
        design: WallDesign,
    ) = designs.setDocument(id, design.toDocument(), now())

    override suspend fun rename(
        id: Long,
        name: String,
    ) = designs.setName(id, name)

    private suspend fun create(
        name: String,
        design: WallDesign,
    ): SavedDesign {
        val row = DesignRow(name = name, document = design.toDocument(), updatedAt = now())
        return SavedDesign(designs.insert(row), name, design)
    }

    private fun DesignRow.saved(): SavedDesign? = designFromDocument(document)?.let { SavedDesign(id, name, it) }
}
