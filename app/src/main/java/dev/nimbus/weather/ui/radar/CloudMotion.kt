/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/CloudMotion.kt
 * How the clouds move between two satellite pictures: block matching on the pictures' brightness.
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

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** How the clouds move between two satellite pictures - pure computations, unit tested. */
internal object CloudMotion {
    /** The clouds' motion from [a] to [b] as the two pictures alone say it ([found]). */
    fun motion(a: IntArray, b: IntArray, w: Int, h: Int, maxShift: Float): Flow = found(a, b, w, h, maxShift).flow

    /**
     * The motion from [a] to [b] for clouds that move up to [farthest] picture pixels, in two
     * looks. A look that reaches that far is coarse: it tells how fast the clouds are, and a slow
     * drift escapes it. So a second look reaches only [AHEAD] times as far as the fastest clouds
     * of the first - the [USUAL] share of [farthest] where the first found none, never less than
     * its [LEAST] share - and is as fine as that reach allows; it holds unless it finds nothing.
     * Where the second look would reach about as far as the first, the first one holds.
     */
    fun foundUpTo(a: IntArray, b: IntArray, w: Int, h: Int, farthest: Float): Found {
        val far = found(a, b, w, h, farthest)
        val reach = if (far.agreed > 0f) max(far.flow.farthest() * AHEAD, farthest * LEAST) else farthest * USUAL
        if (reach >= farthest * SAME) return far
        val near = found(a, b, w, h, reach)
        return if (near.agreed > 0f) near else far
    }

    /**
     * Motion from the picture [a] to the picture [b] (ARGB, [w] x [h]) by block matching on a
     * coarse copy of their structure ([CloudStructure] - the light of the day changes no match):
     * for every block the shift at which [b] differs least from [a] - the mean difference over
     * the part of the block the shift leaves inside the picture -, refined below a coarse pixel.
     * A block counts by how much of its change the shift explains: one that looks the same
     * shifted or not (still ground, an even cloud deck) counts nothing and takes the motion around
     * it. Nor does a shift count that leads to a place which looks the same in both pictures -
     * what is there was there before and has not come from the block: a cloud that forms is not
     * the ground gone elsewhere. Nor one at the rim of the search: with nothing worse beyond it,
     * it is not the lowest difference but the nearest to something out of reach. Where the shifts
     * explain next to nothing of all that changed, nothing is taken to move - the few blocks that
     * count then are chance. Outliers are dropped and the field is smoothed as for the rain
     * ([RadarMotion.settled]); how much of what the blocks said is left then tells how far they
     * agree ([Found.agreed]). The motion reaches no farther than the blocks that found it
     * ([within]).
     * [maxShift]: the largest motion to look for, in picture pixels - the coarse copy is coarse
     * enough that [MAX_REACH] of its pixels reach that far.
     */
    fun found(a: IntArray, b: IntArray, w: Int, h: Int, maxShift: Float): Found {
        val f = max(1, max(ceil(max(w, h) / COARSE_SIDE).toInt(), ceil(maxShift / MAX_REACH).toInt()))
        val cw = (w + f - 1) / f
        val ch = (h + f - 1) / f
        val ca = CloudStructure.of(a, w, h, f, cw, ch, BLOCK / 2)
        val cb = CloudStructure.of(b, w, h, f, cw, ch, BLOCK / 2)
        val r = ceil(maxShift / f).toInt().coerceIn(2, MAX_REACH)
        val gw = max(1, (cw - BLOCK) / STRIDE + 1)
        val gh = max(1, (ch - BLOCK) / STRIDE + 1)
        val u = FloatArray(gw * gh)
        val v = FloatArray(gw * gh)
        val wt = FloatArray(gw * gh)
        val side = 2 * r + 1
        val differences = FloatArray(side * side)
        var changed = 0f
        var said = 0f
        for (gy in 0 until gh) for (gx in 0 until gw) {
            val x0 = gx * STRIDE
            val y0 = gy * STRIDE
            val x1 = min(x0 + BLOCK, cw)
            val y1 = min(y0 + BLOCK, ch)
            var best = NONE
            var bdx = 0
            var bdy = 0
            for (dy in -r..r) for (dx in -r..r) {
                var d = difference(ca, cb, cw, ch, x0, y0, x1, y1, dx, dy)
                // a slight preference for small motions: what looks the same either way stays still
                if (d < NONE) d += (abs(dx) + abs(dy)) * STILL_BIAS
                differences[(dy + r) * side + dx + r] = d
                if (d < best) { best = d; bdx = dx; bdy = dy }
            }
            // the difference at a shift; none beyond the reach
            fun at(dx: Int, dy: Int) = if (abs(dx) > r || abs(dy) > r) NONE else differences[(dy + r) * side + dx + r]
            val i = gy * gw + gx
            u[i] = (bdx + below(at(bdx - 1, bdy), at(bdx + 1, bdy), best)) * f
            v[i] = (bdy + below(at(bdx, bdy - 1), at(bdx, bdy + 1), best)) * f
            // what the shift explains: no more than changed here, and no more than changed where it leads to
            val there = difference(ca, cb, cw, ch, x0 + bdx, y0 + bdy, x1 + bdx, y1 + bdy, 0, 0)
            val explains = max(min(at(0, 0), there) - best, 0f)
            val lowest = max(max(at(bdx - 1, bdy), at(bdx + 1, bdy)), max(at(bdx, bdy - 1), at(bdx, bdy + 1))) < NONE
            wt[i] = if (lowest) explains else 0f
            said += explains
            changed += at(0, 0)
        }
        if (wt.sum() < changed * EXPLAINED) return Found(Flow.still(), 0f, 0)
        val (cu, cv) = RadarMotion.settled(u, v, wt, gw, gh, tolerance = 2.5f * f)
        within(cu, cv, wt, gw, gh)
        val agreed = if (said > 0f) wt.sum() / said else 0f
        return Found(Flow(gw, gh, BLOCK / 2f * f, BLOCK / 2f * f, (STRIDE * f).toFloat(), cu, cv), agreed, wt.count { it > 0f })
    }

