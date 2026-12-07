/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/CloudLight.kt
 * How much brighter or darker the light of the day makes a satellite picture than the one before.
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
import kotlin.math.max
import kotlin.math.min

/**
 * The change of light from the picture [a] to the picture [b] (ARGB, [w] x [h]) - pure
 * computations, unit tested. At dawn and dusk every pixel grows brighter or darker from one
 * picture to the next, the still ground as much as the clouds. That is no change a motion could
 * explain, so it is taken out before a pixel's change is judged ([CloudBetween]).
 *
 * The light changes alike over hundreds of kilometres; clouds that move change single places, some
 * brighter, some darker. So the light's change at a place is the middle one of the changes in
 * brightness of all pixels up to half a [window] away: while fewer than half of them change by
 * moving clouds, it is the light's alone - nothing at all by day and by night.
 */
internal class CloudLight(a: IntArray, b: IntArray, private val w: Int, private val h: Int, private val window: Int) {
    private val change = ByteArray(w * h) { (brightness(b[it]) - brightness(a[it])).coerceIn(-MOST, MOST).toByte() }
    private val counts = IntArray(2 * MOST + 1)

    private fun brightness(c: Int) = ((c shr 16 and 0xFF) * 77 + (c shr 8 and 0xFF) * 150 + (c and 0xFF) * 29) shr 8

    /**
     * The light's change (in steps of brightness, -[MOST]..[MOST]) around the pixel ([x], [y]) -
     * beyond the picture's rim, around the nearest pixel inside; nothing below [QUIET] - that
     * little is the pictures' noise. Looks at no more than [SAMPLES] pixels each way. One call at
     * a time: the counts are shared.
     */
    fun at(x: Int, y: Int): Float {
        val cx = x.coerceIn(0, w - 1)
        val cy = y.coerceIn(0, h - 1)
        val x0 = max(cx - window / 2, 0)
        val x1 = min(cx + window / 2 + 1, w)
        val y0 = max(cy - window / 2, 0)
        val y1 = min(cy + window / 2 + 1, h)
        val step = max(1, window / SAMPLES)
        counts.fill(0)
        var n = 0
        for (yy in y0 until y1 step step) for (xx in x0 until x1 step step) {
            counts[change[yy * w + xx] + MOST]++
            n++
        }
        var below = 0
        for (i in counts.indices) {
            below += counts[i]
            if (2 * below >= n) return if (abs(i - MOST) < QUIET) 0f else (i - MOST).toFloat()
        }
        return 0f
    }

    companion object {
        /** The light changes alike over about this distance (km): the width of [window] for a picture. */
        const val ALIKE_KM = 300.0
        const val QUIET = 3
        private const val MOST = 127
        private const val SAMPLES = 32

        /** The window, in pixels, for a picture of [pxKm] kilometres a pixel. */
        fun window(pxKm: Double) = (ALIKE_KM / pxKm).toInt().coerceAtLeast(1)
    }
}
