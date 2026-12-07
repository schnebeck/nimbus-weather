/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/RyOverPlaceTest.kt
 * What the radars measured over a place is read from the DWD's files; the map service is the way where they bring none.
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
import dev.nimbus.weather.ui.radar.DwdProjection
import dev.nimbus.weather.ui.radar.Hdf5
import dev.nimbus.weather.ui.radar.RyOverPlace
import dev.nimbus.weather.ui.radar.RyStep
import dev.nimbus.weather.ui.radar.grid16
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

internal fun ryFile(): ByteArray = RyOverPlaceTest::class.java.classLoader!!.getResourceAsStream("fixtures/dwd_ry_2612071305.hdf5")!!.readBytes()

/**
 * What falls over the place now is what the DWD's radars measured there (RY). Its files lie on
 * the DWD's open data server, one for every 5 minutes on the radar map's grid; they are read, and
 * the map service is asked only where they bring none.
 */
class RyOverPlaceTest {
    private val min = 60_000L
    /** The fixture's 5 minutes end here; a load looks three minutes later. */
    private val end = Instant.parse("2026-12-07T13:05:00Z").toEpochMilli()
    private val now = end + 3 * min
    private val files = DwdFileServer()
    private val map = MockWebServer()
    private val mapAsked = AtomicInteger()
    /** The times the map service was last asked for. */
    @Volatile private var mapTimes: String? = null