    /**
     * The motion ([u], [v]) reaches only as far as the blocks that found it (those left with a
     * weight in [wt]): up to [NEAR] blocks from one of them a block moves as the field says, one
     * block farther half as much, beyond that not at all. The inside of an even cloud deck needs
     * no motion - it looks the same moved or not -, and what lies far from every block that found
     * a motion, other weather in a view of half a continent, does not move as they do.
     */
    private fun within(u: FloatArray, v: FloatArray, wt: FloatArray, gw: Int, gh: Int) {
        for (gy in 0 until gh) for (gx in 0 until gw) {
            var nearest = NEAR + 2
            for (yy in max(0, gy - NEAR - 1)..min(gh - 1, gy + NEAR + 1)) for (xx in max(0, gx - NEAR - 1)..min(gw - 1, gx + NEAR + 1)) {
                if (wt[yy * gw + xx] > 0f) nearest = min(nearest, max(abs(yy - gy), abs(xx - gx)))
            }
            val share = if (nearest <= NEAR) 1f else if (nearest == NEAR + 1) 0.5f else 0f
            u[gy * gw + gx] *= share
            v[gy * gw + gx] *= share
        }
    }

    /**
     * Below a coarse pixel: the vertex of a parabola through the best difference [c] and its
     * neighbours [m] (one pixel less) and [p] (one more), in pixels from the best (-0.5..0.5).
     */
    private fun below(m: Float, p: Float, c: Float): Float {
        if (m >= NONE || p >= NONE) return 0f
        val bend = m - 2 * c + p
        return if (bend > 1e-6f) ((m - p) / (2 * bend)).coerceIn(-0.5f, 0.5f) else 0f
    }

    /**
     * The mean difference between the block [x0] until [x1], [y0] until [y1] of [ca] and the same
     * block shifted by ([dx], [dy]) in [cb], over the part that lies inside; [NONE] where less
     * than half the block does.
     */
    private fun difference(ca: FloatArray, cb: FloatArray, cw: Int, ch: Int, x0: Int, y0: Int, x1: Int, y1: Int, dx: Int, dy: Int): Float {
        val xs = max(x0, -dx)
        val xe = min(x1, cw - dx)
        val ys = max(y0, -dy)
        val ye = min(y1, ch - dy)
        if (xe <= xs || ye <= ys) return NONE
        val n = (xe - xs) * (ye - ys)
        if (2 * n < (x1 - x0) * (y1 - y0)) return NONE
        var sum = 0f
        for (y in ys until ye) {
            var i = y * cw + xs
            var j = (y + dy) * cw + xs + dx
            for (x in xs until xe) {
                sum += abs(ca[i] - cb[j])
                i++
                j++
            }
        }
        return sum / n
    }

    /** The coarse copy's longer side, in pixels, at most. */
    private const val COARSE_SIDE = 128.0
    /** The widest search, in coarse pixels each way. */
    private const val MAX_REACH = 16
    /** A block's side and the distance between two blocks, in coarse pixels. */
    private const val BLOCK = 12
    private const val STRIDE = 6
    private const val STILL_BIAS = 0.002f
    /** A motion holds this many blocks around a block that found it. */
    private const val NEAR = 2
    /** The shifts must explain at least this share of all that changed, else nothing is taken to move. */
    private const val EXPLAINED = 0.05f
    private const val NONE = Float.MAX_VALUE
    /** The second look reaches this many times as far as the fastest clouds of the first. */
    private const val AHEAD = 1.5f
    /** The second look's reach as a share of the farthest motion looked for: where the first look found no clouds moving, and at least. */
    private const val USUAL = 0.58f
    private const val LEAST = 0.15f
    /** From this share of the farthest motion on a second look is no finer than the first. */
    private const val SAME = 0.8f
}
