/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/CloudWideTest.kt
 * The clouds' motion from real pictures: around a close view of 7 Dec 2026, and in the storm of 24 Jan 2025.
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
import dev.nimbus.weather.ui.radar.CloudLight
import dev.nimbus.weather.ui.radar.CloudMotion
import dev.nimbus.weather.ui.radar.CloudReach
import dev.nimbus.weather.ui.radar.CloudTrust
import dev.nimbus.weather.ui.radar.Drift
import dev.nimbus.weather.ui.radar.FieldGeo
import dev.nimbus.weather.ui.radar.Flow
import dev.nimbus.weather.ui.radar.MotionChoice
import dev.nimbus.weather.ui.radar.SatelliteCells
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.atan2
import kotlin.math.hypot

class CloudWideTest {
    private val halfHour = 30 * 60_000L
    private val tenMinutes = 10 * 60_000L
    /** The close view, the wide area around it, and the view's pictures as coarse as they are moved. */
    private val g = CloudScene.CLOSE.let { SatelliteCells.areaFor(it[0], it[1], it[2], it[3]) }
    private val wide = CloudReach.area(g)
    private val by = CloudBetween.coarser(g.w, g.h, MotionChoice().budget)
    private val w = CloudBetween.side(g.w, by)
    private val h = CloudBetween.side(g.h, by)
    private val storm = CloudScene.STORM.let { FieldGeo(it[0], it[1], it[2], it[3], CloudScene.WIDE, CloudScene.WIDE) }

    private fun close(hhmm: String) = CloudScene.coarser(CloudScene.close(hhmm).also { SatelliteCells.smooth(it, g) }, g.w, by)
    private fun Flow.moves() = u.any { it != 0f } || v.any { it != 0f }
    /** The speeds (km/h) of the nodes that move, a pixel being [pxKm] wide and the motion taking [minutes]. */
    private fun Flow.speeds(pxKm: Double, minutes: Int) = u.indices.filter { u[it] != 0f || v[it] != 0f }.map { hypot(u[it], v[it]) * pxKm * 60 / minutes }

    /** The wide pictures of 07:00 and 07:10 UTC, and what they show carried over half an hour. */
    private val around = CloudMotion.foundUpTo(CloudScene.wide("0700"), CloudScene.wide("0710"), wide.w, wide.h, CloudReach.maxShift(wide, tenMinutes))

    /** In half an hour the clouds cross more than half of a view 45 km wide: its own two pictures tell no motion. */
    @Test fun aCloseViewsOwnPicturesTellNoMotion() {
        val own = CloudMotion.foundUpTo(close("0700"), close("0730"), w, h, CloudReach.maxShift(g, halfHour) / by)
        assertFalse("agreed ${own.agreed} of ${own.blocks} blocks", CloudTrust().motion("0700", "0730", own, halfHour).moves())
    }

    /** In the wide pictures 10 minutes apart nearly all blocks find the same stream: south-south-east at 50 to 90 km/h over the view. */
    @Test fun aroundTheViewTheStreamIsFound() {
        assertTrue("agreed ${around.agreed} of ${around.blocks} blocks", around.agreed >= 0.9f && around.blocks >= 100)
        val at = FloatArray(2)
        CloudReach.seen(around.flow, wide, g, by).at(w / 2f, h / 2f, at)
        val kmh = hypot(at[0], at[1]) * g.pxKm * by * 6
        val heading = (Math.toDegrees(atan2(at[0].toDouble(), -at[1].toDouble())) + 360) % 360
        assertTrue("$kmh km/h", kmh in 50.0..90.0)
        assertTrue("heading $heading", heading in 135.0..180.0)
    }

    /** Moved by that motion, the view's picture of 07:10 lies closer to the service's own of 07:10 than the two blended. */
    @Test fun movedByTheMotionAroundItThePictureBetweenIsCloserToTheTrueOne() {
        val a = close("0700")
        val b = close("0730")
        val light = CloudLight(a, b, w, h, CloudLight.window(g.pxKm * by))
        val flow = CloudReach.seen(around.flow.scaled(3f), wide, g, by)
        val moved = IntArray(w * h).also { CloudBetween.picture(a, b, Drift(w, h, flow, light), 1 / 3f, it) }
        val blended = IntArray(w * h).also { CloudBetween.picture(a, b, Drift(w, h, Flow.still(), light), 1 / 3f, it) }
        val truth = close("0710")
        val off = CloudScene.apart(moved, truth)
        val offBlended = CloudScene.apart(blended, truth)
        assertTrue("moved $off, blended $offBlended", off < 0.9 * offBlended)
    }

    /** The storm of 24 January 2025 over Ireland: 10 minutes apart the clouds are found at their speed, the fastest beyond 200 km/h. */
    @Test fun inAStormTheCloudsAreFoundAtTheirSpeed() {
        val found = CloudMotion.foundUpTo(CloudScene.storm("1000"), CloudScene.storm("1010"), storm.w, storm.h, CloudReach.maxShift(storm, tenMinutes))
        val speeds = found.flow.speeds(storm.pxKm, 10)
        assertTrue("agreed ${found.agreed}", found.agreed >= 0.8f)
        assertTrue("mean ${speeds.average()} km/h", speeds.average() in 120.0..180.0)
        assertTrue("fastest ${speeds.max()} km/h", speeds.max() in 200.0..300.0)
    }

    /** Half an hour apart the same storm comes out too slow: the clouds have changed and gone too far to be found again. */
    @Test fun halfAnHourApartTheStormComesOutTooSlow() {
        val short = CloudMotion.foundUpTo(CloudScene.storm("1000"), CloudScene.storm("1010"), storm.w, storm.h, CloudReach.maxShift(storm, tenMinutes))
        val long = CloudMotion.foundUpTo(CloudScene.storm("1000"), CloudScene.storm("1030"), storm.w, storm.h, CloudReach.maxShift(storm, halfHour))
        val fast = short.flow.speeds(storm.pxKm, 10)
        val slow = long.flow.speeds(storm.pxKm, 30)
        assertTrue("mean ${slow.average()} against ${fast.average()} km/h", slow.average() < 0.85 * fast.average())
        assertTrue("fastest ${slow.max()} against ${fast.max()} km/h", slow.max() < 0.75 * fast.max())
    }
}
