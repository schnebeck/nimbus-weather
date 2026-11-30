/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/SatelliteCells.kt
 * The cells of the satellite picture: how fine a picture is asked for, and its boxes smoothed away.
 *
 *   Copyright (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
 *   Produced by Thorsten Schnebeck - the idea, the decisions, the testing.
 *   Written by Anthropic Claude Fable 5.2 - AI generated content.
 *
 *   Free software under the GNU General Public License, version 3 or later.
 *   There is no warranty, to the extent permitted by law. The full text is in
 *   LICENSES/GPL-3.0-or-later.txt.
 *
 * SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
 * SPDX-FileContributor: Anthropic Claude Fable 5.2 (AI generated content)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package dev.nimbus.weather.ui.radar

import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sinh

/**
 * EUMETSAT's service keeps the satellite picture on a grid of degrees, [STEP_DEG] a cell (measured
 * in its pictures of 30 Nov 2026, by day and by night, from the equator to 60 degrees north:
 * 0.01425 both ways, about 1.6 km north-south and, at 52 degrees north, 1 km east-west). A
 * picture finer than that shows every cell as a box of one colour. With 3 pixels a cell or more
 * the service gives the cells' own values; with fewer it gives a blurred picture.
 *
 * So a picture is asked for with [PER_CELL] pixels a cell at most - closer in there is nothing
 * more to see, and it is a fraction of the bytes - and its boxes are smoothed away here
 * ([smooth]); the map enlarges the smooth picture.
 */
internal object SatelliteCells {
    const val STEP_DEG = 0.01425
    /** A cell's width in the map's projection (m): the same at every latitude. */
    val WIDTH_M = FieldGeo.R * Math.toRadians(STEP_DEG)
    /** Pixels per cell a picture has at most. */
    const val PER_CELL = 4
    /** A picture is kept while its pixels are at most this much coarser than the view's own picture would have. */
    private const val COARSER = 2.0
    /** Longest side of a picture, in pixels (the map scales it). */
    const val MAX_SIDE = 1024

    /** The picture area for a view: its bounds with a margin, [MAX_SIDE] pixels at most and never finer than [PER_CELL] pixels a cell. */
    fun areaFor(south: Double, north: Double, west: Double, east: Double): FieldGeo {
        val middle = Math.toDegrees(atan(sinh((FieldGeo.mercY(south) + FieldGeo.mercY(north)) / 2 / FieldGeo.R)))
        val finestKm = WIDTH_M / PER_CELL / 1000.0 * cos(Math.toRadians(middle))
        return FieldGeo.forView(south, north, west, east, maxSide = MAX_SIDE, minPxKm = finestKm)
    }

    /**
     * The picture area to show the view with: [current] while the view lies inside it and it is
     * fine enough for the view, else the view's own ([areaFor]) - also for a view zoomed far into
     * a wide picture, which would show it coarser than the cells are.
     */
    fun area(current: FieldGeo?, south: Double, north: Double, west: Double, east: Double): FieldGeo {
        val own = areaFor(south, north, west, east)
        val g = current ?: return own
        val inside = FieldGeo.R * Math.toRadians(west) >= g.minX && FieldGeo.R * Math.toRadians(east) <= g.maxX &&
            FieldGeo.mercY(south) >= g.minY && FieldGeo.mercY(north) <= g.maxY
        return if (inside && g.pxM <= own.pxM * COARSER) g else own
    }

    /**
     * Smooths the boxes out of the picture [pixels] (ARGB, row by row) of the area [g]: across by a
     * cell's width, down by a cell's height at each row's latitude (in the map's projection a cell
     * grows taller towards the pole), each twice ([BoxSmooth]). A direction in which the cells are
     * no larger than a pixel is left as it is.
     */
    fun smooth(pixels: IntArray, g: FieldGeo) {
        val width = (WIDTH_M / g.pxM).toFloat()
        val heights = FloatArray(g.h) { y -> (width / cos(Math.toRadians(g.lat(g.my(y.toDouble()))))).toFloat() }
        if (width > 1f) {
            val spans = Spans(g.w) { width }
            repeat(PASSES) { BoxSmooth.across(pixels, g.w, g.h, spans) }
        }
        if (heights.any { it > 1f }) {
            val spans = Spans(g.h) { heights[it] }
            repeat(PASSES) { BoxSmooth.down(pixels, g.w, g.h, spans) }
        }
    }

    private const val PASSES = 2
}
