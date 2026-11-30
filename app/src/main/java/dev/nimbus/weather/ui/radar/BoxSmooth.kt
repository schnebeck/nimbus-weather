/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/BoxSmooth.kt
 * A picture's lines averaged over a span around every pixel: boxes of equal colour become ramps.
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

import java.util.stream.IntStream
import kotlin.math.max
import kotlin.math.min

/**
 * The span of a line each of its [length] pixels is averaged over: [width] pixels (with their
 * fraction) around the pixel's middle, cut off at the line's ends.
 */
internal class Spans(val length: Int, width: (Int) -> Float) {
    val first = IntArray(length)
    val firstPart = FloatArray(length)
    val last = IntArray(length)
    val lastPart = FloatArray(length)
    val perPixel = FloatArray(length)

    init {
        for (i in 0 until length) {
            val half = max(width(i), 1f) / 2
            val from = max(i + 0.5f - half, 0f)
            val to = min(i + 0.5f + half, length.toFloat())
            first[i] = min(from.toInt(), length - 1)
            firstPart[i] = from - first[i]
            last[i] = min(to.toInt(), length - 1)
            lastPart[i] = to - last[i]
            perPixel[i] = 1f / (to - from)
        }
    }
}

/**
 * The mean of a line of pixels over a span around each one (a box filter of a width with a
 * fraction). A picture drawn as boxes of one colour - every cell of a coarser grid a box - turns
 * into the cells' values weighed between their middles when the span is as wide as a box; a
 * second pass rounds the bends left at the middles.
 */
internal object BoxSmooth {
    /**
     * Averages the lines [from] until [until] of [pixels] (ARGB, opaque) in place: line n starts at
     * n * [lineStep], its pixels lie [pixelStep] apart, each averaged over its span in [spans].
     */
    fun lines(pixels: IntArray, from: Int, until: Int, lineStep: Int, pixelStep: Int, spans: Spans) {
        val n = spans.length
        val red = IntArray(n)
        val green = IntArray(n)
        val blue = IntArray(n)
        // the sums of all pixels before each one, per colour
        val redBefore = IntArray(n + 1)
        val greenBefore = IntArray(n + 1)
        val blueBefore = IntArray(n + 1)
        for (line in from until until) {
            var p = line * lineStep
            for (i in 0 until n) {
                val c = pixels[p]
                red[i] = c shr 16 and 0xFF
                green[i] = c shr 8 and 0xFF
                blue[i] = c and 0xFF
                redBefore[i + 1] = redBefore[i] + red[i]
                greenBefore[i + 1] = greenBefore[i] + green[i]
                blueBefore[i + 1] = blueBefore[i] + blue[i]
                p += pixelStep
            }
            p = line * lineStep
            for (i in 0 until n) {
                val a = spans.first[i]
                val b = spans.last[i]
                val fa = spans.firstPart[i]
                val fb = spans.lastPart[i]
                val k = spans.perPixel[i]
                val r = ((redBefore[b] - redBefore[a] + fb * red[b] - fa * red[a]) * k + 0.5f).toInt()
                val g = ((greenBefore[b] - greenBefore[a] + fb * green[b] - fa * green[a]) * k + 0.5f).toInt()
                val bl = ((blueBefore[b] - blueBefore[a] + fb * blue[b] - fa * blue[a]) * k + 0.5f).toInt()
                pixels[p] = (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or bl.coerceIn(0, 255)
                p += pixelStep
            }
        }
    }

    /** Every row of a picture [w] wide and [h] high averaged over [spans] (one span per column). */
    fun across(pixels: IntArray, w: Int, h: Int, spans: Spans) = shared(h) { from, until -> lines(pixels, from, until, w, 1, spans) }

    /** Every column of a picture [w] wide and [h] high averaged over [spans] (one span per row). */
    fun down(pixels: IntArray, w: Int, h: Int, spans: Spans) = shared(w) { from, until -> lines(pixels, from, until, 1, w, spans) }

    /** [lines] lines in [SHARES] stretches, each on a thread of its own: no line is in two of them. */
    private fun shared(lines: Int, stretch: (from: Int, until: Int) -> Unit) {
        val shares = minOf(SHARES, lines)
        IntStream.range(0, shares).parallel().forEach { share -> stretch(lines * share / shares, lines * (share + 1) / shares) }
    }

    private const val SHARES = 4
}
