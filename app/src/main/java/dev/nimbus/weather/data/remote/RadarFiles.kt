/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/data/remote/RadarFiles.kt
 * The DWD's radar over a place out of the files of its open data server instead of its map service.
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


package dev.nimbus.weather.data.remote

/**
 * The DWD's radar over a place out of the files of its open data server: what a point request to
 * its map service tells, read from the stored composites the server hands out as they are.
 */
interface RadarFiles {
    /**
     * The nowcast: the time of its analysis and the mm of each 5 minutes by their times, as
     * [SpotSource.nowcast] reads them from the map service's answer; null: none there.
     */
    suspend fun nowcast(lat: Double, lon: Double): Pair<Long?, Map<Long, Double>>?

    /**
     * The measured 5-minute steps (RY, mm) from [from] to [to], by the times the map service
     * gives them ([SpotSource.series]); empty: no radar reaches the place; null: none there.
     */
    suspend fun measured(lat: Double, lon: Double, from: Long, to: Long): Map<Long, Double>?
}
