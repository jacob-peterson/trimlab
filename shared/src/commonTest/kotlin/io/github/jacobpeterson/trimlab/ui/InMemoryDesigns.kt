package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.trimlab.data.DEFAULT_DESIGN_NAME
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.model.WallDesign

class InMemoryDesigns(
    vararg designs: SavedDesign,
) : DesignStore {
    var saved = designs.toList()
        private set
    val saves = mutableListOf<WallDesign>()

    override suspend fun openLast(orStartWith: WallDesign): SavedDesign =
        saved.lastOrNull() ?: SavedDesign(1, DEFAULT_DESIGN_NAME, orStartWith).also { saved += it }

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
}
