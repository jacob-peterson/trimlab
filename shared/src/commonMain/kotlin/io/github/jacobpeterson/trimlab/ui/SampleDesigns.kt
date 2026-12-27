package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.editor.WallEditor
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.model.trim.WideColumn
import io.github.jacobpeterson.trimlab.model.withTrim
import io.github.jacobpeterson.trimlab.scene.handles.HandleId

internal object SampleDesigns {
    val baseboard = LayerId("baseboard")

    val chairRail = LayerId("chair-rail")

    val emptyWall = WallDesign.blank()

    private val wall = emptyWall.wall

    val chairRailWall =
        emptyWall.copy(
            layers =
                listOf(
                    TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor),
                    TrimLayer(
                        chairRail,
                        ChairRail.forWall(wall, Length.inches(3)),
                        TrimLayer.DefaultColor,
                    ),
                ),
        )

    val pictureFrames = LayerId("picture-frame")

    val pictureFrameWall =
        chairRailWall.copy(
            layers =
                chairRailWall.layers +
                    TrimLayer(
                        pictureFrames,
                        PictureFrame.forWall(wall),
                        TrimLayer.DefaultColor,
                    ),
        )

    val doubleFrameWall =
        chairRailWall.copy(
            layers =
                chairRailWall.layers +
                    TrimLayer(
                        pictureFrames,
                        PictureFrame.forWall(wall).copy(innerBoxGap = PictureFrame.DefaultInnerBoxGap),
                        TrimLayer.DefaultColor,
                    ),
        )

    val stackedFrameWall =
        chairRailWall.copy(
            layers =
                chairRailWall.layers +
                    TrimLayer(
                        pictureFrames,
                        PictureFrame.forWall(wall).copy(upperRowHeights = listOf(Length.inches(4, 3, 4))),
                        TrimLayer.DefaultColor,
                    ),
        )

    val wideColumnWall =
        chairRailWall.copy(
            layers =
                chairRailWall.layers +
                    TrimLayer(
                        pictureFrames,
                        PictureFrame.forWall(wall).copy(
                            boxCount = 3,
                            wideColumn = WideColumn(1, Length.inches(64)),
                        ),
                        TrimLayer.DefaultColor,
                    ),
        )

    val fullHeightFrameWall =
        emptyWall.copy(
            layers =
                listOf(
                    TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor),
                    TrimLayer(
                        pictureFrames,
                        PictureFrame.forWall(wall, Region.FULL_HEIGHT).withRows(3, Length.inches(91, 3, 4)),
                        TrimLayer.DefaultColor,
                    ),
                ),
        )

    val boardAndBatten = LayerId("board-and-batten")

    val boardAndBattenWall =
        chairRailWall.copy(
            layers =
                chairRailWall.layers + TrimLayer(boardAndBatten, BoardAndBatten.forWall(wall), TrimLayer.DefaultColor),
        )

    val boardAndBattenAloneWall =
        emptyWall.copy(
            layers =
                listOf(
                    TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor),
                    TrimLayer(
                        boardAndBatten,
                        BoardAndBatten.forWall(wall).copy(top = Length.inches(60)),
                        TrimLayer.DefaultColor,
                    ),
                ),
        )

    val shiplap = LayerId("shiplap")

    val shiplapWall =
        emptyWall.copy(
            layers =
                listOf(
                    TrimLayer(shiplap, Shiplap.forWall(wall), TrimLayer.DefaultColor),
                    TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor),
                ),
        )

    val beadBoard = LayerId("bead-board")

    val beadBoardWall =
        chairRailWall.copy(
            layers = chairRailWall.layers + TrimLayer(beadBoard, BeadBoard.forWall(wall), TrimLayer.DefaultColor),
        )

    val slats = LayerId("slats")

    val slatsWall =
        emptyWall.copy(
            layers =
                listOf(
                    TrimLayer(slats, Slats.forWall(wall), Wood.NATURAL_OAK),
                    TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor),
                ),
        )

    val gridPanel = LayerId("grid-panel")

    val gridPanelWall =
        emptyWall.copy(
            layers =
                listOf(
                    TrimLayer(gridPanel, GridPanel.forWall(wall), TrimLayer.DefaultColor),
                    TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor),
                ),
        )

    val casing = LayerId("casing")

    val casingWall =
        chairRailWall.copy(
            layers = chairRailWall.layers + TrimLayer(casing, Casing.forWall(wall), TrimLayer.DefaultColor),
            openings =
                listOf(
                    Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12)),
                    Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(84)),
                ),
        )

    val cutOffWall =
        casingWall.copy(
            openings =
                listOf(
                    Opening(OpeningId("door"), OpeningKind.DOOR, -Length.inches(14)),
                    Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(126)),
                ),
        )

    val mantel = LayerId("mantel")

    val fireplaceWall =
        emptyWall.copy(
            layers =
                listOf(
                    TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor),
                    TrimLayer(mantel, Mantel.of(MantelStyle.SURROUND), TrimLayer.DefaultColor),
                ),
            openings = listOf(Opening(OpeningId("fireplace"), OpeningKind.FIREPLACE, Length.inches(48))),
        )

    val shelves = LayerId("shelves")

    val shelvesWall =
        emptyWall.copy(
            layers =
                listOf(
                    TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor),
                    TrimLayer(shelves, Shelves.forWall(wall), Wood.NATURAL_OAK),
                ),
        )

    val builtIn = LayerId("built-in")

    val builtInWall =
        emptyWall
            .copy(layers = listOf(TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor)))
            .withTrim(TrimLayer(builtIn, BuiltIn.forWall(wall), TrimLayer.DefaultColor))

    val television = LayerId("television")

    val speakers = LayerId("speakers")

    val televisionWall =
        emptyWall
            .copy(layers = listOf(TrimLayer(baseboard, Baseboard.forWall(wall), TrimLayer.DefaultColor)))
            .withFurnishing(television, TrimKind.TELEVISION)
            .withFurnishing(speakers, TrimKind.SPEAKERS)

    val art = LayerId("art")

    val sconces = LayerId("sconces")

    val vase = LayerId("vase")

    val decoratedWall =
        fireplaceWall
            .withFurnishing(art, TrimKind.WALL_ART)
            .withFurnishing(sconces, TrimKind.SCONCES)
            .withFurnishing(vase, TrimKind.VASE)

    val mirror = LayerId("mirror")

    val mirrorWall = fireplaceWall.withFurnishing(mirror, TrimKind.MIRROR)

    private fun WallDesign.withFurnishing(
        id: LayerId,
        kind: TrimKind,
    ) = withTrim(TrimLayer(id, kind.forWall(wall), kind.usualFinish!!))

    val outletWall =
        chairRailWall.copy(openings = listOf(Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(60))))

    fun state(
        design: WallDesign = chairRailWall,
        selection: LayerId? = null,
        opening: OpeningId? = null,
    ): EditorState =
        WallEditor(design)
            .apply {
                select(selection)
                opening?.let(::selectOpening)
            }.state.value

    fun dragging(
        design: WallDesign,
        handle: HandleId,
        to: Length,
    ): EditorState =
        WallEditor(design)
            .apply {
                select(handle.layer)
                beginDrag(handle)
                dragTo(handle, to, Length.Zero)
            }.state.value
}
