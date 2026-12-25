package io.github.jacobpeterson.trimlab.model.style

import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle

enum class WallStyle(
    private val decorate: WallDesign.() -> WallDesign,
) {
    MODERN_FARMHOUSE({
        painted(WarmWhite, trim = WarmWhite)
            .withBaseboard(Profile.FLAT, WarmWhite)
            .withCasing(Profile.CRAFTSMAN, WarmWhite)
            .withFireplace(WallFinish.WHITEWASHED_BRICK, MantelStyle.BEAM, Wood.NATURAL_OAK)
            .with(Shiplap.forWall(wall), WarmWhite)
            .withShelvesInLineWithTheMantel(Wood.NATURAL_OAK)
    }),
    PARISIAN({
        painted(Chalk, trim = Chalk)
            .withBaseboard(Profile.COLONIAL, Chalk, Scale.GRAND)
            .withCrown(Profile.COVE, Chalk, Scale.GRAND)
            .withCasing(Profile.COLONIAL, Chalk)
            .withMantel(MantelStyle.SURROUND, Chalk)
            .withTallOverShortFrames(Chalk)
    }),
    JAPANDI({
        painted(Oatmeal, trim = Oatmeal)
            .withCasing(Profile.FLAT, Wood.NATURAL_OAK)
            .withMantel(MantelStyle.BEAM, Wood.BLACK_STAINED)
            .with(Slats.forWall(wall), Wood.NATURAL_OAK)
            .withLowCabinets(Wood.BLACK_STAINED)
            .withTelevision(SpeakerStyle.SOUNDBAR)
    }),
    MOODY_LIBRARY({
        painted(LibraryGreen, trim = LibraryGreen)
            .withBaseboard(Profile.COLONIAL, LibraryGreen)
            .withCrown(Profile.COLONIAL, LibraryGreen)
            .withCasing(Profile.COLONIAL, LibraryGreen)
            .withFireplace(WallFinish.LIMESTONE, MantelStyle.SURROUND, LibraryGreen)
            .withBookcasesBeside(LibraryGreen)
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
    }),
    CRAFTSMAN({
        painted(Sage, trim = Wood.WALNUT)
            .withBaseboard(Profile.CRAFTSMAN, Wood.WALNUT)
            .withCasing(Profile.CRAFTSMAN, Wood.WALNUT)
            .withMantel(MantelStyle.SURROUND, Wood.WALNUT)
            .with(BoardAndBatten.forWall(wall).copy(top = wall.height.share(TWO_THIRDS)), Wood.WALNUT)
    }),
    WARM_MINIMAL({
        painted(Clay, trim = Clay)
            .copy(wallFinish = WallFinish.LIMEWASH)
            .withCasing(Profile.FLAT, Clay)
            .withFireplace(WallFinish.LIMESTONE, MantelStyle.BEAM, Wood.NATURAL_OAK)
    }),
    ENGLISH_COTTAGE({
        painted(Cream, trim = Sage)
            .copy(wallFinish = WallFinish.LEAVES)
            .withBaseboard(Profile.COLONIAL, Sage)
            .withCrown(Profile.COVE, Sage)
            .withCasing(Profile.COLONIAL, Sage)
            .withMantel(MantelStyle.SURROUND, Sage)
            .with(BeadBoard.forWall(wall).copy(top = wall.height.share(TWO_FIFTHS)), Sage)
    }),
    INDUSTRIAL_LOFT({
        painted(Charcoal, trim = Charcoal)
            .copy(wallFinish = WallFinish.RED_BRICK)
            .withBaseboard(Profile.FLAT, Charcoal)
            .withCasing(Profile.FLAT, Charcoal)
            .withMantel(MantelStyle.BEAM, Wood.WALNUT)
            .withTelevision(SpeakerStyle.TOWERS, Wood.WALNUT)
    }),
    COASTAL({
        painted(Seaglass, trim = WarmWhite)
            .copy(wallFinish = WallFinish.GRASSCLOTH)
            .withBaseboard(Profile.FLAT, WarmWhite)
            .withCrown(Profile.COVE, WarmWhite)
            .withCasing(Profile.CRAFTSMAN, WarmWhite)
            .withMantel(MantelStyle.SURROUND, WarmWhite)
            .with(BoardAndBatten.forWall(wall).copy(top = wall.height.share(THREE_FIFTHS)), WarmWhite)
    }),
    COLOR_DRENCHED({
        painted(Stormy, trim = Stormy)
            .withBaseboard(Profile.FLAT, Stormy)
            .withCasing(Profile.FLAT, Stormy)
            .withMantel(MantelStyle.SURROUND, Stormy)
            .with(GridPanel.forWall(wall), Stormy)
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
private const val TWO_THIRDS = 2.0 / 3
private const val TWO_FIFTHS = 0.4
private const val THREE_FIFTHS = 0.6
