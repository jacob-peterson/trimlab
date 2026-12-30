package io.github.jacobpeterson.trimlab.data

import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.HungLook
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.MirrorShape
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

internal abstract class StoredNames<T>(
    private val type: String,
    private val entries: List<T>,
    private val nameOf: (T) -> String,
) : KSerializer<T> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("io.github.jacobpeterson.trimlab.data.$type", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: T,
    ) = encoder.encodeString(nameOf(value))

    override fun deserialize(decoder: Decoder): T {
        val name = decoder.decodeString()
        return entries.firstOrNull { nameOf(it) == name } ?: throw SerializationException("No $type is called $name")
    }
}

internal object UnitSystemNames : StoredNames<UnitSystem>("UnitSystem", UnitSystem.entries, {
    when (it) {
        UnitSystem.IMPERIAL -> "IMPERIAL"
        UnitSystem.METRIC -> "METRIC"
    }
})

internal object SheenNames : StoredNames<Sheen>("Sheen", Sheen.entries, {
    when (it) {
        Sheen.FLAT -> "FLAT"
        Sheen.EGGSHELL -> "EGGSHELL"
        Sheen.SATIN -> "SATIN"
        Sheen.SEMI_GLOSS -> "SEMI_GLOSS"
    }
})

internal object PhotoLightNames : StoredNames<PhotoLight>("PhotoLight", PhotoLight.entries, {
    when (it) {
        PhotoLight.AUTO -> "AUTO"
        PhotoLight.LEFT -> "LEFT"
        PhotoLight.ABOVE -> "ABOVE"
        PhotoLight.RIGHT -> "RIGHT"
    }
})

internal object WallFinishNames : StoredNames<WallFinish>("WallFinish", WallFinish.entries, {
    when (it) {
        WallFinish.PAINT -> "PAINT"
        WallFinish.LIMEWASH -> "LIMEWASH"
        WallFinish.STRIPES -> "STRIPES"
        WallFinish.TRELLIS -> "TRELLIS"
        WallFinish.LEAVES -> "LEAVES"
        WallFinish.GRASSCLOTH -> "GRASSCLOTH"
        WallFinish.HERRINGBONE -> "HERRINGBONE"
        WallFinish.SCALLOPS -> "SCALLOPS"
        WallFinish.POLKA_DOTS -> "POLKA_DOTS"
        WallFinish.FLORAL -> "FLORAL"
        WallFinish.DAMASK -> "DAMASK"
        WallFinish.PALM -> "PALM"
        WallFinish.PAINTED_BRICK -> "PAINTED_BRICK"
        WallFinish.WHITEWASHED_BRICK -> "WHITEWASHED_BRICK"
        WallFinish.RED_BRICK -> "RED_BRICK"
        WallFinish.STACKED_STONE -> "STACKED_STONE"
        WallFinish.FIELDSTONE -> "FIELDSTONE"
        WallFinish.LIMESTONE -> "LIMESTONE"
    }
})

internal object WoodNames : StoredNames<Wood>("Wood", Wood.entries, {
    when (it) {
        Wood.NATURAL_OAK -> "NATURAL_OAK"
        Wood.WALNUT -> "WALNUT"
        Wood.BLACK_STAINED -> "BLACK_STAINED"
    }
})

internal object OpeningKindNames : StoredNames<OpeningKind>("OpeningKind", OpeningKind.entries, {
    when (it) {
        OpeningKind.DOOR -> "DOOR"
        OpeningKind.DOORWAY -> "DOORWAY"
        OpeningKind.WINDOW -> "WINDOW"
        OpeningKind.FIREPLACE -> "FIREPLACE"
        OpeningKind.OUTLET -> "OUTLET"
    }
})

internal object ProfileNames : StoredNames<Profile>("Profile", Profile.entries, {
    when (it) {
        Profile.COLONIAL -> "COLONIAL"
        Profile.CRAFTSMAN -> "CRAFTSMAN"
        Profile.FLAT -> "FLAT"
        Profile.ROUNDED -> "ROUNDED"
        Profile.BEVELED -> "BEVELED"
        Profile.COVE -> "COVE"
    }
})

