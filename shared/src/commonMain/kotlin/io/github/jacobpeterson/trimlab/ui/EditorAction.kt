package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.model.style.WallStyle
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.view.WallHole

sealed interface EditorAction {
    data class OpenDesign(
        val id: Long,
    ) : EditorAction

    data class NewDesign(
        val name: String,
    ) : EditorAction

    data class DeleteDesign(
        val id: Long,
    ) : EditorAction

    data class RenameDesign(
        val name: String,
    ) : EditorAction

    data class Select(
        val layer: LayerId?,
    ) : EditorAction

    data class AddLayer(
        val spec: TrimSpec,
        val finish: Finish,
    ) : EditorAction

    data class ApplyStyle(
        val style: WallStyle,
    ) : EditorAction

    data class AddOpening(
        val kind: OpeningKind,
        val color: Rgb = kind.defaultColor,
    ) : EditorAction

    data class AddOpeningsAt(
        val holes: List<WallHole>,
    ) : EditorAction

    data class DeleteOpening(
        val opening: OpeningId,
    ) : EditorAction

    data class DeleteLayer(
        val layer: LayerId,
    ) : EditorAction

    data object ClearDesign : EditorAction

    data class SetWall(
        val width: Length,
        val height: Length,
    ) : EditorAction

    class SetPhoto(
        val photo: WallPhoto,
        val wall: Wall? = null,
    ) : EditorAction

    data class SetPhotoCorners(
        val corners: PhotoCorners,
    ) : EditorAction

    class SetPhotoForeground(
        val foreground: ByteArray,
    ) : EditorAction

    data class SetPhotoLight(
        val light: PhotoLight,
    ) : EditorAction

    data class SetOverPhoto(
        val surface: Surface,
        val shown: Boolean,
    ) : EditorAction

    data class SetUnits(
        val units: UnitSystem,
    ) : EditorAction

    data class SetWallColor(
        val color: Rgb,
    ) : EditorAction

    data class SetLowerWallColor(
        val color: Rgb,
    ) : EditorAction

    data class SetShelfCount(
        val layer: LayerId,
        val count: Int,
    ) : EditorAction

    data class SetBuiltInStyle(
        val layer: LayerId,
        val style: BuiltInStyle,
    ) : EditorAction

    data class SetShelfContents(
        val layer: LayerId,
        val contents: ShelfContents,
    ) : EditorAction

    data class SetBayCount(
        val layer: LayerId,
        val count: Int,
    ) : EditorAction

    data class SetSpeakerStyle(
        val layer: LayerId,
        val style: SpeakerStyle,
    ) : EditorAction

    data class SetFurnishing(
        val layer: LayerId,
        val furnishing: FurnishingSpec,
    ) : EditorAction

    data class SetMantelStyle(
        val layer: LayerId,
        val style: MantelStyle,
    ) : EditorAction

    data class SetWallFinish(
        val finish: WallFinish,
    ) : EditorAction

    data class SetLowerWallFinish(
        val finish: WallFinish,
    ) : EditorAction

    data class SelectOpening(
        val opening: OpeningId?,
    ) : EditorAction

    data class SetBorderFinish(
        val opening: OpeningId,
        val finish: WallFinish?,
    ) : EditorAction

    data class SetOpeningColor(
        val opening: OpeningId,
        val color: Rgb,
    ) : EditorAction

    data class SetHandle(
        val handle: HandleId,
        val to: Length,
    ) : EditorAction

    data class SetLayerColor(
        val layer: LayerId,
        val color: Rgb,
    ) : EditorAction

    data class SetLayerFinish(
        val layer: LayerId,
        val finish: Finish,
    ) : EditorAction

    data class SetMeasurement(
        val layer: LayerId,
        val measurement: Measurement,
        val value: Length,
    ) : EditorAction

    data class SetRegion(
        val layer: LayerId,
        val region: Region,
    ) : EditorAction

    data class SetBalance(
        val layer: LayerId,
        val balance: Balance,
    ) : EditorAction

    data class SetProfile(
        val layer: LayerId,
        val profile: Profile,
    ) : EditorAction

    data class SetBoxRows(
        val layer: LayerId,
        val rows: Int,
    ) : EditorAction

    data class BeginDrag(
        val handle: HandleId,
    ) : EditorAction

    data class DragTo(
        val handle: HandleId,
        val value: Length,
        val pull: Length,
        val across: Length? = null,
    ) : EditorAction

    data object EndDrag : EditorAction

    data class StepHandle(
        val handle: HandleId,
        val steps: Int,
    ) : EditorAction

    data object CancelDrag : EditorAction

    data class BeginScrub(
        val layer: LayerId,
        val measurement: Measurement,
    ) : EditorAction

    data class ScrubTo(
        val value: Length,
    ) : EditorAction

    data object EndScrub : EditorAction

    data object CancelScrub : EditorAction

    data object Undo : EditorAction

    data object Redo : EditorAction
}
