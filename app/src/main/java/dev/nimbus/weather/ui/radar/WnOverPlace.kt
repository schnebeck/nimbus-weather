/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/WnOverPlace.kt
 * The DWD's nowcast over a place, read from the files of its open data server.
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

import dev.nimbus.weather.data.remote.SpotSource
import okhttp3.OkHttpClient

/**
 * The DWD's nowcast over a place out of the files the radar map is drawn from ([DwdFiles]): the
 * archive of the newest analysis whole - the analysis and the 24 steps of its nowcast, about
 * 1 MB, fetched once for all places - and of each step the reflectivity in the place's cell. The
 * same product as the map service's nowcast layer and read as its answer is
 * ([SpotSource.stepMm]); the server hands out stored files and answers at once, where the map
 * service computes every answer.
 */
internal object WnOverPlace {
    private const val STEP_MS = 5 * 60_000L
    /** The nowcast's steps after its analysis: two hours. */
    private const val STEPS = 24

    /**
     * The nowcast over [lat]/[lon]: the time of the newest analysis and the mm of each 5 minutes
     * by their ends, from the analysis on - a step's 5 minutes begin at the time it is named by
     * ([SpotSource.SCAN_TO_END_MS]); null outside the grid, where no radar reaches, or
     * without the files. A failing connection is an exception.
     */
    suspend fun nowcast(http: OkHttpClient, lat: Double, lon: Double): Pair<Long?, Map<Long, Double>>? {
        val (col, row) = DwdProjection.cell(lat, lon)
        if (col < 0 || row < 0 || col >= DwdProjection.COLS || row >= DwdProjection.ROWS) return null
        val cell = row.toInt() * DwdProjection.COLS + col.toInt()
        val issue = DwdFiles.latest(http) ?: return null
        // the nowcast's steps first: they fetch the archive whole, the analysis is its first file then
        val ahead = (1..STEPS).map { RadarFrame(issue + it * STEP_MS, true, issue, null) }
        val steps = HashMap<Long, Double>()
        for (frame in ahead + RadarFrame(issue, false, null, null)) {
            val dbz = DwdFiles.step(http, frame)?.dbz(cell) ?: continue
            steps[frame.time + SpotSource.SCAN_TO_END_MS] = SpotSource.stepMm(dbz)
        }
        return if (steps.isEmpty()) null else issue to steps
    }
}

/** The DWD's radar over a place out of its files: the nowcast ([WnOverPlace]) and the measured steps ([RyOverPlace]). */
class DwdRadarFiles(private val http: OkHttpClient) : dev.nimbus.weather.data.remote.RadarFiles {
    override suspend fun nowcast(lat: Double, lon: Double): Pair<Long?, Map<Long, Double>>? = WnOverPlace.nowcast(http, lat, lon)

    override suspend fun measured(lat: Double, lon: Double, from: Long, to: Long): Map<Long, Double>? = RyOverPlace.measured(http, lat, lon, from, to)
}
