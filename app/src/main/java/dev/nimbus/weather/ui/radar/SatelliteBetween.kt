/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/SatelliteBetween.kt
 * The satellite pictures between two of the service's while the radar plays: prepared and drawn.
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Draws the pictures between two satellite pictures with the clouds moved ([CloudBetween]). A pair
 * of pictures is prepared off the main thread - their pixels, as coarse as the device's budget for
 * a picture asks ([MotionChoice.budget]), and the clouds' motion from one to the other
 * ([CloudMotion]) -, the pair after the shown one ahead of its turn. A motion that is not
 * believed ([CloudTrust]) moves nothing: that pair's pictures are blended. While a pair shows,
 * every beat asks for its picture; a worker draws the latest one asked for and hands it to [show]
 * on the main thread. Whether a pair is moved at all decides [MotionChoice].
 */
internal class SatelliteBetween(
    /** Runs on the main thread (the map's). */
    private val scope: CoroutineScope,
    /** Puts a drawn picture of the area on the map. */
    private val show: (FieldGeo, Bitmap) -> Unit,
) {
    /** Wanted (the setting) and fitting the device. */
    var wanted = true
    /** How long a pair of pictures shows at the playback's pace (ms). */
    var pairMs = 0f
    /**
     * The radar has its loop loaded: from then on the time a picture takes says how fast the
     * device is. While the loop loads, all cores are busy with it and every picture is slow.
     */
    @Volatile var steady = false
    private val choice = MotionChoice()
    /** The pixels of the pair shown and of the picture after it. */
    private val pixels = LruCache<String, IntArray>(3)
    /** The motion of the pairs: small, a loop's worth of them stays. */
    private val drifts = LruCache<String, Drift>(64)
    private val preparing = ConcurrentHashMap.newKeySet<String>()
    private val trust = CloudTrust()
    /** The pairs are prepared one after the other, as they were asked for: each knows what the one before found. */
    private val inTurn = Mutex()
    private val asked = Channel<Ask>(Channel.CONFLATED)
    private var worker: Job? = null
    /** The pair whose pictures go on the map; null while the pictures are blended in place. */
    private var moving: String? = null
    /** The last picture asked for: its pair and how far through it. */
    private var lastPair: String? = null
    private var lastF = 0f
    private var out = IntArray(0)
    private val drawn = arrayOfNulls<Bitmap>(2)
    private var flip = 0
    private var count = 0

    private class Ask(val g: FieldGeo, val pair: String, val keyA: String, val keyB: String, val f: Float)

    /**
     * The picture the share [f] of the way from [a] to [b] is asked for; false: the pair is not
     * moved (the motion off or not ready in time) - the two are to be blended in place.
     */
    fun moved(g: FieldGeo, keyA: String, a: Bitmap, keyB: String, b: Bitmap, stepMs: Long, f: Float): Boolean {
        val by = CloudBetween.coarser(g.w, g.h, choice.budget)
        val pair = "$keyA>$keyB/$by"
        val ready = prepared(g, keyA, a, keyB, b, stepMs)
        moving = if (ready != null && choice.moves(pair, ready, f)) pair else null
        if (moving == null) {
            lastPair = null
            return false
        }
        // the same picture as the last one asked for (the playback waits): it is there
        if (pair == lastPair && f == lastF) return true
        lastPair = pair
        lastF = f
        if (worker == null) worker = scope.launch(Dispatchers.Default) { for (ask in asked) draw(ask) }
        asked.trySend(Ask(g, pair, "$keyA/$by", "$keyB/$by", f))
        return true
    }

    /** The pair after the shown one, prepared before its turn. */
    fun ahead(g: FieldGeo, keyA: String, a: Bitmap, keyB: String, b: Bitmap, stepMs: Long) {
        prepared(g, keyA, a, keyB, b, stepMs)
    }

    /** Nothing moves (standing, or no satellite to see): a picture still being drawn is not shown. */
    fun rest() {
        moving = null
        lastPair = null
    }

    /**
     * Is the pair ready to be moved - else it is being prepared; null: it is not moved at all
     * (the motion off, the pair too short to show it, or a picture not of the area's size).
     */
    private fun prepared(g: FieldGeo, keyA: String, a: Bitmap, keyB: String, b: Bitmap, stepMs: Long): Boolean? {
        if (!wanted || !choice.holds || pairMs < MotionChoice.MIN_PAIR_MS) return null
        if (listOf(a, b).any { it.width != g.w || it.height != g.h }) return null
        val by = CloudBetween.coarser(g.w, g.h, choice.budget)
        val pair = "$keyA>$keyB/$by"
        if (drifts.get(pair) != null && pixels.get("$keyA/$by") != null && pixels.get("$keyB/$by") != null) return true
        if (preparing.add(pair)) scope.launch {
            withContext(Dispatchers.Default) {
                inTurn.withLock {
                    val w = CloudBetween.side(g.w, by)
                    val h = CloudBetween.side(g.h, by)
                    val pa = pixelsOf("$keyA/$by", a, w, h)
                    val pb = pixelsOf("$keyB/$by", b, w, h)
                    if (drifts.get(pair) == null) drifts.put(pair, drift(g, by, stepMs, keyA, keyB, pa, pb, w, h))
                }
            }
            preparing.remove(pair)
        }
        return false
    }

    /**
     * What moves the pair from [pa] to [pb] ([w] x [h], [by] times coarser than the area [g]): the
     * motion the two show where it is believed - the pair before is known by the picture it ended
     * with and the distance in time -, and the change of the day's light between them.
     */
    private fun drift(g: FieldGeo, by: Int, stepMs: Long, keyA: String, keyB: String, pa: IntArray, pb: IntArray, w: Int, h: Int): Drift {
        val found = CloudMotion.found(pa, pb, w, h, maxShift(g, stepMs) / by)
        val flow = trust.motion("$keyA/$by/$stepMs", "$keyB/$by/$stepMs", found)
        return Drift(w, h, flow, CloudLight(pa, pb, w, h, CloudLight.window(g.pxKm * by)))
    }

    /** The picture's pixels at [w] x [h]: its own, or the means over the pixels each of them covers. */
    private fun pixelsOf(key: String, picture: Bitmap, w: Int, h: Int): IntArray = pixels.get(key) ?: IntArray(w * h).also {
        val sized = if (picture.width == w && picture.height == h) picture else Bitmap.createScaledBitmap(picture, w, h, true)
        sized.getPixels(it, 0, w, 0, 0, w, h)
        if (sized !== picture) sized.recycle()
        pixels.put(key, it)
    }

    private suspend fun draw(ask: Ask) {
        val a = pixels.get(ask.keyA) ?: return
        val b = pixels.get(ask.keyB) ?: return
        val drift = drifts.get(ask.pair) ?: return
        val began = System.nanoTime()
        val w = drift.w
        val h = drift.h
        if (a.size != w * h || b.size != w * h) return
        if (out.size != w * h) out = IntArray(w * h)
        CloudBetween.picture(a, b, drift, ask.f, out)
        val bmp = drawn[flip]?.takeIf { it.width == w && it.height == h } ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { drawn[flip] = it }
        bmp.setPixels(out, 0, w, 0, 0, w, h)
        flip = 1 - flip
        val ms = (System.nanoTime() - began) / 1_000_000f
        if (dev.nimbus.weather.BuildConfig.DEBUG && count++ % 40 == 0) android.util.Log.d("NimbusSatellite", "between ${w}x$h %.1f ms".format(java.util.Locale.ROOT, ms))
        val held = choice.holds
        val budget = choice.budget
        if (steady) choice.drawn(ms)
        if (dev.nimbus.weather.BuildConfig.DEBUG && (held != choice.holds || budget != choice.budget)) android.util.Log.d("NimbusSatellite", "too slow (%.1f ms): holds ${choice.holds}, budget ${choice.budget}".format(java.util.Locale.ROOT, ms))
        if (held && !choice.holds) dev.nimbus.weather.util.ActivityLog.note("satellite: the clouds are blended, moving them took too long on this device")
        withContext(Dispatchers.Main) { if (moving == ask.pair) show(ask.g, bmp) }
    }

    companion object {
        /** The fastest clouds looked for (km/h). */
        private const val MAX_KMH = 150.0

        /** The largest motion to look for between two pictures [stepMs] apart, in pixels of the area [g]. */
        fun maxShift(g: FieldGeo, stepMs: Long) = (MAX_KMH * stepMs / 3_600_000.0 / g.pxKm).toFloat().coerceAtLeast(2f)
    }
}