    @Before fun setUp() {
        RyOverPlace.reset()
        map.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.url.queryParameter("layers") != "dwd:RADOLAN-RY") return MockResponse.Builder().code(500).build()
                mapAsked.incrementAndGet()
                mapTimes = request.url.queryParameter("time")
                val steps = (-12..0).joinToString(",") { """{"properties":{"GRAY_INDEX":0.5,"TIME":"${Instant.ofEpochMilli(end + it * 5 * min)}"}}""" }
                return MockResponse.Builder().code(200).body("""{"features":[$steps]}""").build()
            }
        }
        map.start()
    }

    @After fun tearDown() {
        map.close()
        RyOverPlace.reset()
    }

    private fun put(ends: Iterable<Long>) {
        for (e in ends) files.archives[RyOverPlace.url(e).substringAfterLast('/')] = ryFile()
    }

    /** A place of the fixture with precipitation, one without, and one no radar reaches: found on a lattice. */
    private fun places(): Triple<Pair<Double, Double>, Pair<Double, Double>, Pair<Double, Double>> {
        val step = RyStep.read(ryFile())!!
        var wet: Pair<Double, Double>? = null
        var dry: Pair<Double, Double>? = null
        var none: Pair<Double, Double>? = null
        for (lat20 in 920..1120) for (lon20 in 40..340) {
            val place = lat20 / 20.0 to lon20 / 20.0
            val (col, row) = DwdProjection.cell(place.first, place.second)
            if (col < 0 || row < 0 || col >= DwdProjection.COLS || row >= DwdProjection.ROWS) continue
            val mm = step.mm(row.toInt() * DwdProjection.COLS + col.toInt())
            when {
                mm == null -> none = none ?: place
                mm == 0.0 -> dry = dry ?: place
                mm >= 0.01 -> wet = wet ?: place
            }
        }
        return Triple(wet!!, dry!!, none!!)
    }

    private fun mmAt(place: Pair<Double, Double>): Double? {
        val (col, row) = DwdProjection.cell(place.first, place.second)
        return RyStep.read(ryFile())!!.mm(row.toInt() * DwdProjection.COLS + col.toInt())
    }

    /** The file names its members by links in headers of the second make; its numbers are a rate in hundredths of a mm per hour. */
    @Test fun theFileIsReadAsItsGroupsTell() {
        val h5 = Hdf5(ryFile())
        assertEquals(setOf("dataset1", "how", "what", "where"), h5.children(h5.root).keys)
        assertEquals(mapOf("gain" to 0.01, "offset" to 0.0, "nodata" to 65535.0, "undetect" to 0.0), h5.doubles(h5.path("dataset1/data1/what")))
        val grid = h5.grid16(h5.path("dataset1/data1/data"))
        assertEquals(DwdProjection.ROWS, grid.rows)
        assertEquals(DwdProjection.COLS, grid.cols)
        // col 229, row 279: 24.62 mm an hour are 2.0517 mm in 5 minutes
        assertEquals(2462, grid.at(279 * DwdProjection.COLS + 229))
        assertEquals(2.0517, RyStep.read(ryFile())!!.mm(279 * DwdProjection.COLS + 229)!!, 0.0)
    }

    /** A file cut short, or one of another grid, is no step. */
    @Test fun aFileCutShortOrOfAnotherMakeIsNoStep() {
        assertNull(RyStep.read(ryFile().copyOf(9_000)))
        assertNull(RyStep.read(ByteArray(4_096)))
    }

    /** The steps that end in the 65 minutes before the look, each keyed by its end: the file named 13:05 is the step of 13:05. */
    @Test fun theMeasuredStepsOverAPlaceAreReadFromTheFiles() = runBlocking {
        put((0..13).map { end - it * 5 * min })
        val (wet, dry, none) = places()
        val steps = RyOverPlace.measured(files.http, wet.first, wet.second, now - 65 * min, now)!!
        assertEquals((0..12).map { end - it * 5 * min }.sorted(), steps.keys.sorted())
        assertTrue(mmAt(wet)!! >= 0.01)
        for (mm in steps.values) assertEquals(mmAt(wet)!!, mm, 0.0)
        assertTrue(RyOverPlace.measured(files.http, dry.first, dry.second, now - 65 * min, now)!!.values.all { it == 0.0 })
        assertEquals("no radar reaches there: no step", emptyMap<Long, Double>(), RyOverPlace.measured(files.http, none.first, none.second, now - 65 * min, now))
        assertEquals("each file once for all three places: ${files.asked}", 13, files.asked.size)
        assertTrue(files.asked.none { it == "map" })
    }

    /** The file named 13:05 and the map service's step of 13:00 are the same 5 minutes: both are kept under 13:05. */
    @Test fun theFileAndTheMapServiceNameAStepAlike() = runBlocking {
        put(listOf(end))
        val (wet, _, _) = places()
        assertEquals(setOf(end), RyOverPlace.measured(files.http, wet.first, wet.second, now - 4 * min, now)!!.keys)
        val answer = """{"features":[{"properties":{"GRAY_INDEX":0.5,"TIME":"2026-12-07T13:00:00Z"}}]}"""
        assertEquals(mapOf(end to 0.5), SpotSource.steps(dev.nimbus.weather.data.remote.JsonCodec.parseToJsonElement(answer)))
    }

    /** The newest file is not there yet: the steps up to the one before. Neither of the two newest: the files tell nothing. */
    @Test fun theFilesLag() = runBlocking {
        val (wet, _, _) = places()
        put((1..13).map { end - it * 5 * min })
        val steps = RyOverPlace.measured(files.http, wet.first, wet.second, now - 65 * min, now)!!
        assertEquals(end - 5 * min, steps.keys.max())
        RyOverPlace.reset()
        files.archives.clear()
        put((2..13).map { end - it * 5 * min })
        assertNull(RyOverPlace.measured(files.http, wet.first, wet.second, now - 65 * min, now))
    }

    /** Beyond the grid nothing is asked for. */
    @Test fun beyondTheGrid() = runBlocking {
        put(listOf(end))
        assertNull("Madrid", RyOverPlace.measured(files.http, 40.4168, -3.7038, now - 65 * min, now))
        assertTrue(files.asked.isEmpty())
    }

    /** The spot source with files whose measured steps are [measured] (null: none; an exception where [fails]). */
    private fun spot(measured: Map<Long, Double>?, fails: Boolean = false) = SpotSource(
        OkHttpClient(), wms = map.url("/wms").toString(),
        radarFiles = object : RadarFiles {
            override suspend fun nowcast(lat: Double, lon: Double): Pair<Long?, Map<Long, Double>>? = null

            override suspend fun measured(lat: Double, lon: Double, from: Long, to: Long): Map<Long, Double>? {
                if (fails) throw java.io.IOException("the server is down in the test")
                return measured
            }
        },
    )

    /** What falls now comes out of the files: the map service is not asked for it. */
    @Test fun whatFallsNowComesOutOfTheFiles() = runBlocking {
        val radar = spot((0..12).associate { end - it * 5 * min to 0.25 }).radarNow(52.37, 9.73, now)!!
        assertEquals(0, mapAsked.get())
        assertEquals(end, radar.time)
        assertEquals(3.0, radar.mmPerHour, 0.0)
    }

    /** The files bring none, or their server fails: the map service's steps. */
    @Test fun withoutTheFilesTheMapServiceIsAsked() = runBlocking {
        val radar = spot(null).radarNow(52.37, 9.73, now)!!
        assertEquals(1, mapAsked.get())
        assertEquals(6.0, radar.mmPerHour, 0.0)
        // the scans asked for reach to the look: the newest one's 5 minutes end after it
        assertEquals("${Instant.ofEpochMilli(now - 70 * min)}/${Instant.ofEpochMilli(now)}", mapTimes)
        assertEquals(end + 5 * min, radar.time)
        assertEquals(radar, dev.nimbus.weather.data.repo.NowWeather.radarValid(radar, now))
        assertEquals(6.0, spot(null, fails = true).radarNow(52.37, 9.73, now)!!.mmPerHour, 0.0)
        assertEquals(2, mapAsked.get())
    }

    /** No radar reaches the place in the files: no value of the DWD's, and the map service is not asked for one. */
    @Test fun noRadarOverThePlace() = runBlocking {
        assertNull(spot(emptyMap()).radarNow(52.37, 9.73, now))
        assertEquals(0, mapAsked.get())
    }
}
