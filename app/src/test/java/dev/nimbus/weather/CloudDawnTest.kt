/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/CloudDawnTest.kt
 * Tests of the clouds' motion while the light of the day changes: dawn is not taken for a motion.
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

import dev.nimbus.weather.ui.radar.CloudBetween
import dev.nimbus.weather.ui.radar.CloudMotion
import dev.nimbus.weather.ui.radar.Drift
import dev.nimbus.weather.ui.radar.Flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class CloudDawnTest {
    private val dx = 12f
    private val dy = -6f
    private val scene = CloudScene(256, 256)

    /**
     * The light of a dawn whose edge lies [at] pixels along the picture's diagonal: night up to
     * there, full day 100 pixels on. The sun rises in the south-east, the edge runs north-west.
     */
    private fun dawn(at: Float): (Int, Int) -> Float = { x, y ->
        val s = (((x + y) / 1.414f - at) / 100f).coerceIn(0f, 1f)
        0.45f + 0.55f * s * s * (3 - 2 * s)
    }

    /** The clouds drift one way while the edge of the daylight crosses the picture the other way: found is the clouds' motion. */
    @Test fun theEdgeOfTheDaylightIsNotTakenForAMotion() {
        val a = scene.picture(0f, 0f, light = dawn(180f))
        val b = scene.picture(dx, dy, light = dawn(120f))
        val flow = CloudMotion.motion(a, b, 256, 256, 30f)
        val at = FloatArray(2)
        for (y in 48..208 step 40) for (x in 48..208 step 40) {
            flow.at(x.toFloat(), y.toFloat(), at)
            assertEquals("u at $x, $y", dx, at[0], 2f)
            assertEquals("v at $x, $y", dy, at[1], 2f)
        }
    }

    /** No cloud at all, only the daylight coming: nothing moves. */
    @Test fun theDaylightAloneMovesNothing() {
        val a = scene.picture(0f, 0f, clouds = false, light = dawn(180f))
        val b = scene.picture(0f, 0f, clouds = false, light = dawn(120f))
        val flow = CloudMotion.motion(a, b, 256, 256, 30f)
        assertTrue("u ${flow.u.toList()}, v ${flow.v.toList()}", flow.u.all { abs(it) < 0.5f } && flow.v.all { abs(it) < 0.5f })
    }

    /** Clouds in the west of a wide picture only: they move, and far from them nothing does. */
    @Test fun farFromTheCloudsThatMoveNothingMoves() {
        val wide = CloudScene(384, 192)
        val flow = CloudMotion.motion(wide.picture(0f, 0f, until = 128), wide.picture(dx, dy, until = 128), 384, 192, 30f)
        val at = FloatArray(2)
        flow.at(60f, 96f, at)
        assertEquals(dx, at[0], 1.5f)
        assertEquals(dy, at[1], 1.5f)
        flow.at(340f, 96f, at)
        assertEquals(0f, at[0], 0.05f)
        assertEquals(0f, at[1], 0.05f)
    }

    private val side = CloudScene.MORNING_SIDE
    /** The fastest clouds looked for move this many pixels in half an hour. */
    private val reach = (150 * 0.5 / CloudScene.MORNING_KM).toFloat()

    /** The mean motion in km/h, east and south. */
    private fun kmh(flow: Flow) = Pair(flow.u.average() * CloudScene.MORNING_KM * 2, flow.v.average() * CloudScene.MORNING_KM * 2)

    /**
     * The morning of 6 December 2026 over Hannover: the clouds drift south-east at some 50 km/h
     * all morning. Across the sunrise - the pictures of 08:00 and 08:30 UTC - they do so too, and
     * are not taken to race north-west with the edge of the daylight.
     */
    @Test fun acrossTheSunriseTheCloudsKeepTheirWay() {
        val (east, south) = kmh(CloudMotion.motion(CloudScene.morning("0800"), CloudScene.morning("0830"), side, side, reach))
        assertTrue("east $east, south $south km/h", east > 0 && south > 0 && hypot(east, south) in 20.0..90.0)
    }

    /** The picture a third of the way from 08:00 to 08:30 UTC is closer to the service's own of 08:10 than the two blended. */
    @Test fun acrossTheSunriseThePictureBetweenBeatsTheBlend() {
        val a = CloudScene.morning("0800")
        val b = CloudScene.morning("0830")
        val truth = CloudScene.morning("0810")
        fun between(flow: Flow) = IntArray(side * side).also { CloudBetween.picture(a, b, Drift(side, side, flow), 1f / 3, it) }
        val moved = CloudScene.apart(between(CloudMotion.motion(a, b, side, side, reach)), truth)
        val blended = CloudScene.apart(between(Flow.still()), truth)
        assertTrue("moved $moved, blended $blended", moved < blended)
    }
}
