package io.github.jacobpeterson.trimlab.ui

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.PhotoPoint
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.style.WallStyle
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Hanging
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.MirrorShape
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import io.github.jacobpeterson.trimlab.model.withTrim
import io.github.jacobpeterson.trimlab.ui.canvas.LocalPictureDispatcher
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.color.ColorPicker
import io.github.jacobpeterson.trimlab.ui.color.ColorPickerDialog
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.color.PaintColor
import io.github.jacobpeterson.trimlab.ui.color.SavedColors
import io.github.jacobpeterson.trimlab.ui.components.ModalScreen
import io.github.jacobpeterson.trimlab.ui.components.ModalStyle
import io.github.jacobpeterson.trimlab.ui.components.ScreenHeader
import io.github.jacobpeterson.trimlab.ui.design.DesignScreen
import io.github.jacobpeterson.trimlab.ui.design.EditablePhoto
import io.github.jacobpeterson.trimlab.ui.design.Hint
import io.github.jacobpeterson.trimlab.ui.design.InMemoryHints
import io.github.jacobpeterson.trimlab.ui.design.StartScreen
import io.github.jacobpeterson.trimlab.ui.designs.DesignsScreen
import io.github.jacobpeterson.trimlab.ui.layers.AddTrimSheet
import io.github.jacobpeterson.trimlab.ui.layers.LayerSettings
import io.github.jacobpeterson.trimlab.ui.layers.ProfilePicker
import io.github.jacobpeterson.trimlab.ui.layers.WallSection
import io.github.jacobpeterson.trimlab.ui.licences.LicencesScreen
import io.github.jacobpeterson.trimlab.ui.licences.licences
import io.github.jacobpeterson.trimlab.ui.licences.readLicences
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.PhotoWall
import io.github.jacobpeterson.trimlab.ui.photo.Room
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.grayPhoto
import io.github.jacobpeterson.trimlab.ui.photo.rememberGrayRoom
import io.github.jacobpeterson.trimlab.ui.photo.rememberPreviewPhoto
import io.github.jacobpeterson.trimlab.ui.photo.toPng
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme
import io.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ScreenshotTest {
    @Test
    fun everyTrimTypeInLightAndDark() {
        for (kind in TrimKind.entries) {
            for (dark in listOf(false, true)) {
                capture("${kind.slug}-${if (dark) "dark" else "light"}", Phone, dark) { Design(selecting(kind), it) }
            }
        }
    }

    @Test
    fun boardAndBattenWithoutARail() =
        capture("board-and-batten-alone", Phone, dark = false) {
            Design(SampleDesigns.state(SampleDesigns.boardAndBattenAloneWall, SampleDesigns.boardAndBatten), it)
        }

    @Test
    fun aTallWall() {
        val tall =
            SampleDesigns.boardAndBattenAloneWall.copy(
                wall = Wall(Length.feetAndInches(8), Length.feetAndInches(16)),
            )
        capture("tall-wall", Phone, dark = false) {
            Design(SampleDesigns.state(tall, SampleDesigns.boardAndBatten), it)
        }
    }

    @Test
    fun addSheetInLightAndDark() {
        for (dark in listOf(false, true)) {
            capture("add-sheet-${if (dark) "dark" else "light"}", AddSheet, dark) {
                Surface(it) {
                    AddTrimSheet(
                        SampleDesigns.state(SampleDesigns.emptyWall),
                        onAction = {},
                        onClose = {},
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    )
                }
            }
        }
    }

    @Test
    fun addSheetOnAPhotoShowsOnlyWhatIsSwitchedOn() {
        val trim = SampleDesigns.chairRailWall
        val design =
            trim.copy(
                layers = trim.layers.map { it.copy(overPhoto = it.id != SampleDesigns.baseboard) },
                wallOverPhoto = false,
            )
        capture("add-sheet-photo", AddSheet, dark = false) {
            Surface(it) {
                AddTrimSheet(
                    SampleDesigns.state(design),
                    onAction = {},
                    onClose = {},
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    photo = rememberPreviewPhoto(rememberGrayRoom()),
                )
            }
        }
    }

    @Test
    fun everyWood() =
        capture("wood", WoodWalls, dark = false) {
            Column(it) {
                Row(Modifier.weight(1f)) {
                    WallCanvas(SampleDesigns.boardAndBattenWall.madeOf(Wood.WALNUT), Modifier.weight(1f).fillMaxSize())
                    WallCanvas(
                        SampleDesigns.pictureFrameWall.madeOf(Wood.NATURAL_OAK),
                        Modifier.weight(1f).fillMaxSize(),
                    )
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(SampleDesigns.shiplapWall.madeOf(Wood.NATURAL_OAK), Modifier.weight(1f).fillMaxSize())
                    WallCanvas(
                        SampleDesigns.beadBoardWall.madeOf(Wood.BLACK_STAINED),
                        Modifier.weight(1f).fillMaxSize(),
                    )
                }
                Row(Modifier.weight(1f)) {
                    OnAPhoto(SampleDesigns.slatsWall.madeOf(Wood.NATURAL_OAK), Modifier.weight(1f))
                    OnAPhoto(SampleDesigns.beadBoardWall.madeOf(Wood.WALNUT), Modifier.weight(1f))
                }
            }
        }

    @Test
    fun slatsSelectedAroundAWindow() =
        capture("slats-selected", Phone, dark = false) {
            val window =
                Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(54))
            Design(
                SampleDesigns.state(SampleDesigns.slatsWall.copy(openings = listOf(window)), SampleDesigns.slats),
                it,
            )
        }

    @Test
    fun aFireplaceSelected() =
        capture("fireplace-settings", Phone, dark = false) {
            val opening =
                SampleDesigns.fireplaceWall.openings
                    .single()
                    .id
            Design(SampleDesigns.state(SampleDesigns.fireplaceWall, opening = opening), it)
        }

    @Test
    fun wallArtSelected() =
        capture("wall-art-settings", Phone, dark = false) {
            Design(SampleDesigns.state(SampleDesigns.decoratedWall, selection = SampleDesigns.art), it)
        }

    @Test
    fun aWideColumnSelected() =
        capture("wide-column", Phone, dark = false) {
            Design(SampleDesigns.state(SampleDesigns.wideColumnWall, selection = SampleDesigns.pictureFrames), it)
        }

    @Test
    fun doubleFramesSelected() =
        capture("double-frames", Phone, dark = false) {
            Design(SampleDesigns.state(SampleDesigns.doubleFrameWall, selection = SampleDesigns.pictureFrames), it)
        }

    @Test
    fun gripsAroundASmallPicture() =
        capture("small-picture", Phone, dark = false) {
            val picture =
                WallArt(
                    ArtPicture.ABSTRACT,
                    Hanging(
                        ArtArrangement.SINGLE,
                        left = Length.inches(60),
                        bottom = Length.inches(50),
                        frameWidth = Length.inches(4),
                        frameHeight = Length.inches(5),
                        gap = Length.Zero,
                    ),
                )
            val layer = TrimLayer(SampleDesigns.art, picture, TrimLayer.DefaultColor)
            val wall = SampleDesigns.emptyWall.copy(layers = listOf(layer))
            Design(SampleDesigns.state(wall, selection = SampleDesigns.art), it)
        }

    @Test
    fun framesBesideADoor() =
        capture("frames-beside-door", Phone, dark = false) {
            val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(3))
            val frames =
                PictureFrame
                    .forWall(
                        SampleDesigns.emptyWall.wall,
                        Region.FULL_HEIGHT,
                    ).withRows(2, Length.inches(91))
            val wall =
                SampleDesigns.emptyWall.copy(
                    layers = listOf(TrimLayer(SampleDesigns.pictureFrames, frames, TrimLayer.DefaultColor)),
                    openings = listOf(door),
                )
            Design(SampleDesigns.state(wall, selection = SampleDesigns.pictureFrames), it)
        }

    @Test
    fun theFrameSettings() =
        capture("frame-settings", DpSize(400.dp, 1220.dp), dark = false) {
            val state = SampleDesigns.state(SampleDesigns.wideColumnWall, selection = SampleDesigns.pictureFrames)
            Surface(it) {
                LayerSettings(
                    state,
                    state.design.layer(SampleDesigns.pictureFrames)!!,
                    {},
                    { _, _ -> },
                    {},
                    Modifier.padding(16.dp),
                )
            }
        }

    @Test
    fun aVaseSelected() =
        capture("vase-settings", Phone, dark = false) {
            Design(SampleDesigns.state(SampleDesigns.decoratedWall, selection = SampleDesigns.vase), it)
        }

    @Test
    fun everyMantel() =
        capture("mantels", WoodWalls, dark = false) {
            val beam =
                SampleDesigns.fireplaceWall.let { design ->
                    design.copy(
                        layers =
                            design.layers.map {
                                if (it.spec is Mantel) {
                                    it.copy(spec = Mantel.of(MantelStyle.BEAM), finish = Wood.WALNUT)
                                } else {
                                    it
                                }
                            },
                    )
                }
            Column(it) {
                Row(Modifier.weight(1f)) {
                    WallCanvas(SampleDesigns.fireplaceWall, Modifier.weight(1f).fillMaxSize())
                    WallCanvas(beam, Modifier.weight(1f).fillMaxSize())
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(SampleDesigns.shiplapWall.withTheFireplace(), Modifier.weight(1f).fillMaxSize())
                    WallCanvas(SampleDesigns.pictureFrameWall.withTheFireplace(), Modifier.weight(1f).fillMaxSize())
                }
                Row(Modifier.weight(1f)) {
                    OnAPhoto(SampleDesigns.fireplaceWall, Modifier.weight(1f))
                    OnAPhoto(beam, Modifier.weight(1f))
                }
            }
        }

    @Test
    fun everyProfileIconInLightAndDark() {
        val wall = SampleDesigns.chairRailWall.wall
        val moldings =
            listOf(
                Baseboard.forWall(wall),
                ChairRail.forWall(wall, Length.inches(3)),
                Crown.forWall(wall),
                Casing.forWall(wall),
            )
        for (dark in listOf(false, true)) {
            capture("profile-icons-${if (dark) "dark" else "light"}", DpSize(480.dp, 520.dp), dark) {
                Surface(it) {
                    Column {
                        for (molding in moldings) {
                            ProfilePicker(
                                TrimLayer(LayerId("molding"), molding, TrimLayer.DefaultColor),
                                onAction = {},
                                Modifier.padding(8.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun everyProfileOnTheWall() =
        capture("profiles", DpSize(900.dp, 900.dp), dark = false) {
            val design = SampleDesigns.casingWall
            Column(it) {
                Profile.entries.forEach { profile ->
                    val layers =
                        listOf(Crown.forWall(design.wall, profile), Baseboard.forWall(design.wall, profile))
                            .map { spec ->
                                TrimLayer(LayerId(spec.kind.slug), spec, TrimLayer.DefaultColor)
                            }
                    val shaped =
                        design.copy(
                            wall = Wall(Length.inches(30), Length.inches(14)),
                            openings = emptyList(),
                            layers = layers,
                        )
                    Row(Modifier.weight(1f)) {
                        WallCanvas(shaped, Modifier.weight(1f).fillMaxSize())
                        WallCanvas(
                            shaped.copy(
                                layers =
                                    listOf(
                                        TrimLayer(
                                            LayerId("rail"),
                                            ChairRail(Length.inches(7), Length.inches(5), profile),
                                            TrimLayer.DefaultColor,
                                        ),
                                    ),
                            ),
                            Modifier.weight(1f).fillMaxSize(),
                        )
                        OnAPhoto(shaped, Modifier.weight(1f))
                    }
                }
            }
        }

    @Test
    fun floatingShelves() =
        capture("floating-shelves", DpSize(800.dp, 600.dp), dark = false) {
            val shelves = SampleDesigns.shelvesWall.layer(SampleDesigns.shelves)!!
            val besideTheFireplace =
                SampleDesigns.fireplaceWall
                    .withTrim(shelves.copy(spec = Shelves.forWall(SampleDesigns.shelvesWall.wall).copy(count = 3)))
            val onSlats = SampleDesigns.slatsWall.withTrim(shelves.copy(finish = Wood.WALNUT))
            Column(it) {
                Row(Modifier.weight(1f)) {
                    WallCanvas(SampleDesigns.shelvesWall, Modifier.weight(1f).fillMaxSize())
                    WallCanvas(besideTheFireplace, Modifier.weight(1f).fillMaxSize())
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(onSlats, Modifier.weight(1f).fillMaxSize())
                    OnAPhoto(SampleDesigns.shelvesWall, Modifier.weight(1f))
                }
            }
        }

    @Test
    fun builtIns() =
        capture("built-ins", DpSize(1200.dp, 1200.dp), dark = false) {
            val builtIn = SampleDesigns.builtInWall.layer(SampleDesigns.builtIn)!!
            val spec = builtIn.spec as BuiltIn

            fun WallDesign.with(
                id: String,
                finish: Finish = builtIn.finish,
                change: BuiltIn.() -> BuiltIn = { this },
            ) = withTrim(builtIn.copy(id = LayerId(id), spec = spec.change(), finish = finish))
            val flanking =
                SampleDesigns.fireplaceWall
                    .with("left")
                    .with("right")
                    .withCrown()
            val oak = SampleDesigns.emptyWall.with("oak", Wood.NATURAL_OAK)
            val navy = Finish.Painted(Rgb(0x2C3E50))
            val low = SampleDesigns.emptyWall.with("low", navy) { withStyle(BuiltInStyle.CABINETS) }
            val bookcase = SampleDesigns.boardAndBattenWall.with("tall") { withStyle(BuiltInStyle.BOOKCASE) }
            val studio = SampleDesigns.emptyWall.copy(wall = Room.STUDIO.wall)
            val besideAFireplace =
                SampleDesigns.emptyWall
                    .copy(wall = Room.EMPTY.wall)
                    .withTheFireplace()
                    .withTrim(TrimLayer(LayerId("left"), BuiltIn.forWall(Room.EMPTY.wall), builtIn.finish))
                    .withTrim(TrimLayer(LayerId("right"), BuiltIn.forWall(Room.EMPTY.wall), builtIn.finish))
            Column(it) {
                listOf(flanking, oak, low, bookcase).chunked(2).forEach { pair ->
                    Row(Modifier.weight(1f)) {
                        pair.forEach { design -> WallCanvas(design, Modifier.weight(1f).fillMaxSize()) }
                    }
                }
                Row(Modifier.weight(1f)) {
                    InARoom(besideAFireplace, Room.EMPTY, Modifier.weight(1f))
                    InARoom(
                        studio.with("low", navy) { withStyle(BuiltInStyle.CABINETS) },
                        Room.STUDIO,
                        Modifier.weight(1f),
                    )
                }
            }
        }

    @Test
    fun filledShelves() =
        capture("filled-shelves", DpSize(1200.dp, 1200.dp), dark = false) {
            fun filled(
                contents: ShelfContents,
                finish: Finish,
                wall: Wall = SampleDesigns.emptyWall.wall,
                style: BuiltInStyle = BuiltInStyle.SHELVES_OVER_CABINETS,
            ) = SampleDesigns.emptyWall
                .copy(wall = wall)
                .withTrim(
                    TrimLayer(
                        LayerId("filled"),
                        BuiltIn.forWall(wall).withStyle(style).copy(contents = contents),
                        finish,
                    ),
                )
            val navy = Finish.Painted(Rgb(0x2C3E50))
            Column(it) {
                Row(Modifier.weight(1f)) {
                    WallCanvas(filled(ShelfContents.BOOKS, navy), Modifier.weight(1f).fillMaxSize())
                    WallCanvas(
                        filled(
                            ShelfContents.STYLED,
                            SampleDesigns.builtInWall.layer(SampleDesigns.builtIn)!!.finish,
                            style = BuiltInStyle.BOOKCASE,
                        ),
                        Modifier.weight(1f).fillMaxSize(),
                    )
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(filled(ShelfContents.STYLED, Wood.WALNUT), Modifier.weight(1f).fillMaxSize())
                    InARoom(
                        WallStyle.MOODY_LIBRARY.on(SampleDesigns.emptyWall.copy(wall = Room.ARMCHAIR.wall)),
                        Room.ARMCHAIR,
                        Modifier.weight(1f),
                    )
                }
            }
        }

    @Test
    fun televisionAndSpeakers() =
        capture("tv-and-speakers", DpSize(1200.dp, 1200.dp), dark = false) {
            fun WallDesign.with(
                kind: TrimKind,
                finish: Finish = kind.usualFinish!!,
            ) = withTrim(TrimLayer(LayerId(kind.slug), kind.forWall(wall), finish))

            fun WallDesign.withSpeakers(
                style: SpeakerStyle,
                finish: Finish = TrimKind.SPEAKERS.usualFinish!!,
            ) = withTrim(TrimLayer(LayerId(style.name), Speakers.forWall(wall, style), finish))
            val everySpeaker =
                SampleDesigns.boardAndBattenWall
                    .with(TrimKind.TELEVISION)
                    .withSpeakers(SpeakerStyle.SOUNDBAR)
                    .withSpeakers(SpeakerStyle.TOWERS)
            val overTheFireplace =
                SampleDesigns.fireplaceWall
                    .with(TrimKind.TELEVISION, Wood.NATURAL_OAK)
                    .withSpeakers(SpeakerStyle.SOUNDBAR)
            val lowCabinets =
                SampleDesigns.emptyWall
                    .withTrim(
                        TrimLayer(
                            SampleDesigns.builtIn,
                            BuiltIn.forWall(SampleDesigns.emptyWall.wall).withStyle(BuiltInStyle.CABINETS),
                            Finish.Painted(Rgb(0x2C3E50)),
                        ),
                    ).with(TrimKind.TELEVISION)
                    .withSpeakers(SpeakerStyle.BOOKSHELF, Wood.WALNUT)
            val slats =
                SampleDesigns.slatsWall
                    .with(TrimKind.TELEVISION)
                    .withSpeakers(SpeakerStyle.TOWERS, Wood.WALNUT)
            val studio =
                SampleDesigns.emptyWall
                    .copy(wall = Room.STUDIO.wall)
                    .with(TrimKind.TELEVISION)
                    .withSpeakers(SpeakerStyle.SOUNDBAR)
            val empty =
                SampleDesigns.emptyWall
                    .copy(wall = Room.EMPTY.wall)
                    .with(TrimKind.TELEVISION)
                    .withSpeakers(SpeakerStyle.TOWERS)
            Column(it) {
                listOf(everySpeaker, overTheFireplace, lowCabinets, slats).chunked(2).forEach { pair ->
                    Row(Modifier.weight(1f)) {
                        pair.forEach { design -> WallCanvas(design, Modifier.weight(1f).fillMaxSize()) }
                    }
                }
                Row(Modifier.weight(1f)) {
                    InARoom(studio, Room.STUDIO, Modifier.weight(1f))
                    InARoom(empty, Room.EMPTY, Modifier.weight(1f))
                }
            }
        }

    @Test
    fun artSconcesAndVases() =
        capture("art-sconces-and-vases", DpSize(1200.dp, 1600.dp), dark = false) {
            val closeUp = SampleDesigns.emptyWall.copy(wall = Wall(Length.feetAndInches(12), Length.feetAndInches(5)))

            fun WallDesign.lined(
                specs: List<FurnishingSpec>,
                finish: Finish,
            ) = copy(
                wallColor = Rgb(0xC9C3B6),
                layers =
                    specs.mapIndexed { index, spec ->
                        val centre = wall.width * (index * 2 + 1) / (specs.size * 2)
                        val placed = spec.movedTo(left = centre - spec.width / 2, bottom = Length.inches(8))
                        TrimLayer(LayerId("$index"), placed, finish)
                    },
            )

            fun single(style: SconceStyle) = Sconces.of(style).copy(isPair = false)

            Column(it) {
                Row(Modifier.weight(1f)) {
                    WallCanvas(
                        closeUp.copy(wall = Wall(Length.feetAndInches(18), Length.feetAndInches(6))).lined(
                            ArtPicture.entries.map { picture -> WallArt.of(picture) },
                            TrimKind.WALL_ART.usualFinish!!,
                        ),
                        Modifier.weight(1f).fillMaxSize(),
                    )
                    WallCanvas(
                        closeUp.lined(
                            MirrorShape.entries.map { shape -> Mirror.of(shape) },
                            TrimKind.SCONCES.usualFinish!!,
                        ),
                        Modifier.weight(1f).fillMaxSize(),
                    )
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(
                        closeUp
                            .copy(wall = Wall(Length.feetAndInches(6), Length.feetAndInches(3)))
                            .lined(SconceStyle.entries.map(::single), TrimKind.SCONCES.usualFinish!!),
                        Modifier.weight(1f).fillMaxSize(),
                    )
                    WallCanvas(
                        closeUp
                            .copy(wall = Wall(Length.feetAndInches(9), Length.feetAndInches(4)))
                            .lined(
                                VaseStyle.entries.zip(VaseStems.entries) { style, stems -> Vase.of(style, stems) },
                                TrimKind.VASE.usualFinish!!,
                            ),
                        Modifier.weight(1f).fillMaxSize(),
                    )
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(SampleDesigns.decoratedWall, Modifier.weight(1f).fillMaxSize())
                    WallCanvas(
                        SampleDesigns.emptyWall
                            .copy(wallColor = Rgb(0x34463C))
                            .withTrim(
                                TrimLayer(
                                    SampleDesigns.art,
                                    WallArt.of(ArtPicture.BOTANICAL, ArtArrangement.GRID),
                                    Wood.WALNUT,
                                ),
                            ).withTrim(
                                TrimLayer(
                                    SampleDesigns.sconces,
                                    Sconces.of(SconceStyle.GLOBE),
                                    TrimKind.SCONCES.usualFinish!!,
                                ),
                            ),
                        Modifier.weight(1f).fillMaxSize(),
                    )
                }
                Row(Modifier.weight(1f)) {
                    InARoom(
                        SampleDesigns.decoratedWall.copy(wall = Room.EMPTY.wall),
                        Room.EMPTY,
                        Modifier.weight(1f),
                    )
                    InARoom(
                        SampleDesigns.emptyWall
                            .copy(wall = Room.STUDIO.wall)
                            .withTrim(
                                TrimLayer(
                                    SampleDesigns.art,
                                    WallArt.of(ArtPicture.LINES, ArtArrangement.PAIR),
                                    Wood.NATURAL_OAK,
                                ),
                            ).withTrim(
                                TrimLayer(
                                    SampleDesigns.sconces,
                                    Sconces.of(SconceStyle.LINEAR),
                                    TrimKind.SCONCES.usualFinish!!,
                                ),
                            ),
                        Room.STUDIO,
                        Modifier.weight(1f),
                    )
                }
            }
        }

    @Test
    fun everyStyle() = everyStyleOn("styles", SampleDesigns.emptyWall)

    @Test
    fun everyStyleAroundADoorAndAWindow() =
        everyStyleOn(
            "styles-around-openings",
            SampleDesigns.casingWall.copy(wall = Wall(Length.feetAndInches(16), Length.feetAndInches(9))),
        )

    private fun everyStyleOn(
        name: String,
        wall: WallDesign,
    ) = capture(name, DpSize(1200.dp, 1200.dp), dark = false) {
        Column(it) {
            WallStyle.entries.map { style -> style.on(wall) }.chunked(3).forEach { row ->
                Row(Modifier.weight(1f)) {
                    row.forEach { design -> WallCanvas(design, Modifier.weight(1f).fillMaxSize()) }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    @Test
    fun stylesInEveryRoom() =
        capture("styles-in-rooms", DpSize(1200.dp, 2000.dp), dark = false) {
            val shown = WallStyle.entries.zip(List(WallStyle.entries.size) { n -> Room.entries[n % Room.entries.size] })
            Column(it) {
                shown.chunked(2).forEach { row ->
                    Row(Modifier.weight(1f)) {
                        row.forEach { (style, room) ->
                            val design = style.on(SampleDesigns.emptyWall.copy(wall = room.wall))
                            InARoom(design, room, Modifier.weight(1f))
                        }
                        repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

    @Test
    fun everyWallFinish() =
        capture("wall-finishes", WoodWalls, dark = false) {
            fun finished(
                finish: WallFinish,
                color: Int,
            ) = SampleDesigns.chairRailWall.copy(
                wallFinish = finish,
                wallColor = Rgb(color),
                lowerWallColor = TrimLayer.DefaultColor,
            )
            Column(it) {
                Row(Modifier.weight(1f)) {
                    WallCanvas(finished(WallFinish.LIMEWASH, 0xC9A38A), Modifier.weight(1f).fillMaxSize())
                    WallCanvas(finished(WallFinish.STRIPES, 0xB7C4A8), Modifier.weight(1f).fillMaxSize())
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(finished(WallFinish.TRELLIS, 0x2C3A4F), Modifier.weight(1f).fillMaxSize())
                    WallCanvas(finished(WallFinish.LEAVES, 0x3E5641), Modifier.weight(1f).fillMaxSize())
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(finished(WallFinish.GRASSCLOTH, 0xD8C9A8), Modifier.weight(1f).fillMaxSize())
                    OnAPhoto(finished(WallFinish.LEAVES, 0xF3E9D2), Modifier.weight(1f))
                }
            }
        }

    @Test
    fun popularWallpapers() =
        capture("wallpapers", WoodWalls, dark = false) {
            fun papered(
                pattern: WallFinish,
                color: Int,
            ) = SampleDesigns.emptyWall.copy(wallFinish = pattern, wallColor = Rgb(color))
            Column(it) {
                listOf(
                    papered(WallFinish.HERRINGBONE, 0xE6E0D4) to papered(WallFinish.SCALLOPS, 0x2F4F4F),
                    papered(WallFinish.POLKA_DOTS, 0xE8C9C1) to papered(WallFinish.FLORAL, 0x2C3A4F),
                    papered(WallFinish.DAMASK, 0xB7C4A8) to papered(WallFinish.PALM, 0xF3E9D2),
                ).forEach { (left, right) ->
                    Row(Modifier.weight(1f)) {
                        WallCanvas(left, Modifier.weight(1f).fillMaxSize())
                        WallCanvas(right, Modifier.weight(1f).fillMaxSize())
                    }
                }
            }
        }

    @Test
    fun everyBrickAndStone() =
        capture("brick-and-stone", DpSize(800.dp, 1200.dp), dark = false) {
            fun WallDesign.of(
                finish: WallFinish,
                color: Rgb = wallColor,
            ) = copy(wallFinish = finish, wallColor = color)
            Column(it) {
                listOf(
                    SampleDesigns.shelvesWall.of(WallFinish.RED_BRICK) to
                        SampleDesigns.emptyWall.of(WallFinish.WHITEWASHED_BRICK),
                    SampleDesigns.chairRailWall.of(WallFinish.PAINTED_BRICK, TrimLayer.DefaultColor) to
                        SampleDesigns.shelvesWall.of(WallFinish.PAINTED_BRICK, Rgb(0x2C3A4F)),
                    SampleDesigns.fireplaceWall.of(WallFinish.STACKED_STONE) to
                        SampleDesigns.fireplaceWall.of(WallFinish.FIELDSTONE),
                ).forEach { (left, right) ->
                    Row(Modifier.weight(1f)) {
                        WallCanvas(left, Modifier.weight(1f).fillMaxSize())
                        WallCanvas(right, Modifier.weight(1f).fillMaxSize())
                    }
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(SampleDesigns.casingWall.of(WallFinish.LIMESTONE), Modifier.weight(1f).fillMaxSize())
                    OnAPhoto(SampleDesigns.shelvesWall.of(WallFinish.RED_BRICK), Modifier.weight(1f))
                }
            }
        }

    @Test
    fun openingsPastTheEdgesOfTheWall() =
        capture("cut-off-openings", DpSize(800.dp, 700.dp), dark = false) {
            val fireplace =
                SampleDesigns.fireplaceWall.let { design ->
                    design.copy(
                        openings =
                            design.openings.map {
                                it.copy(left = Length.inches(118), borderFinish = WallFinish.STACKED_STONE)
                            },
                    )
                }
            Column(it) {
                Row(Modifier.weight(1f)) {
                    WallCanvas(SampleDesigns.cutOffWall, Modifier.weight(1f).fillMaxSize())
                    WallCanvas(fireplace, Modifier.weight(1f).fillMaxSize())
                }
                Row(Modifier.weight(1f)) {
                    OnAPhoto(SampleDesigns.cutOffWall, Modifier.weight(1f))
                    OnAPhoto(fireplace, Modifier.weight(1f))
                }
            }
        }

    @Test
    fun aCutOffDoorSelected() =
        capture("cut-off-door-settings", Phone, dark = false) {
            val door =
                SampleDesigns.cutOffWall.openings
                    .first()
                    .id
            Design(SampleDesigns.state(SampleDesigns.cutOffWall, opening = door), it)
        }

    @Test
    fun everyFireplaceBorder() =
        capture("fireplace-borders", WoodWalls, dark = false) {
            fun bordered(
                finish: WallFinish?,
                color: Rgb = OpeningKind.FIREPLACE.defaultColor,
                design: WallDesign = SampleDesigns.fireplaceWall,
            ) = design.copy(
                openings =
                    design.openings.map {
                        it.copy(borderFinish = finish, color = color, tileWidth = Length.inches(9))
                    },
            )
            Column(it) {
                listOf(
                    bordered(null) to bordered(WallFinish.RED_BRICK),
                    bordered(WallFinish.WHITEWASHED_BRICK) to
                        bordered(WallFinish.PAINTED_BRICK, Rgb(0x2C3A4F)),
                    bordered(WallFinish.FIELDSTONE) to
                        bordered(
                            WallFinish.STACKED_STONE,
                            design = SampleDesigns.fireplaceWall.copy(wallFinish = WallFinish.STACKED_STONE),
                        ),
                ).forEach { (left, right) ->
                    Row(Modifier.weight(1f)) {
                        WallCanvas(left, Modifier.weight(1f).fillMaxSize())
                        WallCanvas(right, Modifier.weight(1f).fillMaxSize())
                    }
                }
                Row(Modifier.weight(1f)) {
                    WallCanvas(bordered(WallFinish.LIMESTONE), Modifier.weight(1f).fillMaxSize())
                    OnAPhoto(bordered(WallFinish.STACKED_STONE), Modifier.weight(1f))
                }
            }
        }

    @Test
    fun brickInTheWallSettings() =
        capture("brick-settings", DpSize(400.dp, 420.dp), dark = false) {
            Surface(it) {
                WallSection(
                    SampleDesigns.state(SampleDesigns.emptyWall.copy(wallFinish = WallFinish.WHITEWASHED_BRICK)),
                    open = true,
                    onToggle = {},
                    onAction = {},
                    contentPadding = PaddingValues(horizontal = 16.dp),
                )
            }
        }

    @Test
    fun wallSettingsAboveAndBelowARail() =
        capture("wall-settings", DpSize(400.dp, 620.dp), dark = false) {
            Surface(it) {
                WallSection(
                    SampleDesigns.state(SampleDesigns.chairRailWall.copy(wallFinish = WallFinish.LIMEWASH)),
                    open = true,
                    onToggle = {},
                    onAction = {},
                    contentPadding = PaddingValues(horizontal = 16.dp),
                )
            }
        }

    @Test
    fun woodInALayersSettings() =
        capture("wood-settings", DpSize(400.dp, 420.dp), dark = false) {
            val state = SampleDesigns.state(SampleDesigns.slatsWall, SampleDesigns.slats)
            Surface(it) {
                LayerSettings(state, state.design.layer(SampleDesigns.slats)!!, {
                }, { _, _ -> }, {}, contentPadding = PaddingValues(horizontal = 16.dp))
            }
        }

    @Test
    fun landscapeInLightAndDark() {
        val state = selecting(TrimKind.PICTURE_FRAME)
        capture("landscape-light", Landscape, dark = false) { Design(state, it) }
        capture("landscape-dark", Landscape, dark = true) { Design(state, it) }
    }

    @Test
    fun startInLightAndDark() {
        for (dark in listOf(false, true)) {
            capture("start-${if (dark) "dark" else "light"}", Phone, dark) {
                Surface(it) {
                    StartScreen(
                        PhotoPicking(take = {}, choose = {}),
                        onRoom = {},
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    )
                }
            }
        }
    }

    @Test
    fun rooms() {
        val designs =
            listOf(
                SampleDesigns.boardAndBattenAloneWall,
                SampleDesigns.pictureFrameWall,
                SampleDesigns.shelvesWall,
                SampleDesigns.slatsWall,
                SampleDesigns.chairRailWall,
                SampleDesigns.emptyWall,
            )
        capture("rooms", DpSize(800.dp, 900.dp), dark = false) { modifier ->
            Surface(modifier) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    designs.zip(Room.entries + Room.STUDIO).chunked(2).forEach { pair ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (design, room) -> InARoom(design, room, Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun framesSelectedOnAPhoto() =
        capture("photo-frames", DpSize(400.dp, 300.dp), dark = false) {
            EditablePhoto(
                selecting(TrimKind.PICTURE_FRAME),
                onAction = {},
                photo = grayPhoto(),
                corners =
                    PhotoCorners(
                        PhotoPoint(0.1, 0.07),
                        PhotoPoint(0.9, 0.22),
                        PhotoPoint(0.9, 0.78),
                        PhotoPoint(0.1, 0.93),
                    ),
                modifier = it,
            )
        }

    @Test
    fun designsInLightAndDark() {
        val designs =
            listOf(
                SavedDesign(1, "Dining room", SampleDesigns.pictureFrameWall),
                SavedDesign(2, "Hallway", SampleDesigns.boardAndBattenWall),
                SavedDesign(3, "Bedroom", SampleDesigns.shiplapWall),
                SavedDesign(4, "Wall with Doorway", SampleDesigns.chairRailWall),
                SavedDesign(5, "Living room", SampleDesigns.pictureFrameWall),
                SavedDesign(
                    6,
                    "Stairwell",
                    SampleDesigns.boardAndBattenAloneWall.copy(
                        wall = Wall(Length.feetAndInches(8), Length.feetAndInches(16)),
                    ),
                ),
            )
        for (dark in listOf(false, true)) {
            capture("designs-${if (dark) "dark" else "light"}", Phone, dark) {
                val photos = mapOf(1L to grayPhoto(), 4L to grayPhoto(600, 800), 5L to grayPhoto(1200, 500))
                Surface(it) {
                    DesignsScreen(
                        designs,
                        open = 2,
                        onOpen = {},
                        onNew = {},
                        onDelete = {},
                        onClose = {},
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        photoOf = { id -> photos[id]?.let { WallPhoto(it.toPng(), StartingCorners) } },
                    )
                }
            }
        }
    }

    @Test
    fun licencesInLightAndDark() {
        val libraries = runBlocking { licences(readLicences()) }
        for (dark in listOf(false, true)) {
            capture("licences-${if (dark) "dark" else "light"}", Phone, dark) {
                Surface(it) {
                    LicencesScreen(libraries, onClose = {}, contentPadding = PaddingValues(horizontal = 16.dp))
                }
            }
        }
    }

    @Test
    fun modalCardInLightAndDark() {
        for (dark in listOf(false, true)) {
            capture("modal-card-${if (dark) "dark" else "light"}", PickerRow, dark) {
                ModalScreen(remember { MutableTransitionState(true) }, it, ModalStyle.CARD) {
                    ScreenHeader("Cut list", onClose = {}, Modifier.padding(horizontal = 16.dp), ModalStyle.CARD)
                }
            }
        }
    }

    @Test
    fun savedColorsInLightAndDark() {
        for (dark in listOf(false, true)) {
            capture("saved-colors-${if (dark) "dark" else "light"}", PickerRow, dark) {
                Surface(it) {
                    CompositionLocalProvider(LocalSavedColors provides SavedColors(listOf(Hallway, FrontDoor))) {
                        ColorPicker(
                            "Wall color",
                            Hallway.rgb,
                            onPick = {},
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun longColorNames() =
        capture("long-color-names", DpSize(400.dp, 140.dp), dark = false) {
            Surface(it) {
                CompositionLocalProvider(LocalSavedColors provides SavedColors(listOf(LongName, FrontDoor))) {
                    ColorPicker(
                        "Wall above rail",
                        LongName.rgb,
                        onPick = {},
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    )
                }
            }
        }

    @Test
    fun colorDialogInLightAndDark() {
        for (dark in listOf(false, true)) {
            capture("color-dialog-${if (dark) "dark" else "light"}", Phone, dark, isDialog()) {
                ColorPickerDialog(Hallway.rgb, onDismiss = {}, initialName = Hallway.name, onDelete = {}) { _, _ -> }
            }
        }
    }

    private fun capture(
        name: String,
        size: DpSize,
        dark: Boolean,
        shot: SemanticsMatcher = hasTestTag(SHOT),
        content: @Composable (Modifier) -> Unit,
    ) = runDesktopComposeUiTest(size.width.pixels, size.height.pixels) {
        setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(SCALE),
                LocalPictureDispatcher provides Dispatchers.Unconfined,
            ) {
                TrimLabTheme(darkTheme = dark) { content(Modifier.size(size).testTag(SHOT)) }
            }
        }
        waitForIdle()
        onNode(shot).captureRoboImage("screenshots/$name.png")
    }

    private val Dp.pixels: Int get() = (SCALE * value).toInt()

    private companion object {
        const val SHOT = "shot"
        const val SCALE = 2f
        val Phone = DpSize(400.dp, 820.dp)
        val AddSheet = DpSize(400.dp, 1000.dp)
        val WoodWalls = DpSize(800.dp, 900.dp)
        val Landscape = DpSize(860.dp, 400.dp)
        val PickerRow = DpSize(400.dp, 96.dp)
        val Hallway = PaintColor("Hallway", Rgb(0x8A9A7B))
        val LongName = PaintColor("Upstairs hallway and guest room sage tint", Rgb(0x8A9A7B))
        val FrontDoor = PaintColor("Front door", Rgb(0x7A2E2E))
    }
}

@Composable
private fun Design(
    state: EditorState,
    modifier: Modifier,
) = DesignScreen(
    state = state,
    onAction = {},
    onWallSize = {},
    onCutList = {},
    onDimension = {},
    onCustom = { _, _ -> },
    modifier = modifier,
    contentPadding = PaddingValues(horizontal = 16.dp),
    hints = InMemoryHints(Hint.DRAG),
)

@Composable
private fun InARoom(
    design: WallDesign,
    room: Room,
    modifier: Modifier = Modifier,
) {
    val photo = remember { runBlocking { room.photo() } }
    val foreground = remember { photo.foreground?.decodeToImageBitmap() }
    PhotoWall(
        SampleDesigns.state(design.copy(wall = room.wall)).scene,
        design.units,
        photo.image.decodeToImageBitmap(),
        photo.corners,
        modifier.fillMaxSize(),
        foreground = foreground,
    )
}

@Composable
private fun OnAPhoto(
    design: WallDesign,
    modifier: Modifier,
) = PhotoWall(SampleDesigns.state(design).scene, design.units, grayPhoto(), StartingCorners, modifier.fillMaxSize())

private fun WallDesign.madeOf(wood: Wood): WallDesign = copy(layers = layers.map { it.copy(finish = wood) })

private fun selecting(kind: TrimKind): EditorState {
    val design = designWith(kind)
    return SampleDesigns.state(design, design.layers.first { it.spec.kind == kind }.id)
}

private fun designWith(kind: TrimKind): WallDesign =
    when (kind) {
        TrimKind.BASEBOARD, TrimKind.CHAIR_RAIL -> SampleDesigns.chairRailWall
        TrimKind.CROWN -> SampleDesigns.chairRailWall.withCrown()
        TrimKind.PICTURE_FRAME -> SampleDesigns.pictureFrameWall
        TrimKind.BOARD_AND_BATTEN -> SampleDesigns.boardAndBattenWall
        TrimKind.SHIPLAP -> SampleDesigns.shiplapWall
        TrimKind.BEAD_BOARD -> SampleDesigns.beadBoardWall
        TrimKind.SLATS -> SampleDesigns.slatsWall
        TrimKind.GRID_PANEL -> SampleDesigns.gridPanelWall
        TrimKind.CASING -> SampleDesigns.casingWall
        TrimKind.MANTEL -> SampleDesigns.fireplaceWall
        TrimKind.SHELVES -> SampleDesigns.shelvesWall
        TrimKind.BUILT_IN -> SampleDesigns.builtInWall
        TrimKind.TELEVISION, TrimKind.SPEAKERS -> SampleDesigns.televisionWall
        TrimKind.WALL_ART, TrimKind.SCONCES, TrimKind.VASE -> SampleDesigns.decoratedWall
        TrimKind.MIRROR -> SampleDesigns.mirrorWall
    }

private fun WallDesign.withTheFireplace(): WallDesign =
    withTrim(SampleDesigns.fireplaceWall.layer(SampleDesigns.mantel)!!)

private fun WallDesign.withCrown(): WallDesign =
    copy(layers = layers + TrimLayer(LayerId("crown"), Crown.forWall(wall), TrimLayer.DefaultColor))

@Preview(widthDp = 400, heightDp = 820)
@Composable
private fun CrownDesignPreview() = Design(selecting(TrimKind.CROWN), Modifier)
