/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/CloudMotionTest.kt
 * The satellite's clouds between two pictures: their motion found, the picture between, and when it is drawn.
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
import dev.nimbus.weather.ui.radar.MotionChoice
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.floor

class CloudMotionTest {
    private val w = 256
    private val h = 256
    private val dx = 12f
    private val dy = -6f
    /** Lights of towns: bright points of the ground, every 37 pixels. */
    private val lights = (0 until 36).map { (20 + it % 6 * 37) to (25 + it / 6 * 37) }

    /** A value 0..1 at every lattice point, the same on every run. */
    private fun lattice(x: Int, y: Int, seed: Int): Float {
        var n = x * 374761393 + y * 668265263 + seed * 1274126177
        n = (n xor (n ushr 13)) * 1103515245
        return ((n xor (n ushr 16)) and 0xFFFF) / 65535f
    }

    /** Smooth noise 0..1 with features [cell] pixels wide. */
    private fun noise(x: Float, y: Float, cell: Float, seed: Int): Float {
        val gx = x / cell
        val gy = y / cell
        val ix = floor(gx).toInt()
        val iy = floor(gy).toInt()
        val fx = gx - ix
        val fy = gy - iy
        val top = lattice(ix, iy, seed) * (1 - fx) + lattice(ix + 1, iy, seed) * fx
        val bottom = lattice(ix, iy + 1, seed) * (1 - fx) + lattice(ix + 1, iy + 1, seed) * fx
        return top * (1 - fy) + bottom * fy
    }

    private fun grey(v: Float) = v.toInt().coerceIn(0, 255).let { (0xFF shl 24) or (it shl 16) or (it shl 8) or it }
    private fun IntArray.value(i: Int) = this[i] and 0xFF

    /** How much of a pixel the clouds cover (0..1) when they have moved by ([sx], [sy]). */
    private fun cover(x: Int, y: Int, sx: Float, sy: Float) = ((noise(x - sx, y - sy, 24f, 1) - 0.5f) / 0.15f).coerceIn(0f, 1f)

    /** Dark textured ground with lights, under bright textured clouds moved by ([sx], [sy]); [clouds] false: the ground alone. */
    private fun scene(sx: Float, sy: Float, clouds: Boolean = true) = IntArray(w * h) { i ->
        val x = i % w
        val y = i / w
        val ground = if (lights.any { (lx, ly) -> x - lx in 0..1 && y - ly in 0..1 }) 250f else 40f + 40f * noise(x.toFloat(), y.toFloat(), 9f, 2)
        val cloud = 200f + 50f * noise(x - sx, y - sy, 7f, 3)
        val a = if (clouds) cover(x, y, sx, sy) else 0f
        grey(ground * (1 - a) + cloud * a)
    }

    private fun blended(a: IntArray, b: IntArray, t: Float) = IntArray(a.size) { grey(a.value(it) * (1 - t) + b.value(it) * t + 0.5f) }

    /** The mean difference of two pictures, their rims (where the clouds come from outside) left out. */
    private fun apart(p: IntArray, q: IntArray): Double {
        var sum = 0L
        var n = 0
        for (y in 32 until h - 32) for (x in 32 until w - 32) {
            sum += abs(p.value(y * w + x) - q.value(y * w + x))
            n++
        }
        return sum.toDouble() / n
    }

    private fun between(a: IntArray, b: IntArray, t: Float): IntArray {
        val drift = Drift(w, h, CloudMotion.motion(a, b, w, h, 30f))
        return IntArray(w * h).also { CloudBetween.picture(a, b, drift, t, it) }
    }

    @Test fun theCloudsMotionIsFound() {
        val flow = CloudMotion.motion(scene(0f, 0f), scene(dx, dy), w, h, 30f)
        val at = FloatArray(2)
        for (y in 48..208 step 40) for (x in 48..208 step 40) {
            flow.at(x.toFloat(), y.toFloat(), at)
            assertEquals("u at $x, $y", dx, at[0], 1.5f)
            assertEquals("v at $x, $y", dy, at[1], 1.5f)
        }
    }

    /** Two pictures of the same: nothing moves. */
    @Test fun stillPicturesGiveNoMotion() {
        val flow = CloudMotion.motion(scene(0f, 0f), scene(0f, 0f), w, h, 30f)
        assertTrue(flow.u.all { abs(it) < 0.05f } && flow.v.all { abs(it) < 0.05f })
    }

    /**
     * Half the way from one picture to the next the clouds lie half their way: the picture between
     * is far closer to the true one than the two pictures blended in place, which show every
     * cloud twice.
     */
    @Test fun halfWayTheCloudsLieHalfTheirWay() {
        val a = scene(0f, 0f)
        val b = scene(dx, dy)
        val truth = scene(dx / 2, dy / 2)
        val moved = apart(between(a, b, 0.5f), truth)
        val inPlace = apart(blended(a, b, 0.5f), truth)
        assertTrue("moved $moved, blended in place $inPlace", moved < inPlace / 3)
    }

    /** The ground does not move with the clouds: a light no cloud passes over stays the pixel it is. */
    @Test fun theLightsOfTheGroundStay() {
        val a = scene(0f, 0f)
        val b = scene(dx, dy)
        val out = between(a, b, 0.5f)
        val clear = lights.filter { (x, y) -> cover(x, y, 0f, 0f) == 0f && cover(x, y, dx, dy) == 0f }
        assertTrue("lights clear of clouds: ${clear.size}", clear.size >= 5)
        for ((x, y) in clear) assertEquals("light at $x, $y", a[y * w + x], out[y * w + x])
    }

