package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Shiplap

internal object SampleDesigns {
    val baseboard = LayerId("baseboard")

    val chairRail = LayerId("chair-rail")

    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    val emptyWall = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)

    val chairRailWall = emptyWall.copy(
        layers = listOf(
            TrimLayer(baseboard, Baseboard.forWall(wall, Profile.BEVELED), TrimLayer.DefaultColor),
            TrimLayer(chairRail, ChairRail.forWall(wall, Length.inches(3), Profile.ROUNDED), TrimLayer.DefaultColor),
        ),
    )

    val pictureFrames = LayerId("picture-frame")

    val pictureFrameWall = chairRailWall.copy(
        layers = chairRailWall.layers + TrimLayer(pictureFrames, PictureFrame.forWall(wall), TrimLayer.DefaultColor),
    )

    val boardAndBattenWall = chairRailWall.copy(
        layers = chairRailWall.layers + TrimLayer(LayerId("board-and-batten"), BoardAndBatten.forWall(wall), TrimLayer.DefaultColor),
    )

    val shiplapWall = emptyWall.copy(
        layers = listOf(
            TrimLayer(LayerId("shiplap"), Shiplap.forWall(wall), TrimLayer.DefaultColor),
            TrimLayer(baseboard, Baseboard.forWall(wall, Profile.BEVELED), TrimLayer.DefaultColor),
        ),
    )

    fun state(design: WallDesign = chairRailWall, selection: LayerId? = null): EditorState =
        WallEditor(design).apply { select(selection) }.state.value
}
