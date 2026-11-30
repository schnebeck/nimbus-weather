/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/SatelliteCellsTest.kt
 * The satellite picture close in: no finer than its cells give, and without their boxes.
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

package dev.nimbus.weather

import dev.nimbus.weather.ui.radar.BoxSmooth
import dev.nimbus.weather.ui.radar.FieldGeo
import dev.nimbus.weather.ui.radar.SatelliteCells
import dev.nimbus.weather.ui.radar.SatelliteLayer
import dev.nimbus.weather.ui.radar.Spans
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor

class SatelliteCellsTest {
    private fun grey(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    private fun IntArray.value(i: Int) = this[i] and 0xFF

    /** The picture of [g] as the service draws it close in: every cell of the grid of degrees a box, its value from [cell]. */
    private fun boxes(g: FieldGeo, cell: (col: Int, row: Int) -> Int) = IntArray(g.w * g.h) { i ->
        val lon = g.lon(g.mx((i % g.w).toDouble()))
        val lat = g.lat(g.my((i / g.w).toDouble()))
        grey(cell(floor(lon / SatelliteCells.STEP_DEG).toInt(), floor(lat / SatelliteCells.STEP_DEG).toInt()))
    }

    private fun largestStep(px: IntArray, w: Int, h: Int): Int {
        var most = 0
        for (y in 0 until h) for (x in 0 until w) {
            if (x > 0) most = maxOf(most, abs(px.value(y * w + x) - px.value(y * w + x - 1)))
            if (y > 0) most = maxOf(most, abs(px.value(y * w + x) - px.value((y - 1) * w + x)))
        }
        return most
    }

    @Test fun aPictureOfOneColourStays() {
        val px = IntArray(40 * 30) { 0xFF336699.toInt() }
        BoxSmooth.across(px, 40, 30, Spans(40) { 6.5f })
        BoxSmooth.down(px, 40, 30, Spans(30) { 9.25f })
        assertTrue(px.all { it == 0xFF336699.toInt() })
    }

    /** Averaged over a box's width, boxes become their values weighed between the boxes' middles. */
    @Test fun boxesBecomeTheirValuesWeighedBetweenTheirMiddles() {
        val box = 8
        val values = intArrayOf(40, 40, 200, 90, 90, 250, 10, 120, 120, 60)
        val w = values.size * box
        val px = IntArray(w * 2) { grey(values[it % w / box]) }
        BoxSmooth.across(px, w, 2, Spans(w) { box.toFloat() })
        for (x in box until w - box) {
            val between = (x + 0.5 - box / 2.0) / box
            val left = floor(between).toInt()
            val expected = values[left] + (values[left + 1] - values[left]) * (between - left)
            assertEquals("pixel $x", expected, px.value(x).toDouble(), 1.0)
            assertEquals(px.value(x), px.value(w + x))
        }
    }

    /**
     * Close in the service draws each cell as a box: neighbouring pixels jump by the whole
     * difference of two cells. Smoothed, no step is left - the picture changes by a quarter of that
     * a pixel at most (4 pixels a cell) - and it keeps its brightness.
     */
    @Test fun noBoxIsLeftInThePicture() {
        val g = SatelliteCells.areaFor(52.2, 52.6, 9.4, 10.1)
        val px = boxes(g) { col, row -> if ((col + row) % 2 == 0) 60 else 180 }
        assertEquals(120, largestStep(px, g.w, g.h))
        val before = px.sumOf { it and 0xFF }.toDouble() / px.size
        SatelliteCells.smooth(px, g)
        assertTrue("largest step ${largestStep(px, g.w, g.h)}", largestStep(px, g.w, g.h) <= 120 / SatelliteCells.PER_CELL + 2)
        assertEquals(before, px.sumOf { it and 0xFF }.toDouble() / px.size, 2.0)
    }

    /** In the map's projection a cell grows taller towards the pole: the smoothing follows it row by row. */
    @Test fun towardsTheNorthTheSmoothingReachesFarther() {
        val px = SatelliteCells.WIDTH_M / SatelliteCells.PER_CELL
        val h = ((FieldGeo.mercY(60.0) - FieldGeo.mercY(45.0)) / px).toInt()
        val g = FieldGeo(0.0, FieldGeo.mercY(60.0) - h * px, 8 * px, FieldGeo.mercY(60.0), 8, h)
        val picture = IntArray(g.w * g.h) { i -> grey(if (g.lat(g.my((i / g.w).toDouble())) in 46.0..59.0) 255 else 0) }
        SatelliteCells.smooth(picture, g)
        val rows = (0 until h).filter { picture.value(it * g.w) in 1..254 }
        val north = rows.count { g.lat(g.my(it.toDouble())) > 52.0 }
        val south = rows.count { g.lat(g.my(it.toDouble())) < 52.0 }
        assertEquals(cos(Math.toRadians(46.0)) / cos(Math.toRadians(59.0)), north.toDouble() / south, 0.1)
    }

    /** Close in a picture has 4 pixels a cell and no more: a small picture; far out its longer side has 1024. */
    @Test fun aPictureIsNoFinerThanTheCellsGive() {
        val close = SatelliteCells.areaFor(52.2, 52.6, 9.4, 10.1)
        assertEquals(SatelliteCells.WIDTH_M / SatelliteCells.PER_CELL, close.pxM, 1e-6)
        assertTrue("${close.w} x ${close.h}", maxOf(close.w, close.h) < 400)
        val url = SatelliteLayer.url(close, 0L)
        assertTrue(url, "width=${close.w}&height=${close.h}" in url)
        val far = SatelliteCells.areaFor(40.0, 60.0, -5.0, 25.0)
        assertTrue("${far.w} x ${far.h}", maxOf(far.w, far.h) in 1024..1025)
        assertTrue(far.pxM > SatelliteCells.WIDTH_M)
    }

    /**
     * A view zoomed far into a wide picture gets a picture of its own (the wide one would show
     * coarser than the cells are); moved a little inside its picture, or zoomed in where the
     * picture already has the cells' resolution, it keeps the picture.
     */
    @Test fun zoomedInThePictureIsRenewed() {
        val layer = SatelliteLayer(CoroutineScope(Dispatchers.Unconfined), OkHttpClient())
        layer.setView(47.0, 55.0, 5.0, 15.5)
        val wide = layer.area!!
        layer.setView(49.0, 54.0, 7.0, 13.0)
        assertSame("a little closer: the picture stays", wide, layer.area)
        layer.setView(52.2, 52.6, 9.4, 10.1)
        val close = layer.area!!
        assertNotSame(wide, close)
        assertTrue(close.pxM < wide.pxM / 2)
        layer.setView(52.22, 52.58, 9.45, 10.12)
        assertSame("moved inside the picture", close, layer.area)
        layer.setView(52.35, 52.45, 9.7, 9.85)
        assertSame("closer than the cells give", close, layer.area)
        layer.setView(47.0, 55.0, 5.0, 15.5)
        assertNotSame("out again", close, layer.area)
    }
}
