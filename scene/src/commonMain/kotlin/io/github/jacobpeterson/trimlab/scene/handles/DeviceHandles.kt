package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.DeviceSpec
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point

internal fun Layout.deviceHandles(grid: Precision): List<Handle> {
    val devices =
        pieces.mapNotNull { piece -> (piece.layer.spec as? DeviceSpec)?.let { piece.layer.id to it } }.distinct()
    return devices.flatMap { (layer, device) ->
        val others = devices.filter { it.first != layer }.map { it.second }
        listOfNotNull(
            slide(layer, device, others, grid),
            rise(layer, device, others, grid).takeUnless { device.standsOnFloor },
            widen(layer, device, grid),
        ).map { it.withMagnetsInRange() }
    }
}

private val DeviceSpec.gripX: Length
    get() = if (this is Speakers && isPair) left + speakerWidth / 2 else centre

private fun Layout.slide(
    layer: LayerId,
    device: DeviceSpec,
    others: List<DeviceSpec>,
    grid: Precision,
): Handle {
    val half = device.width / 2
    val offset = device.centre - device.gripX
    val cabinets = pieces.mapNotNull { it.layer.spec as? BuiltIn }.distinct()
    val centres =
        openings.map { it.left + it.width / 2 } + others.map { it.centre } + cabinets.map { it.left + it.width / 2 }
    return Handle(
        id = HandleId.DevicePosition(layer),
        axis = Axis.HORIZONTAL,
        at = Point(device.gripX, device.middle),
        value = device.gripX,
        range = half - offset..maxOf(half, bounds.width - half) - offset,
        rules =
            SnapRules(
                grid,
                listOf(Guide.FromGeometry(Geometry.CENTRED, bounds.width / 2 - offset)) +
                    centres.map { Guide.FromGeometry(Geometry.IN_LINE, it - offset) },
            ),
        span = device.bottom..device.top,
        crossing = HandleId.DeviceHeight(layer).takeUnless { device.standsOnFloor },
    )
}

private fun Layout.rise(
    layer: LayerId,
    device: DeviceSpec,
    others: List<DeviceSpec>,
    grid: Precision,
): Handle {
    val eyeLevel =
        listOf(Guide.FromGeometry(Geometry.EYE_LEVEL, Television.EyeLevel - device.height / 2))
            .filter { device is Television }
    val neighbours = others.map { it.middle - device.height / 2 }
    return Handle(
        id = HandleId.DeviceHeight(layer),
        axis = Axis.VERTICAL,
        at = Point(device.gripX, device.bottom),
        value = device.bottom,
        range = Length.Zero..maxOf(Length.Zero, bounds.height - device.height),
        rules = SnapRules(grid, eyeLevel + neighbours.map { Guide.FromGeometry(Geometry.IN_LINE, it) }),
        span = device.left..device.right,
        gripped = false,
    )
}

private fun Layout.widen(
    layer: LayerId,
    device: DeviceSpec,
    grid: Precision,
): Handle {
    val centre = device.centre
    val room = minOf(centre, bounds.width - centre) * 2
    val widest = minOf(room, device.mostWidth(bounds.height - device.bottom) ?: room)
    val narrowest = centre + device.leastWidth / 2
    val stock =
        if (device is Television) {
            Television.StockScreens.sizes.map {
                Guide.FromStandard(Television.StockScreens, centre + device.withScreen(it).width / 2)
            }
        } else {
            emptyList()
        }
    return Handle(
        id = HandleId.DeviceWidth(layer),
        axis = Axis.HORIZONTAL,
        at = Point(device.right, device.middle),
        value = device.right,
        range = narrowest..maxOf(narrowest, centre + widest / 2),
        rules = SnapRules(grid, stock),
        span = device.bottom..device.top,
    )
}
