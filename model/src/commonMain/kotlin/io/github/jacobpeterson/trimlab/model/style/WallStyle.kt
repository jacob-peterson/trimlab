package io.github.jacobpeterson.trimlab.model.style

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.MirrorShape
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle

enum class WallStyle(
    private val decorate: WallDesign.() -> WallDesign,
) {
    COLOR_DRENCHED({
        painted(Stormy, trim = Stormy)
            .withBaseboard(Profile.FLAT, Stormy)
            .withCasing(Profile.FLAT, Stormy)
            .withMantel(MantelStyle.SURROUND, Stormy)
            .with(GridPanel.forWall(wall), Stormy)
            .withArt(ArtPicture.ABSTRACT, AgedGold)
            .withSconces(SconceStyle.LINEAR, AgedGold)
            .withVaseOnTheMantel(Vase.of(VaseStyle.BOTTLE), Terracotta, ON_THE_RIGHT)
    }),
    PARISIAN({
        painted(Chalk, trim = Chalk)
            .withBaseboard(Profile.COLONIAL, Chalk, Scale.GRAND)
            .withCrown(Profile.COVE, Chalk, Scale.GRAND)
            .withCasing(Profile.COLONIAL, Chalk)
            .withFireplace(WallFinish.LIMESTONE, MantelStyle.SURROUND, Chalk)
            .withTallOverShortFrames(Chalk)
            .withArt(MirrorShape.ARCHED, AgedGold)
            .withSconces(SconceStyle.GLOBE, AgedGold)
            .withVaseOnTheMantel(Vase.of(VaseStyle.ROUND), Porcelain, ON_THE_RIGHT)
            .withVaseOnTheFloor(Vase.of(VaseStyle.URN, VaseStems.BRANCHES).copy(vaseHeight = FloorVase), Stoneware)
    }),
    JAPANDI({
        painted(Oatmeal, trim = Oatmeal)
            .withCasing(Profile.FLAT, Wood.NATURAL_OAK)
            .withMantel(MantelStyle.BEAM, Wood.BLACK_STAINED)
            .with(Slats.forWall(wall), Wood.NATURAL_OAK)
            .withLowCabinets(Wood.BLACK_STAINED)
            .withTelevision(SpeakerStyle.SOUNDBAR)
            .withSconces(SconceStyle.LINEAR, Iron)
            .withVaseOnTheCabinets(Vase.of(VaseStyle.ROUND, VaseStems.BRANCHES), Porcelain, ON_THE_LEFT)
    }),
    MOODY_LIBRARY({
        painted(LibraryGreen, trim = LibraryGreen)
            .withBaseboard(Profile.COLONIAL, LibraryGreen)
            .withCrown(Profile.COLONIAL, LibraryGreen)
            .withCasing(Profile.COLONIAL, LibraryGreen)
            .withFireplace(WallFinish.LIMESTONE, MantelStyle.SURROUND, LibraryGreen)
            .withBookcasesBeside(LibraryGreen, ShelfContents.STYLED)
            .withArt(ArtPicture.LANDSCAPE, AgedGold)
            .withSconces(SconceStyle.SHADED, AgedGold)
            .withVaseOnTheMantel(Vase.of(VaseStyle.URN, VaseStems.OLIVE), Ink, ON_THE_LEFT)
    }),
    CLASSIC_COLONIAL({
        painted(DustyBlue, trim = WarmWhite)
            .copy(lowerWallColor = WarmWhite.color)
            .withBaseboard(Profile.COLONIAL, WarmWhite)
            .withCrown(Profile.COLONIAL, WarmWhite)
            .withCasing(Profile.COLONIAL, WarmWhite)
            .withMantel(MantelStyle.SURROUND, WarmWhite)
            .with(ChairRail.forWall(wall), WarmWhite)
            .with(PictureFrame.forWall(wall), WarmWhite)
            .withArt(ArtPicture.LANDSCAPE, AgedGold)
            .withSconces(SconceStyle.SHADED, AgedGold)
            .withVaseOnTheMantel(Vase.of(VaseStyle.URN), Porcelain, ON_THE_LEFT)
            .withVaseOnTheMantel(Vase.of(VaseStyle.URN), Porcelain, ON_THE_RIGHT)
    }),
    CRAFTSMAN({
        painted(Sage, trim = Wood.WALNUT)
            .withBaseboard(Profile.CRAFTSMAN, Wood.WALNUT)
            .withCasing(Profile.CRAFTSMAN, Wood.WALNUT)
            .withMantel(MantelStyle.SURROUND, Wood.WALNUT)
            .with(BoardAndBatten.forWall(wall).copy(top = wall.height.share(TWO_THIRDS)), Wood.WALNUT)
            .withPotteryOnTheRail(
                listOf(
                    Vase.of(VaseStyle.BOTTLE) to MossGlaze,
                    Vase.of(VaseStyle.ROUND) to Terracotta,
                    Vase.of(VaseStyle.URN) to Stoneware,
                ),
            ).withArt(ArtPicture.BOTANICAL, Wood.WALNUT, ArtArrangement.TRIO)
    }),
    WARM_MINIMAL({
        painted(Clay, trim = Clay)
            .copy(wallFinish = WallFinish.LIMEWASH)
            .withCasing(Profile.FLAT, Clay)
            .withFireplace(WallFinish.LIMESTONE, MantelStyle.BEAM, Wood.NATURAL_OAK)
            .withArt(ArtPicture.ABSTRACT, Wood.NATURAL_OAK)
            .withVaseOnTheMantel(Vase.of(VaseStyle.ROUND, VaseStems.PAMPAS), Porcelain, ON_THE_RIGHT)
            .withVaseOnTheMantel(Vase.of(VaseStyle.CYLINDER), Terracotta, ON_THE_LEFT)
    }),
    ENGLISH_COTTAGE({
        painted(Cream, trim = Sage)
            .copy(wallFinish = WallFinish.LEAVES)
            .withBaseboard(Profile.COLONIAL, Sage)
            .withCrown(Profile.COVE, Sage)
            .withCasing(Profile.COLONIAL, Sage)
            .withMantel(MantelStyle.SURROUND, Sage)
            .with(BeadBoard.forWall(wall).copy(top = wall.height.share(TWO_FIFTHS)), Sage)
            .withArt(ArtPicture.BOTANICAL, AgedGold, ArtArrangement.TRIO)
            .withSconces(SconceStyle.SHADED, AgedGold)
            .withVaseOnTheMantel(Vase.of(VaseStyle.URN, VaseStems.OLIVE), Porcelain, ON_THE_RIGHT)
    }),
    INDUSTRIAL_LOFT({
        painted(Charcoal, trim = Charcoal)
            .copy(wallFinish = WallFinish.RED_BRICK)
            .withBaseboard(Profile.FLAT, Charcoal)
            .withCasing(Profile.FLAT, Charcoal)
            .withMantel(MantelStyle.BEAM, Wood.WALNUT)
            .withLowCabinets(Wood.WALNUT)
            .withTelevision(SpeakerStyle.SOUNDBAR)
            .withSconces(SconceStyle.DOME, Iron)
            .withVaseOnTheCabinets(Vase.of(VaseStyle.CYLINDER), Ink, ON_THE_LEFT)
    }),
    COASTAL({
        painted(Seaglass, trim = WarmWhite)
            .copy(wallFinish = WallFinish.GRASSCLOTH)
            .withBaseboard(Profile.FLAT, WarmWhite)
            .withCrown(Profile.COVE, WarmWhite)
            .withCasing(Profile.CRAFTSMAN, WarmWhite)
            .withMantel(MantelStyle.SURROUND, WarmWhite)
            .with(BoardAndBatten.forWall(wall).copy(top = wall.height.share(TWO_FIFTHS)), WarmWhite)
            .withArt(ArtPicture.LANDSCAPE, Wood.NATURAL_OAK, ArtArrangement.PAIR)
            .withSconces(SconceStyle.GLOBE, Nickel)
            .withVaseOnTheMantel(Vase.of(VaseStyle.ROUND, VaseStems.PAMPAS), Porcelain, ON_THE_RIGHT)
    }),
    MODERN_FARMHOUSE({
        painted(WarmWhite, trim = WarmWhite)
            .withBaseboard(Profile.FLAT, WarmWhite)
            .withCasing(Profile.CRAFTSMAN, WarmWhite)
            .withFireplace(WallFinish.WHITEWASHED_BRICK, MantelStyle.BEAM, Wood.NATURAL_OAK)
            .with(Shiplap.forWall(wall), WarmWhite)
            .withArt(MirrorShape.ROUND, Iron)
            .withShelvesInLineWithTheMantel(Wood.NATURAL_OAK)
            .withVaseOnTheMantel(Vase.of(VaseStyle.URN, VaseStems.OLIVE), Porcelain, ON_THE_RIGHT)
            .withVasesOnTheShelves(
                Vase.of(VaseStyle.ROUND) to Terracotta,
                Vase.of(VaseStyle.BOTTLE) to Porcelain,
                Vase.of(VaseStyle.CYLINDER) to Porcelain,
                Vase.of(VaseStyle.ROUND) to Stoneware,
            )
    }),
    ;

    fun on(design: WallDesign): WallDesign = design.decorate()
}

