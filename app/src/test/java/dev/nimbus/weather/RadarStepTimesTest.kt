/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/RadarStepTimesTest.kt
 * A 5-minute step of the DWD's radar is named by its scan and stands for the 5 minutes from then on.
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


package dev.nimbus.weather

import dev.nimbus.weather.data.remote.JsonCodec
import dev.nimbus.weather.data.model.MinutelyPoint
import dev.nimbus.weather.data.model.RadarNow
import dev.nimbus.weather.data.remote.SpotSource
import dev.nimbus.weather.data.repo.NowWeather
import dev.nimbus.weather.data.repo.RadarAhead
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

/**
 * The DWD names a step by the time of its scan: the scan of 12:55 is the precipitation from
 * 12:55 to 13:00 and the last step of the hour to 13:00. The app keeps a step under the end of
 * its 5 minutes; quarter hours and hours are made of the steps that end in them.
 */
class RadarStepTimesTest {
    private val min = 60_000L

    private fun at(iso: String) = Instant.parse(iso).toEpochMilli()

    /** The map service's answer with a value at each of [scans] (hour:minute of 7 Dec 2026). */
    private fun answer(band: String, scans: Map<String, Double>) = JsonCodec.parseToJsonElement(
        scans.entries.joinToString(",", """{"features":[""", "]}") { (t, v) ->
            val run = if (band == "WN") ""","REFERENCE_TIME":"2026-12-07T12:00:00Z"""" else ""
            """{"properties":{"$band":$v,"TIME":"2026-12-07T$t:00Z"$run}}"""
        },
    )

    private fun scans(from: Int, to: Int, value: Double) = (from..to step 5).associate { "%02d:%02d".format(it / 60, it % 60) to value }

    /** Measured, analysed or computed ahead: the step named 12:55 is kept under 13:00. */
    @Test fun aStepIsKeptUnderTheEndOfItsFiveMinutes() {
        assertEquals(mapOf(at("2026-12-07T13:00:00Z") to 0.5), SpotSource.steps(answer("GRAY_INDEX", mapOf("12:55" to 0.5))))
        assertEquals(setOf(at("2026-12-07T13:00:00Z")), SpotSource.analysis(answer("DBZH", mapOf("12:55" to 23.0))).keys)
        val (issue, ahead) = SpotSource.nowcast(answer("WN", mapOf("12:55" to 23.0)))!!
        assertEquals(at("2026-12-07T12:00:00Z"), issue)
        assertEquals(setOf(at("2026-12-07T13:00:00Z")), ahead.keys)
    }

    /** The hour to 13:00 is the scans from 12:00 to 12:55: the scan of 13:00 belongs to the next hour. */
    @Test fun anHourIsMadeOfTheScansThatStartInIt() {
        val measured = scans(12 * 60 + 5, 12 * 60 + 55, 0.1) + mapOf("12:00" to 1.0, "13:00" to 2.0)
        val hours = SpotSource.hourly(emptyMap(), SpotSource.steps(answer("GRAY_INDEX", measured)))
        assertEquals(mapOf(at("2026-12-07T13:00:00Z") to 2.1), hours)
        val echoes = SpotSource.hourEchoes(SpotSource.analysis(answer("DBZH", scans(12 * 60, 12 * 60 + 55, 0.0) + mapOf("13:00" to 46.0))))
        assertEquals("the echo of 13:00 is not in the hour before", mapOf(at("2026-12-07T13:00:00Z") to 0.0), echoes)
    }

    /** The quarter hour to 13:15 is the scans of 13:00, 13:05 and 13:10. */
    @Test fun aQuarterHourIsMadeOfTheScansThatStartInIt() {
        val now = at("2026-12-07T13:02:00Z")
        val measured = SpotSource.steps(answer("GRAY_INDEX", scans(12 * 60, 12 * 60 + 55, 0.0)))
        val ahead = SpotSource.nowcast(answer("WN", scans(13 * 60, 13 * 60 + 10, 23.0) + scans(13 * 60 + 15, 13 * 60 + 25, -32.0)))!!.second
        val radar = RadarNow(at("2026-12-07T13:00:00Z"), 0.0, measured + ahead)
        val quarters = listOf("13:15", "13:30").map { MinutelyPoint(at("2026-12-07T$it:00Z"), 9.0) }
        val told = RadarAhead.minutely(quarters, radar, now)
        // three steps of 1 mm/h: 0.25 mm
        assertEquals(0.25, told[0].precipitation!!, 0.01)
        assertEquals(0.0, told[1].precipitation!!, 0.0)
    }

    /** The newest scan is there before its 5 minutes are over: a step ending up to 5 minutes after the look stands. */
    @Test fun theNewestStepMayEndAfterTheLook() {
        val now = at("2026-12-07T13:02:00Z")
        assertNotNull(NowWeather.radarValid(RadarNow(now + 3 * min, 0.0), now))
        assertNotNull(NowWeather.radarValid(RadarNow(now + 5 * min, 0.0), now))
        assertNull(NowWeather.radarValid(RadarNow(now + 6 * min, 0.0), now))
        assertNull(NowWeather.radarValid(RadarNow(now - 31 * min, 0.0), now))
    }
}
