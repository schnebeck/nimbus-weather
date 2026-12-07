/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/WnOverPlaceTest.kt
 * The nowcast over a place from the DWD's files, taken where the map service gives none.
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

import dev.nimbus.weather.data.remote.RadarFiles
import dev.nimbus.weather.data.remote.SpotSource
import dev.nimbus.weather.ui.radar.DwdFiles
import dev.nimbus.weather.ui.radar.DwdProjection
import dev.nimbus.weather.ui.radar.WnOverPlace
import dev.nimbus.weather.ui.radar.WnStep
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

/**
 * The cards of the hours ahead are current with the radar's nowcast over the place. The map
 * service computes it per request and may not answer within a try for hours; the same nowcast
 * lies in the files the radar map is drawn from. It is read from there; the map service is asked
 * only where the files bring none.
 */
class WnOverPlaceTest {
    private val min = 60_000L
    private val issue = Instant.parse("2026-11-24T19:20:00Z").toEpochMilli()
    private val files = DwdFileServer()
    private val map = MockWebServer()
    /** Whether the map service answers for the nowcast. */
    @Volatile private var mapAnswers = false
    private val nowcastAsked = AtomicInteger()

    @Before fun setUp() {
        DwdFiles.reset()
        DwdFiles.clock = { issue + 3 * min }
        map.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val ry = request.url.queryParameter("layers") == "dwd:RADOLAN-RY"
                if (ry) return MockResponse.Builder().code(200).body(features("GRAY_INDEX", (-12..0).map { issue + it * 5 * min to 0.0 })).build()
                nowcastAsked.incrementAndGet()
                if (!mapAnswers) return MockResponse.Builder().code(500).build()
                return MockResponse.Builder().code(200).body(features("WN", (0..24).map { issue + it * 5 * min to 30.0 }, issue)).build()
            }
        }
        map.start()
    }

    @After fun tearDown() {
        map.close()
        DwdFiles.reset()
        DwdFiles.clock = System::currentTimeMillis
    }

    private fun features(band: String, values: List<Pair<Long, Double>>, reference: Long? = null) = values.joinToString(",", """{"features":[""", "]}") { (t, v) ->
        val run = reference?.let { ""","REFERENCE_TIME":"${Instant.ofEpochMilli(it)}"""" }.orEmpty()
        """{"properties":{"$band":$v,"TIME":"${Instant.ofEpochMilli(t)}"$run}}"""
    }

    /** A place of the analysis with an echo, and its reflectivity there: found on a lattice over Germany. */
    private fun wetPlace(): Triple<Double, Double, Double> {
        val step = WnStep.read(wnFile())!!
        for (lat10 in 475..545) for (lon10 in 60..150) {
            val lat = lat10 / 10.0
            val lon = lon10 / 10.0
            val (col, row) = DwdProjection.cell(lat, lon)
            val dbz = step.dbz(row.toInt() * DwdProjection.COLS + col.toInt()) ?: continue
            if (dbz >= 20.0) return Triple(lat, lon, dbz)
        }
        throw AssertionError("no echo in the analysis")
    }

    /**
     * The analysis and the 24 steps of its nowcast, each the mm of its reflectivity in the place's
     * cell - out of one archive. A step stands for the 5 minutes from its time on and is keyed by
     * their end.
     */
    @Test fun theNowcastOverAPlaceIsReadFromTheFiles() = runBlocking {
        files.put(issue, wnFile(), newest = true)
        val (lat, lon, dbz) = wetPlace()
        val (run, steps) = WnOverPlace.nowcast(files.http, lat, lon)!!
        assertEquals(issue, run)
        assertEquals((1..25).map { issue + it * 5 * min }, steps.keys.sorted())
        assertTrue("$dbz dBZ", SpotSource.stepMm(dbz) > 0.0)
        for (mm in steps.values) assertEquals(SpotSource.stepMm(dbz), mm, 0.0)
        assertEquals("the archive whole, once: ${files.asked}", 1, files.asked.count { it == "composite_wn_20261124_1920.tar" })
    }

    /** No echo is a dry step; beyond the grid and where no radar reaches there is no nowcast. */
    @Test fun dryAndBeyondTheRadars() = runBlocking {
        files.put(issue, wnFile(), newest = true)
        val step = WnStep.read(wnFile())!!
        var dry: Pair<Double, Double>? = null
        var none: Pair<Double, Double>? = null
        for (lat10 in 460..560) for (lon10 in 20..170) {
            val (col, row) = DwdProjection.cell(lat10 / 10.0, lon10 / 10.0)
            if (col < 0 || row < 0 || col >= DwdProjection.COLS || row >= DwdProjection.ROWS) continue
            when (step.dbz(row.toInt() * DwdProjection.COLS + col.toInt())) {
                null -> none = none ?: (lat10 / 10.0 to lon10 / 10.0)
                WnStep.NO_ECHO -> dry = dry ?: (lat10 / 10.0 to lon10 / 10.0)
                else -> Unit
            }
        }
        val steps = WnOverPlace.nowcast(files.http, dry!!.first, dry.second)!!.second
        assertEquals(25, steps.size)
        assertTrue(steps.values.all { it == 0.0 })
        assertNull("no radar reaches there", WnOverPlace.nowcast(files.http, none!!.first, none.second))
        val before = files.asked.size
        assertNull("Madrid lies beyond the grid", WnOverPlace.nowcast(files.http, 40.4168, -3.7038))
        assertEquals("asked for nothing", before, files.asked.size)
    }

    /** The spot source with files that tell 0.25 mm a step of the nowcast ([filesAnswer]), counted in [read], and no measured steps. */
    private fun spot(read: AtomicInteger, filesAnswer: Boolean = true) = SpotSource(
        OkHttpClient(), wms = map.url("/wms").toString(),
        radarFiles = object : RadarFiles {
            override suspend fun nowcast(lat: Double, lon: Double): Pair<Long?, Map<Long, Double>>? {
                read.incrementAndGet()
                return if (filesAnswer) issue to (1..25).associate { issue + it * 5 * min to 0.25 } else null
            }

            override suspend fun measured(lat: Double, lon: Double, from: Long, to: Long): Map<Long, Double>? = null
        },
    )

    /** The nowcast over the place comes out of the files: the map service is not asked for it. */
    @Test fun theNowcastComesOutOfTheFiles() = runBlocking {
        mapAnswers = true
        val read = AtomicInteger()
        val radar = spot(read).radarNow(52.37, 9.73, issue + 3 * min)!!
        assertEquals(1, read.get())
        assertEquals(0, nowcastAsked.get())
        assertEquals(issue, radar.issue)
        val ahead = radar.steps.filterKeys { it > radar.time }
        assertEquals(24, ahead.size)
        assertTrue(ahead.values.all { it == 0.25 })
    }

    /** The files bring none (the server down): the map service's nowcast. */
    @Test fun withoutTheFilesTheMapServiceIsAsked() = runBlocking {
        mapAnswers = true
        val read = AtomicInteger()
        val radar = spot(read, filesAnswer = false).radarNow(52.37, 9.73, issue + 3 * min)!!
        assertEquals(1, read.get())
        assertEquals(1, nowcastAsked.get())
        // the measured scan of the analysis' time ends at issue + 5: the nowcast follows it
        assertEquals(issue + 5 * min, radar.time)
        assertEquals(SpotSource.stepMm(30.0), radar.steps.getValue(issue + 10 * min), 0.0)
        assertEquals(issue + 125 * min, radar.steps.keys.max())
    }
}
