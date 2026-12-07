/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/RyOverPlace.kt
 * The precipitation the DWD's radars measured over a place, read from the files of its open data server.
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

import dev.nimbus.weather.data.remote.getFilePart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * The precipitation the DWD's radars measured over a place, out of the RY composite's files: one
 * file of 20 to 30 kB for every 5 minutes, on the grid of the radar map ([DwdProjection]), named
 * by the end of its 5 minutes and there some 20 seconds after it. The server hands out stored
 * files; the files fetched last are kept, so the places of a load and the next loads share them.
 *
 * A step is keyed by the start of its 5 minutes - the time of its scan, which is the time the
 * map service gives the same step and the nowcast its analysis.
 */
internal object RyOverPlace {
    @Volatile var base = "https://opendata.dwd.de/weather/radar/radolan/ry"
    private const val STEP_MS = 5 * 60_000L
    private const val TIMEOUT_S = 15L
    /** The files kept: more than an hour of them. */
    private const val KEPT = 16
    private val stamp = DateTimeFormatter.ofPattern("yyMMddHHmm").withZone(ZoneOffset.UTC)
    private val fetching = InFlight<Long, ByteArray?>()
    private val kept = object : LinkedHashMap<Long, ByteArray>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, ByteArray>): Boolean = size > KEPT
    }

    /** The file of the 5 minutes ending at [end]. */
    fun url(end: Long): String = "$base/raa01-ry_10000-${stamp.format(Instant.ofEpochMilli(end))}-dwd---bin.hdf5"

    /**
     * The measured steps over [lat]/[lon] that start from [from] to [to] (now): the mm of each 5
     * minutes by their starts, a step without data over the place left out. Null outside the
     * grid, and where neither of the two newest files is there - the files lag, or the server
     * has none. A failing connection is an exception.
     */
    suspend fun measured(http: OkHttpClient, lat: Double, lon: Double, from: Long, to: Long): Map<Long, Double>? {
        val (col, row) = DwdProjection.cell(lat, lon)
        if (col < 0 || row < 0 || col >= DwdProjection.COLS || row >= DwdProjection.ROWS) return null
        val cell = row.toInt() * DwdProjection.COLS + col.toInt()
        val newest = to / STEP_MS * STEP_MS
        val ends = generateSequence(newest) { it - STEP_MS }.takeWhile { it - STEP_MS >= from }.toList()
        val read = coroutineScope {
            ends.map { end -> async { end to file(http, end)?.let { f -> withContext(RadarDecode.decoding) { RyStep.read(f) } } } }.awaitAll()
        }
        if (read.take(2).all { it.second == null }) return null
        val steps = HashMap<Long, Double>()
        for ((end, step) in read) {
            val mm = step?.mm(cell) ?: continue
            steps[end - STEP_MS] = mm
        }
        return steps
    }

    /** The file ending at [end]: a kept one, or fetched - once for all who ask at the same time; null: the server has none. */
    private suspend fun file(http: OkHttpClient, end: Long): ByteArray? = keptFile(end) ?: fetching.get(end) {
        keptFile(end) ?: http.getFilePart(url(end), 0, null, TIMEOUT_S)?.also { keep(end, it) }
    }

    @Synchronized private fun keptFile(end: Long): ByteArray? = kept[end]

    @Synchronized private fun keep(end: Long, file: ByteArray) {
        kept[end] = file
    }

    /** For tests: nothing kept. */
    @Synchronized fun reset() = kept.clear()
}
