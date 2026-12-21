package io.github.jacobpeterson.trimlab.data

import io.github.jacobpeterson.trimlab.model.WallDesign
import kotlin.time.Clock

interface DesignStore {
    suspend fun latest(): WallDesign?

    suspend fun save(design: WallDesign)
}

class RoomDesignStore(
    private val designs: DesignDao,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : DesignStore {
    private var open: Long? = null

    override suspend fun latest(): WallDesign? {
        val row = designs.latest() ?: return null
        return designFromDocument(row.document)?.also { open = row.id }
    }

    override suspend fun save(design: WallDesign) {
        val row = DesignRow(id = open ?: 0, name = DEFAULT_NAME, document = design.toDocument(), updatedAt = now())
        if (open == null) open = designs.insert(row) else designs.update(row)
    }

    private companion object {
        const val DEFAULT_NAME = "My wall"
    }
}
