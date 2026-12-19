/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/CloudLooksTest.kt
 * The two looks for the clouds' motion: a far one for how fast they are, a fine one for where they go.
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
import dev.nimbus.weather.ui.radar.Flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudLooksTest {
    private val side = 128
    private val scene = CloudScene(side, side)
    private val a = scene.picture(0f, 0f)

    private fun Flow.moving() = u.indices.filter { u[it] != 0f || v[it] != 0f }
    private fun Flow.east() = moving().map { u[it] }.average()
    private fun Flow.south() = moving().map { v[it] }.average()

    /** Clouds at the farthest motion looked for - 260 km/h are 8.7 pixels of the wide picture in 10 minutes - are followed. */
    @Test fun cloudsNearTheFarthestMotionAreFollowed() {
        val found = CloudMotion.foundUpTo(a, scene.picture(8f, -3f), side, side, 8.7f)
        assertTrue("agreed ${found.agreed}", found.agreed > 0.5f)
        assertEquals(8.0, found.flow.east(), 0.5)
        assertEquals(-3.0, found.flow.south(), 0.5)
    }

    /**
     * Where a storm is looked for - 26 pixels far, on a copy half as fine - a drift of half a
     * pixel escapes the far look; the second look, as fine as the picture, finds it.
     */
    @Test fun aSlowDriftIsFoundWhereAStormIsLookedFor() {
        val b = scene.picture(0.5f, 0.17f)
        assertEquals("the far look alone", 0f, CloudMotion.found(a, b, side, side, 26f).agreed, 0f)
        val found = CloudMotion.foundUpTo(a, b, side, side, 26f)
        assertTrue("agreed ${found.agreed}", found.agreed > 0.5f)
        assertEquals(0.5, found.flow.east(), 0.15)
        assertEquals(0.17, found.flow.south(), 0.15)
    }

    /** Where nothing moves, neither look finds a motion. */
    @Test fun whereNothingMovesNeitherLookFindsAMotion() {
        val found = CloudMotion.foundUpTo(a, a.copyOf(), side, side, 26f)
        assertEquals(0f, found.agreed, 0f)
        assertFalse(found.flow.moving().isNotEmpty())
    }
}
