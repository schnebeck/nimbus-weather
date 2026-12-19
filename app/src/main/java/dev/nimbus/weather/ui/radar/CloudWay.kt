/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/CloudWay.kt
 * The motion a pair of a view's satellite pictures is moved by, found where the clouds can be followed.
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

import android.graphics.Bitmap
import android.util.LruCache
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Finds the motion of a view's pairs of satellite pictures, pair after pair. A pair's motion is
 * measured where the clouds can be followed ([CloudReach]): in wide pictures around the view, a
 * short time apart from the pair's first picture on, or in the pair's own pictures where they
 * reach that far. Clouds too slow to show in the short time are measured over the pair's whole
 * time. What a pair found is weighed against the pairs before it ([CloudTrust]). A
 * pair with no pair before it - a loop's first, the one a jump leads to - has the pairs before
 * found first ([CloudTrust.runUp]), from pictures loaded for this alone.
 */
internal class CloudWay(
    /** The picture of an area at a time, loaded and unpacked for the motion alone; null: there is none. */
    private val alone: suspend (FieldGeo, Long) -> Bitmap?,
) {
    private val trust = CloudTrust()
    /** The wide pictures' pixels: those of a pair and of the pairs a row starts with. */
    private val wide = LruCache<String, IntArray>(8)

    /**
     * The motion from [pa] (the picture of [g] at [timeA]) to [pb] (at [timeB], [stepMs] later),
     * both taken [by] times coarser, in their pixels. A pair whose pictures to measure it by do
     * not come goes on along the way of the pairs before it.
     */
    suspend fun flow(g: FieldGeo, by: Int, stepMs: Long, timeA: Long, pa: IntArray, timeB: Long, pb: IntArray): Flow {
        val reach = CloudReach.area(g)
        val own = reach === g
        val w = if (own) CloudBetween.side(g.w, by) else reach.w
        val h = if (own) CloudBetween.side(g.h, by) else reach.h
        // the two pictures a pair is measured between: its own, or the wide ones a short time apart
        val gap = if (own) stepMs else CloudReach.gap(stepMs)
        suspend fun at(time: Long): IntArray? = when {
            !own -> wideAt(reach, time)
            time == timeA -> pa
            time == timeB -> pb
            else -> alone(g, time)?.let { coarse(it, w, h) }
        }
        // the name the pairs' memory knows a picture by: its area and time, how coarse it is taken, how far its neighbours are
        fun name(time: Long) = "${SatelliteLayer.key(reach, time)}/${if (own) by else 1}/$stepMs"
        val before = if (trust.cold(name(timeA))) CloudTrust.runUp(timeA, stepMs) else emptyList()
        val starts = before + timeA
        val times = starts.flatMap { listOf(it, it + gap, it + stepMs) }.distinct()
        val pictures = coroutineScope { times.map { t -> async { t to at(t) } }.map { it.await() } }.toMap()
        // what the pictures of [start] and [ms] later show, carried over the pair's whole time; null: one did not come
        fun measured(start: Long, ms: Long): Found? {
            val from = pictures[start] ?: return null
            val to = pictures[start + ms] ?: return null
            val found = CloudMotion.foundUpTo(from, to, w, h, CloudReach.maxShift(reach, ms) / (if (own) by else 1))
            return Found(found.flow.scaled(stepMs.toFloat() / ms), found.agreed, found.blocks)
        }
        var flow = Flow.still()
        for (start in starts) {
            val short = measured(start, gap)
            // nothing seen to move in the short time: slow clouds show over the pair's whole time
            val found = if (gap == stepMs || short != null && short.agreed > 0f) short else measured(start, stepMs) ?: short
            flow = trust.motion(name(start), name(start + stepMs), found, stepMs)
        }
        return if (own) flow else CloudReach.seen(flow, reach, g, by)
    }

    /** The pixels of the wide area's picture of [time]; null: it did not come. */
    private suspend fun wideAt(reach: FieldGeo, time: Long): IntArray? {
        val key = SatelliteLayer.key(reach, time)
        wide.get(key)?.let { return it }
        val picture = alone(reach, time) ?: return null
        if (picture.width != reach.w || picture.height != reach.h) return null
        return coarse(picture, reach.w, reach.h).also { wide.put(key, it) }
    }

    companion object {
        /** The picture's pixels at [w] x [h]: its own, or the means over the pixels each of them covers. */
        fun coarse(picture: Bitmap, w: Int, h: Int): IntArray = IntArray(w * h).also {
            val sized = if (picture.width == w && picture.height == h) picture else Bitmap.createScaledBitmap(picture, w, h, true)
            sized.getPixels(it, 0, w, 0, 0, w, h)
            if (sized !== picture) sized.recycle()
        }
    }
}