internal object RegionNames : StoredNames<Region>("Region", Region.entries, {
    when (it) {
        Region.BELOW_RAIL -> "BELOW_RAIL"
        Region.ABOVE_RAIL -> "ABOVE_RAIL"
        Region.FULL_HEIGHT -> "FULL_HEIGHT"
    }
})

internal object BalanceNames : StoredNames<Balance>("Balance", Balance.entries, {
    when (it) {
        Balance.TOP -> "TOP"
        Balance.BOTTOM -> "BOTTOM"
        Balance.SPLIT -> "SPLIT"
    }
})

internal object MantelStyleNames : StoredNames<MantelStyle>("MantelStyle", MantelStyle.entries, {
    when (it) {
        MantelStyle.SURROUND -> "SURROUND"
        MantelStyle.BEAM -> "BEAM"
    }
})

internal object BuiltInStyleNames : StoredNames<BuiltInStyle>("BuiltInStyle", BuiltInStyle.entries, {
    when (it) {
        BuiltInStyle.SHELVES_OVER_CABINETS -> "SHELVES_OVER_CABINETS"
        BuiltInStyle.CABINETS -> "CABINETS"
        BuiltInStyle.BOOKCASE -> "BOOKCASE"
    }
})

internal object ShelfContentsNames : StoredNames<ShelfContents>("ShelfContents", ShelfContents.entries, {
    when (it) {
        ShelfContents.EMPTY -> "EMPTY"
        ShelfContents.BOOKS -> "BOOKS"
        ShelfContents.STYLED -> "STYLED"
    }
})

internal object SpeakerStyleNames : StoredNames<SpeakerStyle>("SpeakerStyle", SpeakerStyle.entries, {
    when (it) {
        SpeakerStyle.SOUNDBAR -> "SOUNDBAR"
        SpeakerStyle.BOOKSHELF -> "BOOKSHELF"
        SpeakerStyle.TOWERS -> "TOWERS"
    }
})

internal object HungLookNames : StoredNames<HungLook>("HungLook", ArtPicture.entries + MirrorShape.entries, {
    when (it) {
        ArtPicture.ABSTRACT -> "ABSTRACT"
        ArtPicture.LANDSCAPE -> "LANDSCAPE"
        ArtPicture.BOTANICAL -> "BOTANICAL"
        ArtPicture.LINES -> "LINES"
        MirrorShape.ARCHED -> "ARCHED_MIRROR"
        MirrorShape.ROUND -> "ROUND_MIRROR"
        MirrorShape.RECTANGLE -> "RECTANGLE_MIRROR"
    }
})

internal object ArtArrangementNames : StoredNames<ArtArrangement>("ArtArrangement", ArtArrangement.entries, {
    when (it) {
        ArtArrangement.SINGLE -> "SINGLE"
        ArtArrangement.PAIR -> "PAIR"
        ArtArrangement.TRIO -> "TRIO"
        ArtArrangement.GRID -> "GRID"
    }
})

internal object SconceStyleNames : StoredNames<SconceStyle>("SconceStyle", SconceStyle.entries, {
    when (it) {
        SconceStyle.SHADED -> "SHADED"
        SconceStyle.GLOBE -> "GLOBE"
        SconceStyle.LINEAR -> "LINEAR"
        SconceStyle.DOME -> "DOME"
    }
})

internal object VaseStyleNames : StoredNames<VaseStyle>("VaseStyle", VaseStyle.entries, {
    when (it) {
        VaseStyle.ROUND -> "ROUND"
        VaseStyle.URN -> "URN"
        VaseStyle.BOTTLE -> "BOTTLE"
        VaseStyle.CYLINDER -> "CYLINDER"
    }
})

internal object VaseStemsNames : StoredNames<VaseStems>("VaseStems", VaseStems.entries, {
    when (it) {
        VaseStems.NONE -> "NONE"
        VaseStems.BRANCHES -> "BRANCHES"
        VaseStems.OLIVE -> "OLIVE"
        VaseStems.PAMPAS -> "PAMPAS"
    }
})
