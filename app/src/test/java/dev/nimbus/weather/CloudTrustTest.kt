/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/CloudTrustTest.kt
 * Tests of when the motion found between two satellite pictures is believed, and of the day's light.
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
import dev.nimbus.weather.ui.radar.CloudTrust
import dev.nimbus.weather.ui.radar.Drift
import dev.nimbus.weather.ui.radar.Flow
import dev.nimbus.weather.ui.radar.Found
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CloudTrustTest {
    /** The same motion at all 16 blocks. */
    private fun flow(u: Float, v: Float) = Flow(4, 4, 0f, 0f, 16f, FloatArray(16) { u }, FloatArray(16) { v })
    private fun found(u: Float, v: Float, agreed: Float = 0.9f, blocks: Int = 12) = Found(flow(u, v), agreed, blocks)
    private val nothing = Found(Flow.still(), 0f, 0)
    private fun Flow.moves() = u.any { it != 0f } || v.any { it != 0f }

    /** With no pair before, a motion stands when most of what the blocks found agrees with it, and enough blocks did. */
    @Test fun aMotionItsBlocksAgreeOnIsBelieved() {
        val east = found(10f, 5f)
        assertSame(east.flow, CloudTrust().motion("a", "b", east))
        assertFalse("a third agreed", CloudTrust().motion("a", "b", found(10f, 5f, agreed = 0.3f)).moves())
        assertFalse("three blocks", CloudTrust().motion("a", "b", found(10f, 5f, agreed = 1f, blocks = CloudTrust.WITNESSES - 1)).moves())
        assertFalse(CloudTrust().motion("a", "b", nothing).moves())
    }

    /** Clouds keep their way: what a pair found is believed when the pair before found the like, however few blocks said it. */
    @Test fun aMotionLikeTheOneBeforeIsBelieved() {
        val trust = CloudTrust()
        trust.motion("a", "b", found(10f, 5f))
        val weak = found(11f, 4f, agreed = 0.1f, blocks = 1)
        assertSame(weak.flow, trust.motion("b", "c", weak))
        // two that are not believed by themselves, yet found the same
        val other = CloudTrust()
        assertFalse(other.motion("a", "b", found(10f, 5f, agreed = 0.2f)).moves())
        assertTrue(other.motion("b", "c", found(9f, 6f, agreed = 0.2f)).moves())
    }

    /** Clouds do not turn back from one picture to the next: such a pair is blended, and the way is found again after it. */
    @Test fun aMotionAgainstTheOneBeforeIsNotBelieved() {
        val trust = CloudTrust()
        assertTrue(trust.motion("a", "b", found(10f, 5f)).moves())
        assertFalse("turned back", trust.motion("b", "c", found(-10f, -5f)).moves())
        assertTrue("the pair after it stands by itself", trust.motion("c", "d", found(10f, 5f)).moves())
        assertTrue(trust.motion("d", "e", found(10f, 5f, agreed = 0.1f)).moves())
    }

    /** Only the pair that ended with a pair's first picture is the one before it; one that found nothing says nothing. */
    @Test fun thePairBeforeIsTheOneThatEndedWithThePicture() {
        val trust = CloudTrust()
        trust.motion("a", "b", found(10f, 5f))
        assertFalse("no pair before it, few agreed", trust.motion("x", "y", found(10f, 5f, agreed = 0.2f)).moves())
        assertTrue("another pair, by itself", trust.motion("p", "q", found(-10f, -5f)).moves())
        trust.motion("b", "c", nothing)
        assertFalse(trust.motion("c", "d", found(10f, 5f, agreed = 0.2f)).moves())
        assertTrue(trust.motion("c", "d", found(-10f, -5f)).moves())
    }

    @Test fun alikeAreMotionsNoFartherApartThanHalfTheirSpeed() {
        assertTrue(CloudTrust.alike(flow(10f, 0f), flow(14f, 2f)))
        assertFalse(CloudTrust.alike(flow(10f, 0f), flow(10f, 14f)))
        assertFalse(CloudTrust.alike(flow(10f, 0f), flow(-10f, 0f)))
        // below what the blocks can tell
        assertTrue(CloudTrust.alike(flow(1f, 0f), flow(-0.5f, 0.5f)))
    }

    private val side = CloudScene.MORNING_SIDE
    private val reach = (150 * 0.5 / CloudScene.MORNING_KM).toFloat()

    /**
     * The morning of 6 December 2026 over Hannover, half an hour from picture to picture: the
     * clouds drift south-east. Whatever is shown moved goes that way; the pair in which the
     * service's picture turns from the night's to the day's is blended.
     */
    @Test fun acrossTheSunriseNoPairRunsBack() {
        val trust = CloudTrust()
        val times = listOf("0730", "0800", "0830", "0900")
        val shown = times.zipWithNext { from, to ->
            val found = CloudMotion.found(CloudScene.morning(from), CloudScene.morning(to), side, side, reach)
            trust.motion(from, to, found)
        }
        for ((i, flow) in shown.withIndex()) {
            assertTrue("from ${times[i]}: u ${flow.u.toList()}, v ${flow.v.toList()}", flow.u.all { it >= 0f } && flow.v.all { it >= 0f })
        }
        assertTrue(shown[0].moves())
        assertTrue(shown[1].moves())
        assertFalse(shown[2].moves())
    }

    private val dx = 12f
    private val dy = -6f
    private val scene = CloudScene(256, 256)

    /** By day and by night the light is the same in both pictures, however the clouds move; at dawn it is what the ground grew brighter by. */
    @Test fun theLightIsWhatMostPixelsChangeBy() {
        val a = scene.picture(0f, 0f)
        val same = CloudLight(a, scene.picture(dx, dy), 256, 256, 128)
        val dawn = CloudLight(a, scene.picture(dx, dy, brighter = 30), 256, 256, 128)
        for (y in 0..256 step 64) for (x in 0..256 step 64) {
            assertEquals("at $x, $y", 0f, same.at(x, y), 0f)
            assertEquals("at $x, $y", 30f, dawn.at(x, y), 1f)
        }
        assertEquals(272, CloudLight.window(1.1))
        // a window smaller than the lattice's step beyond the rim still has its pixel
        assertEquals(30f, CloudLight(a, scene.picture(0f, 0f, brighter = 30), 256, 256, 1).at(300, 300), 0f)
        assertEquals(0f, CloudLight(a, a, 256, 256, 1).at(300, -5), 0f)
    }

    /** At dawn the ground grows brighter and stays where it is: a light no cloud passes over is the two pictures' blended in place. */
    @Test fun atDawnTheLightsOfTheGroundStay() {
        val a = scene.picture(0f, 0f)
        val b = scene.picture(dx, dy, brighter = 30)
        val flow = CloudMotion.motion(a, b, 256, 256, 30f)
        val moved = IntArray(a.size).also { CloudBetween.picture(a, b, Drift(256, 256, flow, CloudLight(a, b, 256, 256, 128)), 0.5f, it) }
        val blended = IntArray(a.size).also { CloudBetween.picture(a, b, Drift(256, 256, Flow.still()), 0.5f, it) }
        val clear = scene.lights.filter { (x, y) -> scene.cover(x, y, 0f, 0f) == 0f && scene.cover(x, y, dx, dy) == 0f }
        assertTrue("lights clear of clouds: ${clear.size}", clear.size >= 5)
        for ((x, y) in clear) {
            val i = y * 256 + x
            assertTrue("light at $x, $y: ${moved[i] and 0xFF}, blended ${blended[i] and 0xFF}", abs((moved[i] and 0xFF) - (blended[i] and 0xFF)) <= 2)
        }
        // and the clouds have moved all the same: the picture is not the blended one
        assertTrue(CloudScene.apart(moved, blended) > 2.0)
    }
}