private val WarmWhite = Finish.Painted(Rgb(0xF7F4EE))
private val Chalk = Finish.Painted(Rgb(0xEAE5DB))
private val Oatmeal = Finish.Painted(Rgb(0xE3DBCD))
private val Clay = Finish.Painted(Rgb(0xD3B9A3))
private val Cream = Finish.Painted(Rgb(0xEFE8D6))
private val Sage = Finish.Painted(Rgb(0x9DAA8E))
private val Seaglass = Finish.Painted(Rgb(0xB9C9CC))
private val DustyBlue = Finish.Painted(Rgb(0x8FA3B5))
private val Stormy = Finish.Painted(Rgb(0x4C5762))
private val LibraryGreen = Finish.Painted(Rgb(0x34463C))
private val Charcoal = Finish.Painted(Rgb(0x2B2B2C))
private val AgedGold = Finish.Painted(Rgb(0xB08D57))
private val Nickel = Finish.Painted(Rgb(0xB4B2AC))
private val Iron = Finish.Painted(Rgb(0x26262A), Sheen.SATIN)
private val Porcelain = Finish.Painted(Rgb(0xF0ECE3), Sheen.SATIN)
private val Stoneware = Finish.Painted(Rgb(0xC9BDA9), Sheen.SATIN)
private val Terracotta = Finish.Painted(Rgb(0xB5714F), Sheen.EGGSHELL)
private val MossGlaze = Finish.Painted(Rgb(0x5E6B4C))
private val Ink = Finish.Painted(Rgb(0x23282B), Sheen.SATIN)
private val FloorVase = Length.inches(18)
private const val TWO_THIRDS = 2.0 / 3
private const val TWO_FIFTHS = 0.4