    /** At its ends the picture between is the service's own. */
    @Test fun atItsEndsThePictureIsTheServices() {
        val a = scene(0f, 0f)
        val b = scene(dx, dy)
        assertArrayEquals(a, between(a, b, 0f))
        assertArrayEquals(b, between(a, b, 1f))
    }

    /** Clouds that form where none were have not moved there: they come up in place, as blended. */
    @Test fun cloudsThatFormComeUpInPlace() {
        val a = scene(0f, 0f, clouds = false)
        val b = scene(0f, 0f)
        val off = apart(between(a, b, 0.5f), blended(a, b, 0.5f))
        assertTrue("off the blended picture by $off", off < 2.0)
    }

    /** A pair's pictures are taken as coarse as the budget for a picture between asks: it is drawn on every beat. */
    @Test fun largePicturesAreTakenCoarser() {
        val budget = MotionChoice.BUDGETS.first()
        assertEquals(1, CloudBetween.coarser(276, 258, budget))
        assertEquals(2, CloudBetween.coarser(462, 1024, budget))
        assertEquals(3, CloudBetween.coarser(912, 1024, budget))
        assertEquals(231, CloudBetween.side(462, 2))
        assertEquals(276, CloudBetween.side(551, 2))
        for ((pw, ph) in listOf(276 to 258, 462 to 1024, 912 to 1024, 1024 to 1024)) for (b in MotionChoice.BUDGETS) {
            val by = CloudBetween.coarser(pw, ph, b)
            assertTrue("$pw x $ph by $by", CloudBetween.side(pw, by) * CloudBetween.side(ph, by) <= b * 1.02)
        }
    }

    /** No motion at all: the pictures blended in place, pixel by pixel. */
    @Test fun withoutMotionThePicturesAreBlended() {
        val a = scene(0f, 0f)
        val b = scene(dx, dy)
        val out = IntArray(w * h)
        CloudBetween.picture(a, b, Drift(w, h, Flow.still()), 0.25f, out)
        for (i in out.indices step 97) assertEquals((a.value(i) * 0.75f + b.value(i) * 0.25f).toDouble(), out.value(i).toDouble(), 1.0)
    }

    @Test fun fastPicturesKeepTheMotion() {
        val choice = MotionChoice()
        repeat(500) { choice.drawn(MotionChoice.LIMIT_MS - 5) }
        assertTrue(choice.holds)
        // a single slow picture among them does not end it
        repeat(MotionChoice.WINDOW - 1) { choice.drawn(10f) }
        choice.drawn(200f)
        assertTrue(choice.holds)
    }

    /**
     * Pictures slower than half a beat: first fewer pixels a picture, then the motion ends - but
     * not for the first ones, drawn while the code is still compiled.
     */
    @Test fun slowPicturesGetCoarserThenEndTheMotion() {
        val choice = MotionChoice()
        repeat(MotionChoice.WARM_UP) { choice.drawn(500f) }
        repeat(MotionChoice.WINDOW - 1) { choice.drawn(MotionChoice.LIMIT_MS + 5) }
        assertEquals(MotionChoice.BUDGETS.first(), choice.budget)
        choice.drawn(MotionChoice.LIMIT_MS + 5)
        assertTrue(choice.holds)
        assertEquals(MotionChoice.BUDGETS[1], choice.budget)
        // fast enough with fewer pixels: it stays there
        repeat(200) { choice.drawn(MotionChoice.LIMIT_MS - 5) }
        assertTrue(choice.holds)
        assertEquals(MotionChoice.BUDGETS[1], choice.budget)
        repeat(MotionChoice.WINDOW) { choice.drawn(MotionChoice.LIMIT_MS + 5) }
        assertFalse(choice.holds)
        assertFalse(choice.moves("a>b", ready = true, f = 0f))
        repeat(100) { choice.drawn(1f) }
        assertFalse("once lost, it stays lost", choice.holds)
    }

    /** A pair is moved from its beginning or not at all: none changes from blended to moved in the middle. */
    @Test fun aPairIsMovedOnlyFromItsBeginning() {
        val choice = MotionChoice()
        assertFalse(choice.moves("a>b", ready = false, f = 0.05f))
        assertTrue("ready early", choice.moves("a>b", ready = true, f = 0.15f))
        assertTrue(choice.moves("a>b", ready = true, f = 0.9f))
        assertFalse(choice.moves("b>c", ready = false, f = 0.1f))
        assertFalse(choice.moves("b>c", ready = false, f = 0.3f))
        assertFalse("ready too late", choice.moves("b>c", ready = true, f = 0.4f))
        assertTrue(choice.moves("c>d", ready = true, f = 0f))
        assertTrue("the next time round it is ready from its beginning", choice.moves("b>c", ready = true, f = 0f))
    }

    /** On a device with little memory the motion is not tried at all. */
    @Test fun withLittleMemoryTheMotionIsNotTried() {
        assertTrue(MotionChoice.fits(192, lowRam = false))
        assertFalse(MotionChoice.fits(128, lowRam = false))
        assertFalse(MotionChoice.fits(512, lowRam = true))
    }
}
