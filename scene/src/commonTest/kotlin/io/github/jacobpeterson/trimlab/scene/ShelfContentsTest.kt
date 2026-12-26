package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.layout.Piece
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.CastShadow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShelfContentsTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val bookcase = BuiltIn.forWall(wall)

    private fun shelves(builtIn: BuiltIn) =
        WallDesign(
            wall,
            listOf(
                TrimLayer(LayerId("crown"), Crown.forWall(wall), TrimLayer.DefaultColor),
                TrimLayer(LayerId("bookcase"), builtIn, TrimLayer.DefaultColor),
            ),
            UnitSystem.IMPERIAL,
        ).layout()
            .pieces
            .filter { it.part == Part.SHELF_CONTENTS }
            .map { it.uncut to it.standing() }

    private fun Piece.standing() =
        (shelved().single() as Around)
            .paint
            .filterIsInstance<CastShadow>()
            .first()
            .casters
            .map { it.outline }

    @Test
    fun noTwoShelvesHoldTheSame() {
        for (contents in listOf(ShelfContents.BOOKS, ShelfContents.STYLED)) {
            val filled = shelves(bookcase.copy(contents = contents))
            val fromTheCorner =
                filled.map { (shelf, things) ->
                    things.map { it.left - shelf.left to it.top - shelf.bottom }
                }

            assertTrue(filled.size > 2)
            assertEquals(filled.size, fromTheCorner.toSet().size, "$contents")
        }
    }

    @Test
    fun everythingFitsOnItsShelf() {
        val hair = Length.inches(0, 1, 8)
        for (width in listOf(14L, 24L, 40L, 72L, 140L)) {
            for (contents in listOf(ShelfContents.BOOKS, ShelfContents.STYLED)) {
                val builtIn = bookcase.withWidth(Length.inches(width)).copy(left = Length.Zero, contents = contents)
                for ((shelf, things) in shelves(builtIn)) {
                    assertTrue(
                        things.all {
                            it.left >= shelf.left - hair && it.right <= shelf.right + hair && it.top <= shelf.top
                        },
                        "$contents on $width inches",
                    )
                }
            }
        }
    }

    @Test
    fun slidingTheBookcaseKeepsItsContents() {
        val filled = bookcase.copy(contents = ShelfContents.STYLED)
        val moved = shelves(filled.copy(left = filled.left + Length.inches(9)))

        assertEquals(
            shelves(filled).map { (_, things) -> things.map { it.left + Length.inches(9) } },
            moved.map { (_, things) -> things.map { it.left } },
        )
    }
}
