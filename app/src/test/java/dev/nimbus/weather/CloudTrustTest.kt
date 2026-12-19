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

    private val halfHour = 30 * 60_000L
    private fun CloudTrust.motion(from: String, to: String, found: Found) = motion(from, to, found, halfHour)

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

    /** The clouds do not stop for a picture: a pair whose own motion runs against the way goes on along the way. */
    @Test fun aPairWhoseMotionIsNotBelievedGoesOnAlongTheWay() {
        val trust = CloudTrust()
        val way = trust.motion("a", "b", found(10f, 5f))
        assertSame("turned back", way, trust.motion("b", "c", found(-10f, -5f)))
        assertSame("pointing elsewhere, most blocks agreed", way, trust.motion("c", "d", found(10f, -14f)))
        val again = found(11f, 4f, agreed = 0.1f)
        assertSame("like the way: its own", again.flow, trust.motion("d", "e", again))
    }

    /** Two pairs in a row do not find the same by chance: the second is believed, and its motion is the way from then on. */
    @Test fun twoPairsThatFoundTheSameMakeTheWay() {
        val trust = CloudTrust()
        val way = trust.motion("a", "b", found(10f, 5f))
        assertSame(way, trust.motion("b", "c", found(-10f, -5f, agreed = 0.2f)))
        val turned = found(-9f, -6f, agreed = 0.2f)
        assertSame(turned.flow, trust.motion("c", "d", turned))
        assertSame("the way after it", turned.flow, trust.motion("d", "e", found(10f, 5f)))
    }

    /** Clouds that well up where they are move nothing: a pair that found no motion is not moved, whatever the way - which goes on after it. */
    @Test fun aPairThatFoundNoMotionMovesNothing() {
        val trust = CloudTrust()
        val way = trust.motion("a", "b", found(10f, 5f))
        assertFalse(trust.motion("b", "c", nothing).moves())
        assertSame("the pair after it, its own not believed", way, trust.motion("c", "d", found(-10f, -5f)))
    }

    /** A way holds for an hour and a half after the last pair that found the like; then a pair must stand by itself again. */
    @Test fun aWayNoPairFoundAgainEnds() {
        val trust = CloudTrust()
        val way = trust.motion("a", "b", found(10f, 5f))
        assertSame("half an hour on", way, trust.motion("b", "c", found(-10f, 5f, agreed = 0.2f)))
        assertSame("an hour on", way, trust.motion("c", "d", found(10f, -14f, agreed = 0.2f)))
        assertSame("an hour and a half on", way, trust.motion("d", "e", found(-10f, -14f, agreed = 0.2f)))
        assertFalse("two hours on", trust.motion("e", "f", found(-12f, 12f, agreed = 0.2f)).moves())
        val fresh = found(-10f, -5f)
        assertSame(fresh.flow, trust.motion("f", "g", fresh))
    }

    /** Only the pair that ended with a pair's first picture is the one before it. */
    @Test fun thePairBeforeIsTheOneThatEndedWithThePicture() {
        val trust = CloudTrust()
        trust.motion("a", "b", found(10f, 5f))
        assertTrue(trust.cold("a"))
        assertFalse(trust.cold("b"))
        assertFalse("no pair before it, few agreed", trust.motion("x", "y", found(10f, 5f, agreed = 0.2f)).moves())
        assertTrue("another pair, by itself", trust.motion("p", "q", found(-10f, -5f)).moves())
    }

    /** A row does not start from rest: its first pair, not believed by itself, goes along the way the pairs before it found. */
    @Test fun aRowStartsAlongTheWayOfThePairsBeforeIt() {
        val first = found(11f, 4f, agreed = 0.2f)
        assertFalse("by itself", CloudTrust().motion("0", "1", first).moves())
        val trust = CloudTrust()
        val before = CloudTrust.runUp(0L, halfHour).map { "$it" } + "0"
        assertTrue(trust.cold("0"))
        before.zipWithNext { from, to -> trust.motion(from, to, found(10f, 5f)) }
        assertFalse(trust.cold("0"))
        assertSame(first.flow, trust.motion("0", "1", first))
        val against = CloudTrust()
        before.zipWithNext { from, to -> against.motion(from, to, found(10f, 5f)) }
        assertTrue(against.motion("0", "1", found(-10f, -5f, agreed = 0.2f)).u.all { it == 10f })
    }

    /** Clouds that well up where they stand, all over the picture, are not taken along the way the clouds before them went. */
    @Test fun cloudsThatWellUpInPlaceStayThere() {
        val trust = CloudTrust()
        val reach = 30f
        val way = trust.motion("a", "b", CloudMotion.found(scene.picture(0f, 0f), scene.picture(dx, dy), 256, 256, reach))
        assertTrue(way.moves())
        val welled = CloudMotion.found(scene.picture(0f, 0f, clouds = false), scene.picture(0f, 0f), 256, 256, reach)
        assertFalse("u ${welled.flow.u.toList()}, agreed ${welled.agreed}", trust.motion("b", "c", welled).moves())
    }

    /** A pair whose pictures did not come says nothing: it goes on along the way, and the pair after it is weighed against that way. */
    @Test fun aPairWhosePicturesDidNotComeGoesOnAlongTheWay() {
        val trust = CloudTrust()
        val east = found(10f, 5f)
        trust.motion("a", "b", east)
        assertSame(east.flow, trust.motion("b", "c", null, halfHour))
        val weak = found(11f, 4f, agreed = 0.1f, blocks = 1)
        assertSame(weak.flow, trust.motion("c", "d", weak))
        assertFalse("no way known", CloudTrust().motion("a", "b", null, halfHour).moves())
    }

    /** Motions found on different lattices are compared place by place. */
    @Test fun motionsOnDifferentLatticesAreComparedPlaceByPlace() {
        val coarse = Flow(2, 2, 0f, 0f, 48f, FloatArray(4) { 10f }, FloatArray(4) { 0f })
        assertTrue(CloudTrust.alike(flow(10f, 0f), coarse))
        assertTrue(CloudTrust.alike(coarse, flow(11f, 1f)))
        assertFalse(CloudTrust.alike(flow(-10f, 0f), coarse))
    }

    /** Before a row's first pair the three pairs before it are found, the earliest first. */
    @Test fun theRunUpIsThreePairsBeforeTheRow() {
        assertEquals(listOf(-3 * halfHour, -2 * halfHour, -halfHour), CloudTrust.runUp(0L, halfHour))
        assertEquals(listOf(70L, 80L, 90L), CloudTrust.runUp(100L, 10L))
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
     * service's picture turns from the night's to the day's shows no motion and is blended.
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
