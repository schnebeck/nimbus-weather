/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/CloudStructure.kt
 * What a satellite picture shows apart from its light: the brightness against the brightness around.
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

import kotlin.math.max
import kotlin.math.min

/**
 * The structure of a satellite picture - pure computations, unit tested. Two pictures of the same
 * clouds differ in their light: at dawn and dusk the whole picture grows brighter or darker from
 * one to the next, and the edge of the daylight crosses it. Brightness compared as it is takes
 * that edge for a motion - every place looks like one farther into the dark a picture before. So
 * the clouds are compared by their structure: every pixel's brightness against the mean around
 * it, which no light spread evenly or rising evenly across the picture changes.
 */
internal object CloudStructure {
    /**
     * The structure of the picture [px] (ARGB, [w] x [h]) on a coarse copy of [cw] x [ch] pixels,
     * each the mean brightness (0..255) of [f] x [f] pixels, less the mean of the coarse pixels up
     * to [around] away each way.
     */
    fun of(px: IntArray, w: Int, h: Int, f: Int, cw: Int, ch: Int, around: Int): FloatArray {
        val coarse = brightness(px, w, h, f, cw, ch)
        val sums = sums(coarse, cw, ch)
        val out = FloatArray(cw * ch)
        for (y in 0 until ch) {
            val y0 = max(y - around, 0)
            val y1 = min(y + around + 1, ch)
            for (x in 0 until cw) {
                val x0 = max(x - around, 0)
                val x1 = min(x + around + 1, cw)
                val sum = sums[y1 * (cw + 1) + x1] - sums[y0 * (cw + 1) + x1] - sums[y1 * (cw + 1) + x0] + sums[y0 * (cw + 1) + x0]
                out[y * cw + x] = coarse[y * cw + x] - (sum / ((x1 - x0) * (y1 - y0))).toFloat()
            }
        }
        return out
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

    /** The sums of [c] over all pixels above and left of each corner: any rectangle's sum from four of them. */
    private fun sums(c: FloatArray, cw: Int, ch: Int): DoubleArray {
        val sums = DoubleArray((cw + 1) * (ch + 1))
        for (y in 0 until ch) {
            var row = 0.0
            for (x in 0 until cw) {
                row += c[y * cw + x]
                sums[(y + 1) * (cw + 1) + x + 1] = sums[y * (cw + 1) + x + 1] + row
            }
        }
        return sums
    }
}
