/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/CloudReachTest.kt
 * Where the clouds' motion is found: in a wide area around a close view, the view's own where it reaches as far.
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

import dev.nimbus.weather.ui.radar.CloudReach
import dev.nimbus.weather.ui.radar.FieldGeo
import dev.nimbus.weather.ui.radar.Flow
import dev.nimbus.weather.ui.radar.SatelliteCells
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudReachTest {
    private val close = CloudScene.CLOSE.let { SatelliteCells.areaFor(it[0], it[1], it[2], it[3]) }
    private val tenMinutes = 10 * 60_000L

    private fun FieldGeo.holds(g: FieldGeo) = minX <= g.minX && maxX >= g.maxX && minY <= g.minY && maxY >= g.maxY

    /** A view 45 km wide has its motion found in a picture of 128 pixels, some 640 km across, with the view inside. */
    @Test fun aCloseViewHasItsMotionFoundInAWideAreaAroundIt() {
        val wide = CloudReach.area(close)
        assertNotSame(close, wide)
        assertEquals(CloudReach.SIDE, wide.w)
        assertEquals(CloudReach.SIDE, wide.h)
        assertEquals(640.0, wide.w * wide.pxKm, 10.0)
        assertTrue(wide.holds(close))
        assertTrue("the view near the middle", Math.abs((wide.minX + wide.maxX) / 2 - (close.minX + close.maxX) / 2) <= CloudReach.SNAP * wide.pxM / 2)
    }

    /** The view the radar opens with, some 210 km wide, is narrower than the wide area too. */
    @Test fun theOpeningViewHasItsMotionFoundAroundItToo() {
        val opening = SatelliteCells.areaFor(51.2, 53.9, 8.2, 11.3)
        assertTrue("${opening.w * opening.pxKm} km", opening.w * opening.pxKm in 250.0..320.0)
        assertTrue(CloudReach.area(opening).holds(opening))
        assertNotSame(opening, CloudReach.area(opening))
    }

    /** A view of half a continent reaches farther than the wide area: its own pictures serve. */
    @Test fun aViewThatReachesAsFarServesItself() {
        val far = SatelliteCells.areaFor(44.0, 58.0, 0.0, 20.0)
        assertSame(far, CloudReach.area(far))
    }

    /** Moved by a few kilometres the view keeps its wide area, and so the wide pictures loaded for it. */
    @Test fun aViewMovedALittleKeepsItsWideArea() {
        val moved = CloudScene.CLOSE.let { SatelliteCells.areaFor(it[0] + 0.02, it[1] + 0.02, it[2] + 0.03, it[3] + 0.03) }
        val a = CloudReach.area(close)
        val b = CloudReach.area(moved)
        assertEquals(a.minX, b.minX, 0.0)
        assertEquals(a.maxY, b.maxY, 0.0)
    }

    /** A view narrow and very long lies inside its wide area all the same: the wide picture's pixels are coarser then. */
    @Test fun aLongViewLiesInsideItsWideArea() {
        val long = FieldGeo(1_000_000.0, 6_000_000.0, 1_600_000.0, 7_400_000.0, 439, 1024)
        val wide = CloudReach.area(long)
        assertNotSame(long, wide)
        assertTrue("pixels of ${wide.pxM} m", wide.pxM > CloudReach.PX_M)
        assertTrue(wide.maxY - wide.minY >= long.maxY - long.minY)
    }

    /** The two pictures a motion is measured between lie 10 minutes apart, also for a pair half an hour long. */
    @Test fun theMotionIsMeasuredTenMinutesApart() {
        assertEquals(tenMinutes, CloudReach.gap(30 * 60_000L))
        assertEquals(tenMinutes, CloudReach.gap(tenMinutes))
        assertEquals(5 * 60_000L, CloudReach.gap(5 * 60_000L))
    }

    /** Clouds of 260 km/h are within reach: 43 km in 10 minutes, nearly 9 pixels of the wide picture. */
    @Test fun cloudsOf260KmhAreWithinReach() {
        assertEquals(260.0, CloudReach.MAX_KMH, 0.0)
        assertEquals(43.3 / CloudReach.area(close).pxKm, CloudReach.maxShift(CloudReach.area(close), tenMinutes).toDouble(), 0.1)
    }

    /** A motion found in the wide picture is the same on the ground in the view's pixels, at the place it was found. */
    @Test fun aMotionFoundAroundTheViewIsTheSameOnTheGroundInTheView() {
        val wide = CloudReach.area(close)
        // the wide picture's west half drifts east, its east half south: 2 pixels each
        val lattice = Flow(2, 2, 32f, 32f, 64f, floatArrayOf(2f, 0f, 2f, 0f), floatArrayOf(0f, 2f, 0f, 2f))
        val by = 2
        val seen = CloudReach.seen(lattice, wide, close, by)
        val at = FloatArray(2)
        // the view's middle, in its own coarse pixels and in the wide picture's
        seen.at(close.w / by / 2f, close.h / by / 2f, at)
        val there = FloatArray(2)
        lattice.at(((close.minX + close.maxX) / 2 - wide.minX).toFloat() / wide.pxM.toFloat() - 0.5f, (wide.maxY - (close.minY + close.maxY) / 2).toFloat() / wide.pxM.toFloat() - 0.5f, there)
        val km = close.pxKm * by
        assertEquals(there[0] * wide.pxKm, at[0] * km, 0.05)
        assertEquals(there[1] * wide.pxKm, at[1] * km, 0.05)
        assertTrue("east ${there[0]}, south ${there[1]}", there[0] > 0f && there[1] > 0f)
    }
}
