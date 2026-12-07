/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/CloudBetween.kt
 * The satellite picture between two of the service's: the clouds moved along their motion.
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
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The clouds' motion from one picture ([w] x [h]) to the next at the nodes of a lattice [CELL]
 * pixels apart (pixels per step, taken from [flow]), and there the change of the day's [light]
 * between the two (none where it is not given); between the nodes both are weighed.
 */
internal class Drift(val w: Int, val h: Int, flow: Flow, light: CloudLight? = null) {
    val cols = (w - 1) / CELL + 2
    val rows = (h - 1) / CELL + 2
    val u = FloatArray(cols * rows)
    val v = FloatArray(cols * rows)
    val l = FloatArray(cols * rows)

    init {
        val at = FloatArray(2)
        for (row in 0 until rows) for (col in 0 until cols) {
            flow.at((col * CELL).toFloat(), (row * CELL).toFloat(), at)
            u[row * cols + col] = at[0]
            v[row * cols + col] = at[1]
            if (light != null) l[row * cols + col] = light.at(col * CELL, row * CELL)
        }
    }

    companion object {
        const val CELL = 16
    }
}

/**
 * The picture a share of the way from one satellite picture to the next - pure computations, unit
 * tested. Every pixel has two answers: blended in place (the two pictures' pixels weighed by the
 * share), and moved - the earlier picture taken from where the clouds came from, the later one
 * from where they go to, weighed the same way. The moved answer counts by how much better it
 * explains the pixel: where the two pictures agree in place (still ground, the lights of a town)
 * the pixel stays as it is; where they differ in place but agree along the motion (a cloud that
 * moved) it moves; where neither holds (a cloud that formed or dissolved) it is half of each.
 * Two pixels agree when they differ by no more than the day's light changed between the pictures
 * ([Drift.l]): at dawn the ground grows brighter and stays where it is all the same.
 */
internal object CloudBetween {
    /**
     * How many times coarser, each way, the pictures of a pair are taken so that a picture between
     * has no more than [budget] pixels: it is drawn anew on every beat of the playback.
     */
    fun coarser(w: Int, h: Int, budget: Int) = ceil(sqrt(w.toDouble() * h / budget)).toInt().coerceAtLeast(1)

    /** A side of [n] pixels taken [by] times coarser. */
    fun side(n: Int, by: Int) = (n + by - 1) / by

    /** The picture the share [t] (0..1) of the way from [a] to [b] (ARGB, of [drift]'s size) into [out]. */
    fun picture(a: IntArray, b: IntArray, drift: Drift, t: Float, out: IntArray) {
        BoxSmooth.shared(drift.h) { from, until -> rows(a, b, drift, t.coerceIn(0f, 1f), out, from, until) }
    }

    private fun rows(a: IntArray, b: IntArray, d: Drift, t: Float, out: IntArray, from: Int, until: Int) {
        val w = d.w
        val share = (t * 256).toInt()
        val still = w < 2 || d.h < 2
        val rowU = FloatArray(d.cols)
        val rowV = FloatArray(d.cols)
        val rowL = FloatArray(d.cols)
        for (y in from until until) {
            val above = y / Drift.CELL * d.cols
            val fy = y % Drift.CELL / Drift.CELL.toFloat()
            for (c in 0 until d.cols) {
                rowU[c] = d.u[above + c] + (d.u[above + d.cols + c] - d.u[above + c]) * fy
                rowV[c] = d.v[above + c] + (d.v[above + d.cols + c] - d.v[above + c]) * fy
                rowL[c] = d.l[above + c] + (d.l[above + d.cols + c] - d.l[above + c]) * fy
            }
            var i = y * w
            for (x in 0 until w) {
                val c = x / Drift.CELL
                val fx = x % Drift.CELL / Drift.CELL.toFloat()
                val u = rowU[c] + (rowU[c + 1] - rowU[c]) * fx
                val v = rowV[c] + (rowV[c + 1] - rowV[c]) * fx
                val inPlace = mix(a[i], b[i], share)
                val light = (rowL[c] + (rowL[c + 1] - rowL[c]) * fx).toInt()
                val change = apart(a[i], b[i], light)
                val rests = still || change <= SAME || abs(u) + abs(v) < AT_REST
                val pixel = if (rests) inPlace else moved(a, b, d, change, light, x - t * u, y - t * v, x + (1 - t) * u, y + (1 - t) * v, share, inPlace)
                out[i] = OPAQUE or pixel
                i++
            }
        }
    }

    /**
     * A pixel with the clouds moved: [a] at ([ax], [ay]) and [b] at ([bx], [by]) weighed by
     * [share], mixed with the pixel blended in place ([inPlace]) by how much better the motion
     * explains the pixel's [change] in place, the change of the [light] taken out of both.
     * Blended in place where the motion leads out of the picture.
     */
    private fun moved(a: IntArray, b: IntArray, d: Drift, change: Int, light: Int, ax: Float, ay: Float, bx: Float, by: Float, share: Int, inPlace: Int): Int {
        val maxX = (d.w - 1).toFloat()
        val maxY = (d.h - 1).toFloat()
        if (ax < 0f || ay < 0f || bx < 0f || by < 0f || ax > maxX || ay > maxY || bx > maxX || by > maxY) return inPlace
        val from = sample(a, d.w, d.h, ax, ay)
        val to = sample(b, d.w, d.h, bx, by)
        val left = apart(from, to, light)
        val counts = 256 * change * change / (change * change + left * left + DOUBT * DOUBT)
        return mix(inPlace, mix(from, to, share), counts)
    }

    /** The picture at ([x], [y]), weighed between the four pixels around. */
    private fun sample(px: IntArray, w: Int, h: Int, x: Float, y: Float): Int {
        val ix = min(x.toInt(), w - 2)
        val iy = min(y.toInt(), h - 2)
        val fx = ((x - ix) * 256).toInt()
        val fy = ((y - iy) * 256).toInt()
        val i = iy * w + ix
        return mix(mix(px[i], px[i + 1], fx), mix(px[i + w], px[i + w + 1], fx), fy)
    }

    /** Two colours weighed: [k] of 256 parts of [c1], the rest of [c0] (red and blue in one sum, green in another). */
    private fun mix(c0: Int, c1: Int, k: Int): Int {
        val redBlue = ((c0 and 0xFF00FF) * (256 - k) + (c1 and 0xFF00FF) * k) ushr 8 and 0xFF00FF
        val green = ((c0 and 0x00FF00) * (256 - k) + (c1 and 0x00FF00) * k) ushr 8 and 0x00FF00
        return redBlue or green
    }

    /** How far the colour [c1] is from the colour [c0] made brighter by [light]: the sum of the differences of red, green and blue. */
    private fun apart(c0: Int, c1: Int, light: Int): Int =
        abs((c1 shr 16 and 0xFF) - (c0 shr 16 and 0xFF) - light) + abs((c1 shr 8 and 0xFF) - (c0 shr 8 and 0xFF) - light) + abs((c1 and 0xFF) - (c0 and 0xFF) - light)

    private const val OPAQUE = 0xFF shl 24
    /** A motion below this (pixels per step) moves nothing to see. */
    private const val AT_REST = 0.05f
    /** Two colours no farther apart than this are the same: the pixel is blended in place. */
    private const val SAME = 2
    /** Differences up to about this (the sum over the colours) are the pictures' noise, not a change. */
    private const val DOUBT = 12
}
