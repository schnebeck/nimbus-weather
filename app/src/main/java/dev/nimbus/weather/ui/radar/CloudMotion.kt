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
    /**
     * Motion from the picture [a] to the picture [b] (ARGB, [w] x [h]) by block matching on a
     * coarse copy of their brightness: for every block the shift at which [b] differs least from
     * [a] - the mean difference over the part of the block the shift leaves inside the picture -,
     * refined below a coarse pixel. A block counts by how much of its change the shift explains:
     * one that looks the same shifted or not (still ground, an even cloud deck) counts nothing and
     * takes the motion around it. Nor does a shift count that leads to a place which looks the
     * same in both pictures - what is there was there before and has not come from the block: a
     * cloud that forms is not the ground gone elsewhere. Where the shifts explain next to nothing
     * of all that changed, nothing is taken to move - the few blocks that count then are chance.
     * Outliers are dropped and the field is smoothed as for the rain ([RadarMotion.settled]).
     * [maxShift]: the largest motion to look for, in picture pixels - the coarse copy is coarse
     * enough that [MAX_REACH] of its pixels reach that far.
     */
    fun motion(a: IntArray, b: IntArray, w: Int, h: Int, maxShift: Float): Flow {
        val f = max(1, max(ceil(max(w, h) / COARSE_SIDE).toInt(), ceil(maxShift / MAX_REACH).toInt()))
        val cw = (w + f - 1) / f
        val ch = (h + f - 1) / f
        val ca = brightness(a, w, h, f, cw, ch)
        val cb = brightness(b, w, h, f, cw, ch)
        val r = ceil(maxShift / f).toInt().coerceIn(2, MAX_REACH)
        val gw = max(1, (cw - BLOCK) / STRIDE + 1)
        val gh = max(1, (ch - BLOCK) / STRIDE + 1)
        val u = FloatArray(gw * gh)
        val v = FloatArray(gw * gh)
        val wt = FloatArray(gw * gh)
        val side = 2 * r + 1
        val differences = FloatArray(side * side)
        var changed = 0f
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
            wt[i] = max(min(at(0, 0), there) - best, 0f)
            changed += at(0, 0)
        }
        if (wt.sum() < changed * EXPLAINED) return Flow.still()
        val (cu, cv) = RadarMotion.settled(u, v, wt, gw, gh, tolerance = 2.5f * f)
        return Flow(gw, gh, BLOCK / 2f * f, BLOCK / 2f * f, (STRIDE * f).toFloat(), cu, cv)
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

    /** The picture's brightness (0..255) averaged over [f] x [f] pixels. */
    private fun brightness(px: IntArray, w: Int, h: Int, f: Int, cw: Int, ch: Int): FloatArray {
        val out = FloatArray(cw * ch)
        val count = IntArray(cw * ch)
        for (y in 0 until h) {
            val row = (y / f) * cw
            for (x in 0 until w) {
                val c = px[y * w + x]
                out[row + x / f] += ((c shr 16 and 0xFF) * 77 + (c shr 8 and 0xFF) * 150 + (c and 0xFF) * 29) / 256f
                count[row + x / f]++
            }
        }
        for (i in out.indices) out[i] /= max(count[i], 1)
        return out
    }

    /** The coarse copy's longer side, in pixels, at most. */
    private const val COARSE_SIDE = 128.0
    /** The widest search, in coarse pixels each way. */
    private const val MAX_REACH = 16
    /** A block's side and the distance between two blocks, in coarse pixels. */
    private const val BLOCK = 12
    private const val STRIDE = 6
    private const val STILL_BIAS = 0.002f
    /** The shifts must explain at least this share of all that changed, else nothing is taken to move. */
    private const val EXPLAINED = 0.05f
    private const val NONE = Float.MAX_VALUE
}
