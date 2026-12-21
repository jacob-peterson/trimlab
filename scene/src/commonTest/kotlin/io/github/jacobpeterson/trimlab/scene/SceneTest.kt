package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.view.between
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SceneTest {
    private val rect = Rect(Length.Zero, Length.inches(30), Length.inches(100), Length.inches(34))

    @Test
    fun aPointOnAPieceFindsItsLayer() {
        assertEquals(LayerId("rail"), pieces.layerAt(Point(Length.inches(50), Length.inches(32))))
        assertEquals(LayerId("rail"), pieces.layerAt(Point(Length.inches(100), Length.inches(34))))
    }

    @Test
    fun theTopmostOfOverlappingPiecesWins() {
        val covered = pieces.copy(pieces = pieces.pieces + ScenePiece(LayerId("cover"), rect))

        assertEquals(LayerId("cover"), covered.layerAt(Point(Length.inches(50), Length.inches(32))))
    }

    @Test
    fun aPointOffEveryPieceFindsTheNearestWithinReach() {
        val between = Point(Length.inches(50), Length.inches(36))

        assertNull(pieces.layerAt(between))
        assertNull(pieces.layerAt(between, reach = Length.inches(1)))
        assertEquals(LayerId("rail"), pieces.layerAt(between, reach = Length.inches(2)))
        assertEquals(LayerId("rail"), pieces.layerAt(between, reach = Length.inches(10)))
        assertEquals(
            LayerId("cap"),
            pieces.layerAt(Point(Length.inches(50), Length.inches(38)), reach = Length.inches(10)),
        )
    }

    @Test
    fun aSceneWithNoPiecesFindsNoLayer() {
        assertNull(Scene(rect, emptyList()).layerAt(Point(Length.inches(50), Length.inches(32)), Length.inches(100)))
    }

    private val pieces =
        Scene(
            bounds = Rect(Length.Zero, Length.Zero, Length.inches(100), Length.inches(96)),
            elements = emptyList(),
            pieces =
                listOf(
                    ScenePiece(LayerId("rail"), rect),
                    ScenePiece(LayerId("cap"), rect.copy(bottom = Length.inches(39), top = Length.inches(42))),
                ),
        )
}
