/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/RadarAheadTest.kt
 * The next two hours by the radar over the place: its nowcast read, and put in the model's place in the
 * 15-minute steps and the hours it covers.
 *
 *   Copyright (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
 *   Produced by Thorsten Schnebeck - the idea, the decisions, the testing.
 *   Written by Anthropic Claude Opus 5.5 - AI generated content.
 *
 *   Free software under the GNU General Public License, version 3 or later.
 *   There is no warranty, to the extent permitted by law. The full text is in
 *   LICENSES/GPL-3.0-or-later.txt.
 *
 * SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
 * SPDX-FileContributor: Anthropic Claude Opus 5.5 (AI generated content)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package dev.nimbus.weather

import dev.nimbus.weather.data.model.Condition
import dev.nimbus.weather.data.model.DataPart
import dev.nimbus.weather.data.model.HourlyPoint
import dev.nimbus.weather.data.model.MinutelyPoint
import dev.nimbus.weather.data.model.Place
import dev.nimbus.weather.data.model.RadarNow
import dev.nimbus.weather.data.model.Settings
import dev.nimbus.weather.data.model.SourceKind
import dev.nimbus.weather.data.model.WeatherData
import dev.nimbus.weather.data.remote.BrightSkySource
import dev.nimbus.weather.data.remote.CommunitySource
import dev.nimbus.weather.data.remote.JsonCodec
import dev.nimbus.weather.data.remote.OpenMeteoSource
import dev.nimbus.weather.data.remote.PollenSource
import dev.nimbus.weather.data.remote.SpotSource
import dev.nimbus.weather.data.repo.NowWeather
import dev.nimbus.weather.data.repo.RadarAhead
import dev.nimbus.weather.ui.main.lookBackPoints
import dev.nimbus.weather.ui.main.toMeteo
import dev.nimbus.weather.data.repo.WeatherRepository
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

/**
 * The DWD's nowcast (WN: reflectivity every 5 minutes, two hours from each analysis) at the place
 * takes the model's place for the hours it covers – with the radar's measured steps of the hour
 * already running. Where a stretch lacks a step, the model stays.
 */
class RadarAheadTest {
    private val min = 60_000L
    private val hour = 60 * min
    /** 14:20 UTC: the running hour ends at 15:00. */
    private val t0 = Instant.parse("2026-10-14T14:00:00Z").toEpochMilli()
    private val now = t0 + 20 * min

    /** Light rain about 1 mm/h is 23 dBZ; 8 dBZ is the weakest echo counted, below it nothing. */
    @Test fun rainFromReflectivity() {
        assertEquals(1.0, SpotSource.rate(23.0), 0.01)
        assertEquals(0.0, SpotSource.rate(7.9), 0.0)
        assertTrue(SpotSource.rate(8.0) > 0.0)
        assertEquals(0.0, SpotSource.rate(-64.0), 0.0)
        // heavy: 46 dBZ about 27 mm/h
        assertEquals(27.3, SpotSource.rate(46.0), 0.3)
    }

    /**
     * The answer as the DWD gives it (recorded at Groß Düngen, 14 Oct 2026, dry), and with rain:
     * the step named 05:25 stands for the 5 minutes from then on and is kept under their end.
     */
    @Test fun theNowcastIsRead() {
        fun feature(time: String, dbz: Double) =
            """{"type":"Feature","geometry":null,"properties":{"WN_ANALYSIS":$dbz,"TIME":"$time","REFERENCE_TIME":"2026-10-14T05:20:00Z"}}"""
        val json = """{"type":"FeatureCollection","features":[${feature("2026-10-14T05:25:00Z", -64.0029296875)},${feature("2026-10-14T05:30:00Z", 23.0)}]}"""
        val (issue, steps) = SpotSource.nowcast(JsonCodec.parseToJsonElement(json))!!
        assertEquals(Instant.parse("2026-10-14T05:20:00Z").toEpochMilli(), issue)
        assertEquals(setOf("2026-10-14T05:30:00Z", "2026-10-14T05:35:00Z").map { Instant.parse(it).toEpochMilli() }.toSet(), steps.keys)
        assertEquals(0.0, steps.getValue(Instant.parse("2026-10-14T05:30:00Z").toEpochMilli()), 0.0)
        // 1 mm/h for 5 minutes
        assertEquals(1.0 / 12, steps.getValue(Instant.parse("2026-10-14T05:35:00Z").toEpochMilli()), 0.001)
        assertNull(SpotSource.nowcast(JsonCodec.parseToJsonElement("""{"type":"FeatureCollection","features":[]}""")))
    }

    /**
     * Steps from 14:05 to 16:15: dry until 15:00 (measured to 14:15, the nowcast after), 1 mm/h
     * from 15:05 to 16:00, nothing known after 16:15.
     */
    private fun radar(): RadarNow {
        val steps = (1..27).associate { k -> val t = t0 + k * 5 * min; t to (if (t > t0 + hour && t <= t0 + 2 * hour) 1.0 / 12 else 0.0) }
        return RadarNow(t0 + 15 * min, 0.0, steps, issue = t0 + 15 * min)
    }

    private fun hourOf(end: Long, c: Condition, mm: Double, chance: Double) =
        HourlyPoint(end, 12.0, condition = c, isDay = true, precipitation = mm, precipitationProbability = chance, cloudCover = 95.0, sunshine = 0.0)

    /** The model's hours: rain until 15:00, dry 15–16, rain 16–17 – the radar the other way round until 16:00. */
    private val model = listOf(
        hourOf(t0, Condition.RAIN, 1.2, 80.0),
        hourOf(t0 + hour, Condition.RAIN, 2.0, 90.0),
        hourOf(t0 + 2 * hour, Condition.CLOUDY, 0.0, 10.0),
        hourOf(t0 + 3 * hour, Condition.RAIN, 1.5, 70.0),
    )

    @Test fun theHoursByTheRadar() {
        val hours = RadarAhead.hours(model, radar(), now).associateBy { it.time }
        // the hour over: as it was
        assertEquals(model[0], hours.getValue(t0))
        // the running hour (14–15 h): the radar's measured steps and its nowcast – dry, no rain symbol
        val running = hours.getValue(t0 + hour)
        assertEquals(0.0, running.precipitation!!, 0.0)
        assertEquals(Condition.CLOUDY, running.condition)
        assertNull(running.precipitationProbability)
        assertTrue(running.radar)
        // the model's chance kept apart: the day chart's line runs on with it, no gap at the radar's hours
        assertEquals(90.0, running.modelChance!!, 0.0)
        assertEquals(90.0, running.toMeteo().precipitationChance!!, 0.0)
        assertEquals(listOf(80.0, 90.0, 10.0, 70.0), RadarAhead.hours(model, radar(), now).map { it.toMeteo().precipitationChance })
        // 15–16 h: 1 mm by the nowcast where the model had it dry
        val next = hours.getValue(t0 + 2 * hour)
        assertEquals(1.0, next.precipitation!!, 0.01)
        assertEquals(Condition.RAIN, next.condition)
        assertTrue(next.radar)
        // 16–17 h: the nowcast ends at 16:15 – the model's hour stays, with its chance
        assertEquals(model[3], hours.getValue(t0 + 3 * hour))
        assertFalse(hours.getValue(t0 + 3 * hour).radar)
    }

    /** The 15-minute steps likewise: the radar's quarter hours where it has all three steps. */
    @Test fun theQuartersByTheRadar() {
        val points = (0..12).map { k -> MinutelyPoint(t0 + k * 15 * min, 0.4) }
        val q = RadarAhead.minutely(points, radar(), now).associateBy { it.time }
        // over before now: the model's as they were
        assertEquals(0.4, q.getValue(t0).precipitation, 0.0)
        // 14:30 (14:15–14:30): dry by the radar
        assertEquals(0.0, q.getValue(t0 + 30 * min).precipitation, 0.0)
        // 15:15: a quarter of 1 mm/h
        assertEquals(0.25, q.getValue(t0 + 75 * min).precipitation, 0.01)
        // 16:30: beyond the nowcast
        assertEquals(0.4, q.getValue(t0 + 150 * min).precipitation, 0.0)
    }

    /** A radar answer older than half an hour tells nothing of the hours to come. */
    @Test fun anOldNowcastTellsNothing() {
        assertEquals(model, RadarAhead.hours(model, radar(), t0 + 46 * min))
    }

    /**
     * The look-back today: its hours to come by the radar as the weather page's – the hours over
     * keep what was measured and expected, the hour beyond the nowcast the model's.
     */
    @Test fun theLookBackTodayByTheRadar() {
        val zone = java.time.ZoneOffset.UTC
        fun modelled(c: Condition, mm: Double) =
            dev.nimbus.weather.data.remote.HistoryHour.Modelled(12.0, mm, 10.0, 20.0, 0.0, c, true, chance = 80.0)
        val measured = dev.nimbus.weather.data.remote.HistoryHour.Measured(11.5, 0.4, 9.0, 18.0, 200.0, 0.0, 100.0, Condition.DRIZZLE)
        val hours = model.map { m ->
            dev.nimbus.weather.data.remote.HistoryHour(m.time, measured.takeIf { m.time <= now }, modelled(m.condition, m.precipitation!!))
        }
        val day = dev.nimbus.weather.data.remote.HistoryDay(java.time.LocalDate.of(2026, 10, 14), hours)
        val history = dev.nimbus.weather.data.remote.History(listOf(day), "Alfeld", 17.4, "icon_seamless", zone, now)
        val ahead = RadarAhead.history(history, radar(), now)
        val byTime = ahead.days.single().hours.associateBy { it.time }
        // over: as it was, measured and expected
        assertEquals(hours[0], byTime.getValue(t0))
        // the running hour and the next by the radar, the model's chance kept for the chart's line
        assertEquals(0.0, byTime.getValue(t0 + hour).model!!.precipitation!!, 0.0)
        assertEquals(Condition.CLOUDY, byTime.getValue(t0 + hour).model!!.condition)
        assertEquals(80.0, byTime.getValue(t0 + hour).model!!.chance!!, 0.0)
        assertEquals(1.0, byTime.getValue(t0 + 2 * hour).model!!.precipitation!!, 0.01)
        assertEquals(Condition.RAIN, byTime.getValue(t0 + 2 * hour).model!!.condition)
        // beyond the nowcast: the model's
        assertEquals(hours[3], byTime.getValue(t0 + 3 * hour))
        // the charts' hours alike
        assertEquals(ahead.days.single().hours, ahead.allHours)
        // as the chart shows it: the radar's amount as the forecast's bar, the model's chance on the line
        val point = ahead.lookBackPoints(ahead.days.single(), t0 - hour).first { it.time == t0 + 2 * hour }
        assertEquals(1.0, point.precipitation!!, 0.01)
        assertEquals(80.0, point.compare!!.chanceF!!, 0.0)
        // an old radar answer changes nothing
        assertEquals(history, RadarAhead.history(history, radar(), t0 + 46 * min))
    }

    // ---- the load

    private val server = MockWebServer()
    private var nowcastFails = false
    /** How many of the nowcast's requests the service fails before it answers (as one of its servers does). */
    private var nowcastFailsFirst = 0
    private var nowcastAsked = 0
    private var ryFails = false
    // the Bright Sky fixture: Berlin-Tempelhof, 5.8 km, dry at 20:30 UTC
    private val fixtureNow = Instant.parse("2026-09-28T20:45:00Z").toEpochMilli()
    private val berlin = Place("b", "Berlin", latitude = 52.52, longitude = 13.40)

    private fun features(times: List<Long>, key: String, value: Double) = times.joinToString(",", "{\"type\":\"FeatureCollection\",\"features\":[", "]}") { t ->
        """{"type":"Feature","properties":{"$key":$value,"TIME":"${Instant.ofEpochMilli(t)}","REFERENCE_TIME":"${Instant.ofEpochMilli(fixtureNow - 5 * min)}"}}"""
    }

    @Before fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.url
                val layer = url.queryParameter("layers").orEmpty()
                return when {
                    // RY: dry for the last hour; WN: 46 dBZ for two hours
                    url.encodedPath == "/radar" && layer.endsWith("RY") && ryFails -> MockResponse.Builder().code(500).build()
                    url.encodedPath == "/radar" && layer.endsWith("RY") ->
                        MockResponse.Builder().code(200).body(features((0..12).map { fixtureNow - 5 * min - it * 5 * min }, "GRAY_INDEX", 0.0)).build()
                    url.encodedPath == "/radar" && nowcastFails -> MockResponse.Builder().code(500).build()
                    url.encodedPath == "/radar" && synchronized(this) { ++nowcastAsked } <= nowcastFailsFirst ->
                        MockResponse.Builder().code(200).body(SERVICE_EXCEPTION).build()
                    url.encodedPath == "/radar" ->
                        MockResponse.Builder().code(200).body(features((0..24).map { fixtureNow + it * 5 * min }, "WN_ANALYSIS", 46.0)).build()
                    url.encodedPath == "/v1/forecast" -> MockResponse.Builder().code(200)
                        .body(Fixtures.text("openmeteo_best.json").replace("\"elevation\":524.0", "\"elevation\":34.0")).build()
                    url.encodedPath == "/current_weather" -> MockResponse.Builder().code(200).body(Fixtures.text("brightsky_current.json")).build()
                    url.encodedPath == "/alerts" -> MockResponse.Builder().code(200).body("""{"alerts":[]}""").build()
                    else -> MockResponse.Builder().code(404).build()
                }
            }
        }
        server.start()
    }

    @After fun tearDown() = server.close()

    private fun load(previous: WeatherData? = null, place: Place = berlin): WeatherData = runBlocking {
        val http = OkHttpClient()
        val base = server.url("/").toString().trimEnd('/')
        WeatherRepository(
            OpenMeteoSource(http, base, base, base), BrightSkySource(http, base), CommunitySource(http, base),
            PollenSource(http, "$base/pollen.json", "$base/wms", base),
            clock = { fixtureNow }, spot = SpotSource(http, wms = "$base/radar"),
        ).load(place, Settings(), previous = previous, refresh = setOf(DataPart.FORECAST))
    }

    /** Heavy rain in the nowcast: the next hour by it, the source named. */
    @Test fun theLoadTakesTheNowcast() {
        val data = load()
        val next = data.hourly.first { it.time > fixtureNow + 15 * min }
        assertTrue(next.radar)
        assertEquals(Condition.HEAVY_RAIN, next.condition)
        assertTrue(data.sources.any { it.kind == SourceKind.RADAR_NOWCAST })
        // dry now by the radar's measured steps
        assertEquals(0.0, data.radarNow!!.mmPerHour, 0.0)
    }

    /** Without the nowcast, what falls now still counts – the hours stay the model's. */
    @Test fun withoutTheNowcastTheNowStill() {
        nowcastFails = true
        val data = load()
        assertTrue(data.radarNow != null)
        assertTrue(data.hourly.none { it.radar && it.time > fixtureNow + hour })
        assertTrue(data.sources.none { it.kind == SourceKind.RADAR_NOWCAST })
        assertEquals(0.0, data.radarNow!!.mmPerHour, 0.0)
        assertTrue(data.radarNow!!.steps.keys.all { it <= data.radarNow!!.time })
    }

    /**
     * One of the service's servers answers the nowcast with an exception instead of the values:
     * asked again, the next one answers – the hours by the nowcast.
     */
    @Test fun theNowcastAskedAgain() {
        nowcastFailsFirst = 2
        val data = load()
        assertEquals(3, nowcastAsked)
        val next = data.hourly.first { it.time > fixtureNow + 15 * min }
        assertTrue(next.radar)
        assertEquals(Condition.HEAVY_RAIN, next.condition)
    }

    /**
     * The same place loaded again while the nowcast fails: the hours ahead stay the last nowcast's –
     * not the model's with this load and the radar's with the next.
     */
    @Test fun theSamePlaceShowsTheSameHoursWhenTheNowcastFails() {
        val before = load()
        nowcastFails = true
        val after = load(previous = before)
        assertEquals(before.hourly.map { it.time to it.condition }, after.hourly.map { it.time to it.condition })
        assertEquals(before.minutely.map { it.precipitation }, after.minutely.map { it.precipitation })
        assertTrue(after.sources.any { it.kind == SourceKind.RADAR_NOWCAST })
        // shown, but not current: the cards of the hours ahead yellow (the others green), asked again soon
        assertTrue(DataPart.NOWCAST !in before.stale)
        assertTrue(DataPart.NOWCAST in after.stale)
        assertEquals(before.fetchedAt(DataPart.NOWCAST), after.fetchedAt(DataPart.NOWCAST))
        for (card in listOf("hourly", "daily", "precip")) assertEquals(card, dev.nimbus.weather.ui.components.CardStatus.STALE, dev.nimbus.weather.ui.main.cardStatus(card, after.stale))
        assertEquals(dev.nimbus.weather.ui.components.CardStatus.FRESH, dev.nimbus.weather.ui.main.cardStatus("pressure", after.stale))
        // the next load with the nowcast back: current again
        nowcastFails = false
        val again = load(previous = after)
        assertTrue(DataPart.NOWCAST !in again.stale)
        assertEquals(dev.nimbus.weather.ui.components.CardStatus.FRESH, dev.nimbus.weather.ui.main.cardStatus("hourly", again.stale))
    }

    /** A load with its own nowcast: the part current, fetched with the forecast. */
    @Test fun theNowcastPartIsCurrent() {
        val data = load()
        assertTrue(DataPart.NOWCAST !in data.stale)
        assertEquals(fixtureNow, data.fetchedAt(DataPart.NOWCAST))
    }

    /** "My location" a few hundred metres on, the radar not answering at all: the last answer stands. */
    @Test fun myLocationAFewMetresOnKeepsTheRadar() {
        val here = berlin.copy(id = "current", isCurrentLocation = true)
        val before = load(place = here)
        ryFails = true
        val moved = load(previous = before, place = here.copy(latitude = here.latitude + 0.003))
        assertEquals(before.radarNow, moved.radarNow)
        assertTrue(moved.hourly.first { it.time > fixtureNow + 15 * min }.radar)
        // 5 km on: another place – the last answer stands for nothing there
        val far = load(previous = before, place = here.copy(latitude = here.latitude + 0.045))
        assertNull(far.radarNow)
        assertTrue(far.hourly.none { it.radar })
    }

    /** A nowcast older than half an hour is not carried on; a new one is taken as it comes. */
    @Test fun anOldNowcastIsNotCarriedOn() {
        val t = fixtureNow
        val last = RadarNow(t - 10 * min, 0.0, mapOf(t - 10 * min to 0.0, t + 30 * min to 1.0), issue = t - 35 * min)
        val fresh = RadarNow(t - 5 * min, 0.0, mapOf(t - 5 * min to 0.0))
        assertEquals(fresh, NowWeather.radarCarried(fresh, last, t))
        val carried = NowWeather.radarCarried(fresh, last.copy(issue = t - 15 * min), t)!!
        assertEquals(1.0, carried.steps.getValue(t + 30 * min), 0.0)
        assertEquals(t - 5 * min, carried.time)
        val withNowcast = fresh.copy(steps = fresh.steps + (t + 5 * min to 0.2))
        assertEquals(withNowcast, NowWeather.radarCarried(withNowcast, last.copy(issue = t - 15 * min), t))
        // no answer: the last while valid
        assertEquals(last, NowWeather.radarCarried(null, last, t))
        assertNull(NowWeather.radarCarried(null, last, t + 25 * min))
    }

    private companion object {
        /** What one of the DWD's servers answers now and then instead of the nowcast's values. */
        const val SERVICE_EXCEPTION = """<?xml version="1.0" encoding="UTF-8"?><ServiceExceptionReport version="1.3.0" """ +
            """xmlns="http://www.opengis.net/ogc"><ServiceException code="InvalidDimensionValue" locator="time">""" +
            """Could not find a match for 'time' value</ServiceException></ServiceExceptionReport>"""
    }
}
