/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/CloudNightTest.kt
 * The clouds' stream through a night, pair after pair: none of them stops it.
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

import dev.nimbus.weather.ui.radar.CloudMotion
import dev.nimbus.weather.ui.radar.CloudTrust
import dev.nimbus.weather.ui.radar.Flow
import dev.nimbus.weather.ui.radar.Found
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The night of 6 December 2026 over Hannover, half an hour from picture to picture. The clouds
 * drift east-south-east all night; at night the pictures show them faintly, and a pair's blocks
 * agree on little.
 */
class CloudNightTest {
    private val halfHour = 30 * 60_000L
    private val times = listOf("0130", "0200", "0230", "0300", "0330", "0400")
    /** The fastest clouds looked for move this many pixels in half an hour. */
    private val reach = (150 * 0.5 / CloudScene.NIGHT_KM).toFloat()
    private val found: List<Found> = times.zipWithNext { from, to ->
        CloudMotion.found(CloudScene.night(from), CloudScene.night(to), CloudScene.NIGHT_W, CloudScene.NIGHT_H, reach)
    }

    private fun Flow.moves() = u.any { it != 0f } || v.any { it != 0f }
    private fun Flow.goesEastSouthEast() = u.average() > 0 && v.average() > 0

    /** The pairs from the picture [first] on, in their order: what each is moved by. */
    private fun shown(trust: CloudTrust, first: Int = 0) = (first until found.size).map { trust.motion(times[it], times[it + 1], found[it], halfHour) }

    /** From the first pair that moves on, every pair moves, and all the same way: the stream does not stop for a pair. */
    @Test fun theStreamOfTheNightDoesNotStop() {
        val shown = shown(CloudTrust())
        val moving = shown.dropWhile { !it.moves() }
        assertTrue("moving from pair ${shown.size - moving.size} on", moving.size >= 4)
        for ((i, flow) in moving.withIndex()) assertTrue("pair $i of the moving: east ${flow.u.average()}, south ${flow.v.average()}", flow.moves() && flow.goesEastSouthEast())
    }

    /** The pair from 03:00 UTC, whose own blocks agree on next to nothing, goes on along the way of the pair before it. */
    @Test fun aPairThatAgreesOnLittleGoesOnAlongTheWay() {
        val shown = shown(CloudTrust())
        assertTrue("agreed ${found[3].agreed}", found[3].agreed > 0f && found[3].agreed < CloudTrust.MAJORITY)
        assertNotSame(found[3].flow, shown[3])
        assertSame(shown[2], shown[3])
    }

    /** A row does not start from rest: the pair from 02:00 UTC stands still by itself, and goes with the clouds when the pair before it was found first. */
    @Test fun withThePairBeforeFoundFirstTheRowStartsMoving() {
        assertFalse(shown(CloudTrust(), first = 1).first().moves())
        val trust = CloudTrust()
        assertTrue(trust.cold(times[1]))
        trust.motion(times[0], times[1], found[0], halfHour)
        assertFalse(trust.cold(times[1]))
        val first = shown(trust, first = 1).first()
        assertTrue(first.moves() && first.goesEastSouthEast())
    }
}
