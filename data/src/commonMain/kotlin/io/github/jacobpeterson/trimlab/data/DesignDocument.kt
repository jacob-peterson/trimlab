@file:UseSerializers(
    UnitSystemNames::class,
    SheenNames::class,
    PhotoLightNames::class,
    WallFinishNames::class,
    WoodNames::class,
    OpeningKindNames::class,
    ProfileNames::class,
    RegionNames::class,
    BalanceNames::class,
    MantelStyleNames::class,
    BuiltInStyleNames::class,
    ShelfContentsNames::class,
    SpeakerStyleNames::class,
    HungLookNames::class,
    ArtArrangementNames::class,
    SconceStyleNames::class,
    VaseStyleNames::class,
    VaseStemsNames::class,
)

package io.github.jacobpeterson.trimlab.data

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DefaultTileWidth
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.FrameOffsets
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.Hanging
import io.github.jacobpeterson.trimlab.model.trim.HungLook
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.model.trim.WideColumn
import io.github.jacobpeterson.trimlab.model.trim.hung
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.UseSerializers
import kotlinx.serialization.json.Json

fun WallDesign.toDocument(): String = DocumentJson.encodeToString(DesignDocument.serializer(), document())

fun designFromDocument(text: String): WallDesign? =
    try {
        DocumentJson.decodeFromString(DesignDocument.serializer(), text).takeIf { it.version == VERSION }?.design()
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

private val DocumentJson =
    Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

private const val VERSION = 1

@Serializable
private data class DesignDocument(
    val version: Int,
    val width: Long,
    val height: Long,
    val units: UnitSystem,
    val wallColor: String,
    val lowerWallColor: String?,
    val wallSheen: Sheen,
    val layers: List<LayerDocument>,
    val openings: List<OpeningDocument>,
    val wallOverPhoto: Boolean = false,
    val photoLight: PhotoLight = PhotoLight.AUTO,
    val wallFinish: WallFinish = WallFinish.PAINT,
    val lowerWallFinish: WallFinish = WallFinish.PAINT,
)

@Serializable
private data class LayerDocument(
    val id: String,
    val color: String,
    val sheen: Sheen,
    val spec: SpecDocument,
    val overPhoto: Boolean = true,
    val wood: Wood? = null,
)

@Serializable
private data class OpeningDocument(
    val id: String,
    val kind: OpeningKind,
    val left: Long,
    val bottom: Long,
    val width: Long,
    val height: Long,
    val color: String,
    val sheen: Sheen,
    val overPhoto: Boolean = false,
    val tileWidth: Long = DefaultTileWidth.ticks,
    val borderFinish: WallFinish? = null,
)

@Serializable
private sealed interface SpecDocument {
    val profile: Profile

    @Serializable
    @SerialName("baseboard")
    data class BaseboardDocument(
        val height: Long,
        override val profile: Profile,
    ) : SpecDocument

    @Serializable
    @SerialName("chair-rail")
    data class ChairRailDocument(
        val centerHeight: Long,
        val railHeight: Long,
        override val profile: Profile,
    ) : SpecDocument

    @Serializable
    @SerialName("crown")
    data class CrownDocument(
        val drop: Long,
        override val profile: Profile,
    ) : SpecDocument

    @Serializable
    @SerialName("casing")
    data class CasingDocument(
        val width: Long,
        override val profile: Profile,
    ) : SpecDocument

    @Serializable
    @SerialName("mantel")
    data class MantelDocument(
        val style: MantelStyle,
        val legWidth: Long,
        val rise: Long,
        val shelfThickness: Long,
        val shelfOverhang: Long,
        val shelfDepth: Long,
        override val profile: Profile,
    ) : SpecDocument

    @Serializable
    @SerialName("shelves")
    data class ShelvesDocument(
        val count: Int,
        val left: Long,
        val bottom: Long,
        val width: Long,
        val gap: Long,
        val thickness: Long,
        val depth: Long,
        override val profile: Profile = Profile.FLAT,
    ) : SpecDocument

    @Serializable
    @SerialName("built-in")
    data class BuiltInDocument(
        val style: BuiltInStyle,
        val left: Long,
        val width: Long,
        val height: Long,
        val cabinetHeight: Long,
        val bays: Int,
        val shelves: Int,
        val cabinetDepth: Long,
        val shelfDepth: Long,
        val contents: ShelfContents = ShelfContents.EMPTY,
        override val profile: Profile = Profile.FLAT,
    ) : SpecDocument

    @Serializable
    @SerialName("television")
    data class TelevisionDocument(
        val screenSize: Long,
        val left: Long,
        val bottom: Long,
        override val profile: Profile = Profile.FLAT,
    ) : FurnishingDocument

    @Serializable
    @SerialName("speakers")
    data class SpeakersDocument(
        val style: SpeakerStyle,
        val left: Long,
        val bottom: Long,
        val speakerWidth: Long,
        val height: Long,
        val gap: Long,
        override val profile: Profile = Profile.FLAT,
    ) : FurnishingDocument

    @Serializable
    @SerialName("wall-art")
    data class WallArtDocument(
        val picture: HungLook,
        val arrangement: ArtArrangement,
        val left: Long,
        val bottom: Long,
        val frameWidth: Long,
        val frameHeight: Long,
        val gap: Long,
        override val profile: Profile = Profile.FLAT,
    ) : FurnishingDocument

    @Serializable
    @SerialName("sconces")
    data class SconcesDocument(
        val style: SconceStyle,
        val left: Long,
        val bottom: Long,
        val height: Long,
        val gap: Long,
        val isPair: Boolean,
        override val profile: Profile = Profile.FLAT,
    ) : FurnishingDocument

    @Serializable
    @SerialName("vase")
    data class VaseDocument(
        val style: VaseStyle,
        val stems: VaseStems,
        val left: Long,
        val bottom: Long,
        val vaseHeight: Long,
        override val profile: Profile = Profile.FLAT,
    ) : FurnishingDocument

    @Serializable
    sealed interface FurnishingDocument : SpecDocument

    @Serializable
    sealed interface PanelDocument : SpecDocument

    @Serializable
    @SerialName("picture-frame")
    data class PictureFrameDocument(
        val boxCount: Int,
        val sideMargin: Long,
        val gap: Long,
        val topMargin: Long,
        val bottomMargin: Long,
        val moldingWidth: Long,
        val region: Region,
        override val profile: Profile,
        val upperRowHeights: List<Long>,
        val shift: Long = 0,
        val wideColumn: WideColumnDocument? = null,
        val leftOffset: Long = 0,
        val rightOffset: Long = 0,
        val openingOffset: Long = 0,
        val innerBoxGap: Long? = null,
    ) : PanelDocument

    @Serializable
    data class WideColumnDocument(
        val index: Int,
        val width: Long,
    )

    @Serializable
    @SerialName("board-and-batten")
    data class BoardAndBattenDocument(
        val battenWidth: Long,
        val targetSpacing: Long,
        val topRailHeight: Long,
        val capHeight: Long,
        val region: Region,
        override val profile: Profile,
        val top: Long? = null,
    ) : PanelDocument

    @Serializable
    @SerialName("bead-board")
    data class BeadBoardDocument(
        val beadSpacing: Long,
        val boardWidth: Long,
        val capHeight: Long,
        val region: Region,
        override val profile: Profile,
        val top: Long? = null,
    ) : PanelDocument

    @Serializable
    @SerialName("slats")
    data class SlatsDocument(
        val slatWidth: Long,
        val targetGap: Long,
        val region: Region,
        override val profile: Profile,
        val top: Long? = null,
    ) : PanelDocument

    @Serializable
    @SerialName("grid-panel")
    data class GridPanelDocument(
        val battenWidth: Long,
        val targetSpacing: Long,
        val targetRowSpacing: Long,
        val region: Region,
        override val profile: Profile,
        val top: Long? = null,
    ) : PanelDocument

    @Serializable
    @SerialName("shiplap")
    data class ShiplapDocument(
        val boardFace: Long,
        val gap: Long,
        val balance: Balance,
        val region: Region,
        override val profile: Profile,
    ) : PanelDocument
}

private fun WallDesign.document() =
    DesignDocument(
        version = VERSION,
        width = wall.width.ticks,
        height = wall.height.ticks,
        units = units,
        wallColor = wallColor.text,
        lowerWallColor = lowerWallColor?.text,
        wallSheen = wallSheen,
        layers = layers.map { it.document() },
        openings =
            openings.map {
                OpeningDocument(
                    it.id.value,
                    it.kind,
                    it.left.ticks,
                    it.bottom.ticks,
                    it.width.ticks,
                    it.height.ticks,
                    it.color.text,
                    it.sheen,
                    it.overPhoto,
                    it.tileWidth.ticks,
                    it.borderFinish,
                )
            },
        wallOverPhoto = wallOverPhoto,
        photoLight = photoLight,
        wallFinish = wallFinish,
        lowerWallFinish = lowerWallFinish,
    )

private fun DesignDocument.design() =
    WallDesign(
        wall = Wall(Length(width), Length(height)),
        layers = layers.map { it.layer() },
        units = units,
        wallColor = rgb(wallColor),
        lowerWallColor = lowerWallColor?.let(::rgb),
        wallSheen = wallSheen,
        openings =
            openings.map {
                Opening(
                    OpeningId(it.id),
                    it.kind,
                    left = Length(it.left),
                    width = Length(it.width),
                    height = Length(it.height),
                    bottom = Length(it.bottom),
                    color = rgb(it.color),
                    sheen = it.sheen,
                    overPhoto = it.overPhoto,
                    tileWidth = Length(it.tileWidth),
                    borderFinish = it.borderFinish,
                )
            },
        wallOverPhoto = wallOverPhoto,
        photoLight = photoLight,
        wallFinish = wallFinish,
        lowerWallFinish = lowerWallFinish,
    )

private fun TrimLayer.document() =
    LayerDocument(id.value, color.text, sheen, spec.document(), overPhoto, finish as? Wood)

private fun LayerDocument.layer() =
    TrimLayer(LayerId(id), spec.spec(), wood ?: Finish.Painted(rgb(color), sheen), overPhoto)

private fun FurnishingSpec.furnishingDocument(): SpecDocument =
    when (this) {
        is Television -> {
            SpecDocument.TelevisionDocument(screenSize.ticks, left.ticks, bottom.ticks)
        }

        is Speakers -> {
            SpecDocument.SpeakersDocument(
                style,
                left.ticks,
                bottom.ticks,
                speakerWidth.ticks,
                height.ticks,
                gap.ticks,
            )
        }

        is HungSpec -> {
            SpecDocument.WallArtDocument(
                look,
                arrangement,
                left.ticks,
                bottom.ticks,
                frameWidth.ticks,
                frameHeight.ticks,
                gap.ticks,
            )
        }

        is Sconces -> {
            SpecDocument.SconcesDocument(style, left.ticks, bottom.ticks, height.ticks, gap.ticks, isPair)
        }

        is Vase -> {
            SpecDocument.VaseDocument(style, stems, left.ticks, bottom.ticks, vaseHeight.ticks)
        }
    }

private fun TrimSpec.document(): SpecDocument =
    when (this) {
        is Baseboard -> {
            SpecDocument.BaseboardDocument(height.ticks, profile)
        }

        is ChairRail -> {
            SpecDocument.ChairRailDocument(centerHeight.ticks, railHeight.ticks, profile)
        }

        is Crown -> {
            SpecDocument.CrownDocument(drop.ticks, profile)
        }

        is Casing -> {
            SpecDocument.CasingDocument(width.ticks, profile)
        }

        is Mantel -> {
            SpecDocument.MantelDocument(
                style,
                legWidth.ticks,
                rise.ticks,
                shelfThickness.ticks,
                shelfOverhang.ticks,
                shelfDepth.ticks,
                profile,
            )
        }

        is Shelves -> {
            SpecDocument.ShelvesDocument(
                count,
                left.ticks,
                bottom.ticks,
                width.ticks,
                gap.ticks,
                thickness.ticks,
                depth.ticks,
            )
        }

        is BuiltIn -> {
            SpecDocument.BuiltInDocument(
                style,
                left.ticks,
                width.ticks,
                height.ticks,
                cabinetHeight.ticks,
                bays,
                shelves,
                cabinetDepth.ticks,
                shelfDepth.ticks,
                contents,
            )
        }

        is FurnishingSpec -> {
            furnishingDocument()
        }

        is PanelSpec -> {
            panelDocument()
        }
    }

private fun PanelSpec.panelDocument(): SpecDocument.PanelDocument =
    when (this) {
        is PictureFrame -> {
            SpecDocument.PictureFrameDocument(
                boxCount,
                sideMargin.ticks,
                gap.ticks,
                topMargin.ticks,
                bottomMargin.ticks,
                moldingWidth.ticks,
                region,
                profile,
                upperRowHeights.map { it.ticks },
                offsets.shift.ticks,
                wideColumn?.let { SpecDocument.WideColumnDocument(it.index, it.width.ticks) },
                offsets.left.ticks,
                offsets.right.ticks,
                offsets.opening.ticks,
                innerBoxGap?.ticks,
            )
        }

        is BoardAndBatten -> {
            SpecDocument.BoardAndBattenDocument(
                battenWidth.ticks,
                targetSpacing.ticks,
                topRailHeight.ticks,
                capHeight.ticks,
                region,
                profile,
                top?.ticks,
            )
        }

        is BeadBoard -> {
            SpecDocument.BeadBoardDocument(
                beadSpacing.ticks,
                boardWidth.ticks,
                capHeight.ticks,
                region,
                profile,
                top?.ticks,
            )
        }

        is Slats -> {
            SpecDocument.SlatsDocument(slatWidth.ticks, targetGap.ticks, region, profile, top?.ticks)
        }

        is GridPanel -> {
            SpecDocument.GridPanelDocument(
                battenWidth.ticks,
                targetSpacing.ticks,
                targetRowSpacing.ticks,
                region,
                profile,
                top?.ticks,
            )
        }

        is Shiplap -> {
            SpecDocument.ShiplapDocument(boardFace.ticks, gap.ticks, balance, region, profile)
        }
    }

private fun SpecDocument.spec(): TrimSpec =
    when (this) {
        is SpecDocument.BaseboardDocument -> {
            Baseboard(Length(height), profile)
        }

        is SpecDocument.ChairRailDocument -> {
            ChairRail(Length(centerHeight), Length(railHeight), profile)
        }

        is SpecDocument.CrownDocument -> {
            Crown(Length(drop), profile)
        }

        is SpecDocument.CasingDocument -> {
            Casing(Length(width), profile)
        }

        is SpecDocument.MantelDocument -> {
            Mantel(
                style,
                Length(legWidth),
                Length(rise),
                Length(shelfThickness),
                Length(shelfOverhang),
                Length(shelfDepth),
                profile,
            )
        }

        is SpecDocument.ShelvesDocument -> {
            Shelves(
                count,
                Length(left),
                Length(bottom),
                Length(width),
                Length(gap),
                Length(thickness),
                Length(depth),
            )
        }

        is SpecDocument.BuiltInDocument -> {
            BuiltIn(
                style,
                Length(left),
                Length(width),
                Length(height),
                Length(cabinetHeight),
                bays,
                shelves,
                Length(cabinetDepth),
                Length(shelfDepth),
                contents,
            )
        }

        is SpecDocument.FurnishingDocument -> {
            furnishingSpec()
        }

        is SpecDocument.PanelDocument -> {
            panelSpec()
        }
    }

private fun SpecDocument.FurnishingDocument.furnishingSpec(): FurnishingSpec =
    when (this) {
        is SpecDocument.TelevisionDocument -> {
            Television(Length(screenSize), Length(left), Length(bottom))
        }

        is SpecDocument.SpeakersDocument -> {
            Speakers(style, Length(left), Length(bottom), Length(speakerWidth), Length(height), Length(gap))
        }

        is SpecDocument.WallArtDocument -> {
            picture.hung(
                Hanging(
                    arrangement,
                    Length(left),
                    Length(bottom),
                    Length(frameWidth),
                    Length(frameHeight),
                    Length(gap),
                ),
            )
        }

        is SpecDocument.SconcesDocument -> {
            Sconces(style, Length(left), Length(bottom), Length(height), Length(gap), isPair)
        }

        is SpecDocument.VaseDocument -> {
            Vase(style, stems, Length(left), Length(bottom), Length(vaseHeight))
        }
    }

private fun SpecDocument.PanelDocument.panelSpec(): PanelSpec =
    when (this) {
        is SpecDocument.PictureFrameDocument -> {
            PictureFrame(
                boxCount,
                Length(sideMargin),
                Length(gap),
                Length(topMargin),
                Length(bottomMargin),
                Length(moldingWidth),
                region,
                profile,
                upperRowHeights.map(::Length),
                FrameOffsets(Length(shift), Length(leftOffset), Length(rightOffset), Length(openingOffset)),
                wideColumn?.let { WideColumn(it.index, Length(it.width)) },
                innerBoxGap?.let(::Length),
            )
        }

        is SpecDocument.BoardAndBattenDocument -> {
            BoardAndBatten(
                Length(battenWidth),
                Length(targetSpacing),
                Length(topRailHeight),
                Length(capHeight),
                region,
                profile,
                top?.let(::Length),
            )
        }

        is SpecDocument.BeadBoardDocument -> {
            BeadBoard(
                Length(beadSpacing),
                Length(boardWidth),
                Length(capHeight),
                region,
                profile,
                top?.let(::Length),
            )
        }

        is SpecDocument.SlatsDocument -> {
            Slats(Length(slatWidth), Length(targetGap), region, profile, top?.let(::Length))
        }

        is SpecDocument.GridPanelDocument -> {
            GridPanel(
                Length(battenWidth),
                Length(targetSpacing),
                Length(targetRowSpacing),
                region,
                profile,
                top?.let(::Length),
            )
        }

        is SpecDocument.ShiplapDocument -> {
            Shiplap(Length(boardFace), Length(gap), balance, region, profile)
        }
    }

private val Rgb.text: String get() = (hex and RGB_MASK).toString(HEX_RADIX).padStart(HEX_DIGITS, '0')

private fun rgb(text: String): Rgb =
    Rgb(text.takeIf { it.length == HEX_DIGITS }?.toIntOrNull(HEX_RADIX) ?: throw IllegalArgumentException(text))

private const val RGB_MASK = 0xFFFFFF
private const val HEX_RADIX = 16
private const val HEX_DIGITS = 6
