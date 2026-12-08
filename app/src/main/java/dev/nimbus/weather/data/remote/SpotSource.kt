/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/data/remote/SpotSource.kt
 * Measured at the place itself: precipitation from the DWD's radar, sunshine from the satellite –
 * instead of a station 20–40 km away.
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

package dev.nimbus.weather.data.remote

import dev.nimbus.weather.data.model.RadarNow
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.time.Instant

/**
 * What was measured over the place itself, hour by hour (each value covers the hour before its
 * time stamp, as everywhere in the app):
 * - precipitation from the DWD's radar (RADOLAN, Germany): RW, the hourly sum adjusted to the rain
 *   gauges (half an hour late, a day back); the hours it does not have yet from RY, 5-minute sums
 *   at once – one request each, the values at the place as a time series; the two hours to come
 *   from its nowcast (WN, reflectivity every 5 minutes);
 * - sunshine from the satellite (the DWD's from EUMETSAT MTG, 2.5 km, about 20 minutes late, all of
 *   Europe), via Open-Meteo.
 */
private val lateLane = kotlinx.coroutines.sync.Semaphore(SpotSource.LATE_AT_ONCE)

class SpotSource(
    private val http: OkHttpClient,
    private val wms: String = "https://maps.dwd.de/geoserver/dwd/wms",
    private val satellite: String = "https://satellite-api.open-meteo.com",
    /** The KNMI's radar, asked where the DWD's has no data over the place (null: none). */
    val knmi: KnmiSpot? = null,
    /** The DWD's radar over a place out of its files (null: the map service's alone). */
    private val radarFiles: RadarFiles? = null,
) {
    /** The radar over the place ([radar], null: none measures there) – [dwdNoData]: the DWD's answered "no data". */
    data class RadarHere(val radar: RadarNow?, val dwdNoData: Boolean)
    /** Precipitation (mm) at the place, by the hour's end, for the hours ending [from] … [to]; empty outside the radar's area. */
    suspend fun radarPrecipitation(lat: Double, lon: Double, from: Long, to: Long): Map<Long, Double> = radarSums(lat, lon, from, to).hours

    /** The radar's sums: [adjusted] RW's hours, which stay as they are; [hours] those and, where RW has none yet, RY's. */
    class RadarSums(val adjusted: Map<Long, Double>, val hours: Map<Long, Double>)

    /**
     * [radarPrecipitation] with the hours already [known] (RW's, by their ends) left out of the
     * request: RW is asked for the full hours it lacks alone, RY only while one of the last hours
     * is among them - and nothing at all once every full hour is known.
     */
    suspend fun radarSums(lat: Double, lon: Double, from: Long, to: Long, known: Map<Long, Double> = emptyMap()): RadarSums = coroutineScope {
        val kept = known.filterKeys { it in from..to }
        val lacking = SpotRing.missing(kept.keys, from, to)
        // RW at its full hours only: asked for as a range, every 10-minute sum of it came and took seconds longer
        val rw = async {
            if (lacking.isEmpty()) null
            else runCatching { http.getJson(pointUrl(RW, lat, lon, lacking.joinToString(",") { iso(it) })) }.getOrNull()?.let(::series)
        }
        val ry = async {
            if (lacking.none { it > to - RY_SPAN_MS }) null
            else runCatching { http.getJson(stepsUrl(RY, lat, lon, maxOf(from, to - RY_SPAN_MS), to)) }.getOrNull()?.let(::steps)
        }
        val adjusted = kept + rw.await().orEmpty().filterKeys { it % HOUR_MS == 0L }
        RadarSums(adjusted, hourly(adjusted, ry.await().orEmpty()))
    }

    /**
     * The radar's 5-minute steps over the place, hour by hour ([hourEchoes]): for each hour ending
     * [from] … [to] its strongest step (mm/h, 0: no echo); the steps the radar map shows (WN
     * analysis, about 3.5 days back). Asked for in stretches ([SpotRing.stretches]: the blocks of
     * the day that lack an hour, the hours [known] left out) at once, each waiting at most
     * [waitMs]: an hour missing (not all its steps come) is not known. With [late] a stretch not
     * answered in that time is not called off: its request goes on there, and its hours are handed
     * to [arrived] as every stretch's are - there for the next look. Of those stretches
     * [LATE_AT_ONCE] are asked for at a time, so that requests left running leave the service's
     * connections to the others; what has not come [LATE_MS] after the look is given up.
     */
    suspend fun radarEchoes(
        lat: Double, lon: Double, from: Long, to: Long, waitMs: Long, known: Map<Long, Double> = emptyMap(),
        late: kotlinx.coroutines.CoroutineScope? = null, arrived: suspend (Map<Long, Double>) -> Unit = {},
    ): Map<Long, Double> = coroutineScope {
        val kept = known.filterKeys { it in from..to }
        suspend fun ask(stretch: LongRange) = runCatching { analysis(http.getJson(stepsUrl(WN_ANALYSIS, lat, lon, stretch.first, stretch.last))) }.getOrNull()
        // the newest stretch first: today's hours are the ones looked at first
        val asked = SpotRing.stretches(kept.keys, from, to).asReversed().map { stretch ->
            val request = (late ?: this).async {
                kotlinx.coroutines.withTimeoutOrNull(LATE_MS) { if (late == null) ask(stretch) else lateLane.withPermit { ask(stretch) } }
                    .orEmpty().let(::hourEchoes).also { if (it.isNotEmpty()) arrived(it) }
            }
            async {
                kotlinx.coroutines.withTimeoutOrNull(waitMs) { request.await() } ?: emptyMap<Long, Double>().also { if (late == null) request.cancel() }
            }
        }
        kept + asked.flatMap { it.await().entries }.associate { it.key to it.value }
    }

    /** RY's measured 5-minute steps over the place (mm by their ends) that end from [from] to [to]; empty outside the radar's area or without an answer. */
    suspend fun radarSteps(lat: Double, lon: Double, from: Long, to: Long): Map<Long, Double> =
        runCatching { steps(http.getJson(stepsUrl(RY, lat, lon, from, to))) }.getOrDefault(emptyMap())

    /**
     * Precipitation over the place now: RY's newest 5-minute steps (up to [NOW_STEPS]) as a rate,
     * stamped with the end of the newest one; null outside the radar's area. Both the measured
     * steps and the nowcast come out of the DWD's files where they are there ([fromFiles]). The
     * map service has a scan before its 5 minutes are over: its newest step may end after [now].
     */
    suspend fun radarNow(lat: Double, lon: Double, now: Long): RadarNow? = coroutineScope {
        // the nowcast on its own: without it, what falls now still counts
        val wn = async {
            fromFiles({ it.nowcast(lat, lon) }) { nowcast(http.getJson(stepsUrl(WN, lat, lon, now - NOW_STEPS * STEP_MS, now + AHEAD_MS))) }
        }
        val ry = fromFiles({ it.measured(lat, lon, now - NOW_SPAN_MS, now) }) { steps(http.getJson(stepsUrl(RY, lat, lon, now - NOW_SPAN_MS, now + STEP_MS))) }
            ?: throw java.io.IOException("RY: no answer")
        val r = now(ry) ?: return@coroutineScope null.also { wn.cancel() }
        val ahead = wn.await()
        r.copy(steps = ry + ahead?.second.orEmpty().filterKeys { it > r.time }, issue = ahead?.first)
    }

    /**
     * What the radar tells over the place, by two ways to the same composites: [read] out of the
     * DWD's files ([radarFiles]) - stored ones, handed out as they are - and, only where they
     * bring none, [byMap] from the map service ([retried]), which computes each answer and is
     * not made for a request from every device every few minutes.
     */
    private suspend fun <T : Any> fromFiles(read: suspend (RadarFiles) -> T?, byMap: suspend () -> T?): T? {
        val files = radarFiles ?: return retried(ask = byMap)
        val answer = runCatching { read(files) }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
        return answer ?: retried(ask = byMap)
    }

    /**
     * [radarNow] – and where the DWD's radar has no data over the place (one of its radars out of
     * service, or beyond their reach), the KNMI's, where it measures.
     */
    suspend fun radarHere(lat: Double, lon: Double, now: Long): RadarHere {
        radarNow(lat, lon, now)?.let { return RadarHere(it, dwdNoData = false) }
        val knmiNow = knmi?.let { k -> runCatching { k.radarNow(lat, lon, now) }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull() }
        return RadarHere(knmiNow, dwdNoData = true)
    }

    /** The satellite's hours at the place, by the hour's end, for the last [pastDays] days and today ([SatelliteSunshine]). */
    suspend fun satelliteHours(lat: Double, lon: Double, pastDays: Int): Map<Long, SatelliteHour> =
        runCatching { satelliteAnswer(lat, lon, pastDays) }.getOrDefault(emptyMap())

    /** [satelliteHours] – failing when the service does not answer (the page's sky keeps its last answer then). */
    suspend fun satelliteAnswer(lat: Double, lon: Double, pastDays: Int): Map<Long, SatelliteHour> {
        val url = "$satellite/v1/archive".toHttpUrl().newBuilder()
            .addQueryParameter("latitude", OpenMeteoSource.fmt(lat))
            .addQueryParameter("longitude", OpenMeteoSource.fmt(lon))
            .addQueryParameter("hourly", "sunshine_duration,direct_normal_irradiance,shortwave_radiation,diffuse_radiation")
            .addQueryParameter("models", SATELLITE_MODEL)
            .addQueryParameter("timeformat", "unixtime")
            .addQueryParameter("past_days", pastDays.toString())
            .addQueryParameter("forecast_days", "1")
            .build().toString()
        return satelliteHours(http.getJson(url))
    }

    /**
     * [ask]'s answer, asked up to [TRIES] times – each try given at most [tryMs]; null when none
     * came. The DWD's map service answers from several servers in turn, and one of them may fail
     * every request for a while (an exception instead of the values, or no answer): the next try
     * reaches another one.
     */
    private suspend fun <T : Any> retried(tryMs: Long = TRY_MS, ask: suspend () -> T?): T? {
        repeat(TRIES) {
            val answer = kotlinx.coroutines.withTimeoutOrNull(tryMs) {
                runCatching { ask() }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
            }
            if (answer != null) return answer
        }
        return null
    }

    /**
     * The 5-minute steps of [layer] at the place that end from [from] to [to]. The DWD names a
     * step by the time of its scan, which is the start of the 5 minutes it stands for: the scans
     * asked for are those of 5 minutes earlier.
     */
    private fun stepsUrl(layer: String, lat: Double, lon: Double, from: Long, to: Long): String = pointUrl(layer, lat, lon, from - STEP_MS, to - STEP_MS)

    /** The values of [layer] at the place from [from] to [to] (GetFeatureInfo with a time range). */
    private fun pointUrl(layer: String, lat: Double, lon: Double, from: Long, to: Long): String = pointUrl(layer, lat, lon, "${iso(from)}/${iso(to)}")

    /** The values of [layer] at the place at [times] (GetFeatureInfo: a time range or a list). */
    private fun pointUrl(layer: String, lat: Double, lon: Double, times: String): String {
        // a box of a few metres around the place, its middle pixel asked for
        val d = 0.002
        return "$wms?service=WMS&version=1.3.0&request=GetFeatureInfo&layers=dwd:$layer&query_layers=dwd:$layer" +
            "&crs=EPSG:4326&bbox=${OpenMeteoSource.fmt(lat - d)},${OpenMeteoSource.fmt(lon - d)},${OpenMeteoSource.fmt(lat + d)},${OpenMeteoSource.fmt(lon + d)}" +
            "&width=5&height=5&i=2&j=2&info_format=application/json&feature_count=$MAX_FEATURES" +
            "&time=$times"
    }

    companion object {
        private const val RW = "RADOLAN-RW"
        private const val RY = "RADOLAN-RY"
        /** The DWD's sunshine from the satellite (SIS, Europe and Africa). */
        const val SATELLITE_MODEL = "dwd_sis_europe_africa_v4"
        private const val HOUR_MS = 3_600_000L
        /** How long the requests left running after their wait ([radarEchoes]) may take at most. */
        const val LATE_MS = 120_000L
        const val LATE_AT_ONCE = 2
        private const val STEP_MS = 5 * 60_000L
        /** The radar map's analysis: reflectivity every 5 minutes, kept about 3½ days. */
        private const val WN_ANALYSIS = "Radar_wn-analysis_1x1km_ger"
        /** RY is asked for the last hours only: those RW does not have yet. */
        private const val RY_SPAN_MS = 3 * HOUR_MS
        /** RW at the full hours of 3½ days, RY every 5 minutes for three hours – and room to spare. */
        private const val MAX_FEATURES = 400

        private fun iso(ms: Long) = Instant.ofEpochMilli(ms / 60_000L * 60_000L).toString()

        /** The full hours from [from] to [to] as a list of times. */
        fun fullHours(from: Long, to: Long): String =
            ((from + HOUR_MS - 1) / HOUR_MS * HOUR_MS..to step HOUR_MS).joinToString(",") { iso(it) }

        /**
         * The analysis' answer: the end of each step's 5 minutes ([SCAN_TO_END_MS] after its scan)
         * -> its rate (mm/h, 0: no echo); a step without a value or "no data" left out.
         */
        fun analysis(root: JsonElement): Map<Long, Double> = root.obj()?.a("features").orEmpty().mapNotNull { e ->
            val p = (e as? JsonObject)?.o("properties") ?: return@mapNotNull null
            val t = runCatching { Instant.parse(p.s("TIME")).toEpochMilli() }.getOrNull() ?: return@mapNotNull null
            val dbz = p.keys.firstOrNull { it != "TIME" && it != "REFERENCE_TIME" }?.let { p.d(it) }?.takeIf { it > NO_DATA_DBZ } ?: return@mapNotNull null
            t + SCAN_TO_END_MS to kotlin.math.round(rate(dbz) * 100) / 100
        }.toMap()

        /**
         * Each hour (by its end) with all twelve of its steps ([steps]: time -> mm/h, each covering
         * the 5 minutes before it): its strongest step.
         */
        fun hourEchoes(steps: Map<Long, Double>): Map<Long, Double> =
            steps.keys.map { (it + HOUR_MS - 1) / HOUR_MS * HOUR_MS }.toSortedSet().mapNotNull { end ->
                val hour = (0 until 12).map { steps[end - it * STEP_MS] ?: return@mapNotNull null }
                end to hour.max()
            }.toMap()

        /** The DWD's nowcast: reflectivity every 5 minutes for two hours from each analysis. */
        private const val WN = "Radar_wn-product_1x1km_ger"
        /** What [radarNow] asks for: the last hour of RY (the running hour's steps so far) … */
        private const val NOW_SPAN_MS = 65 * 60_000L
        /** … and the nowcast as far as it reaches (two hours, and room to spare). */
        private const val AHEAD_MS = 2 * HOUR_MS + 15 * 60_000L
        /** How often [radarNow] asks for each of its answers. */
        const val TRIES = 3
        /**
         * How long each try may take: RY answers in under a second, the nowcast in 1–2 s; a server
         * not answering at all is left for the next one – all tries within the load's wait for the radar.
         */
        const val TRY_MS = 7_000L
        /** Weaker echoes are no precipitation (as on the radar map). */
        const val WET_DBZ = 8.0
        /**
         * The reflectivity layers' "no data" (-999: beyond the radars, or a radar out of service)
         * lies below this; a dry pixel is about -64 dBZ.
         */
        const val NO_DATA_DBZ = -100.0
        /** The steps [radarNow] averages: a quarter of an hour. */
        const val NOW_STEPS = 3

        /** The rate (mm/h) of the newest [NOW_STEPS] 5-minute steps of [ry], stamped with the newest; null: none. */
        fun now(ry: Map<Long, Double>): RadarNow? {
            val last = ry.keys.maxOrNull() ?: return null
            val steps = (0 until NOW_STEPS).mapNotNull { ry[last - it * STEP_MS] }
            return RadarNow(last, kotlin.math.round(steps.average() * (HOUR_MS / STEP_MS) * 100) / 100)
        }

        /**
         * Rain from reflectivity (Marshall–Palmer, Z = 200 · R^1.6), in mm per hour; weaker than
         * [WET_DBZ]: none.
         */
        fun rate(dbz: Double): Double = if (dbz < WET_DBZ) 0.0 else Math.pow(Math.pow(10.0, dbz / 10) / 200, 1 / 1.6)

        /** The mm a reflectivity of [dbz] gives in a step of 5 minutes, to a thousandth. */
        fun stepMm(dbz: Double): Double = kotlin.math.round(rate(dbz) * STEP_MS / HOUR_MS * 1000) / 1000

        /**
         * The nowcast's answer: the time of its analysis, and the mm of each 5 minutes by their
         * ends, [SCAN_TO_END_MS] after the time the step is named by ("no data" left out); null: none.
         */
        fun nowcast(root: JsonElement): Pair<Long?, Map<Long, Double>>? {
            var issue: Long? = null
            val steps = root.obj()?.a("features").orEmpty().mapNotNull { e ->
                val p = (e as? JsonObject)?.o("properties") ?: return@mapNotNull null
                val t = runCatching { Instant.parse(p.s("TIME")).toEpochMilli() }.getOrNull() ?: return@mapNotNull null
                p.s("REFERENCE_TIME")?.let { r -> runCatching { Instant.parse(r).toEpochMilli() }.getOrNull() }?.let { issue = it }
                val dbz = p.keys.firstOrNull { it != "TIME" && it != "REFERENCE_TIME" }?.let { p.d(it) }?.takeIf { it > NO_DATA_DBZ } ?: return@mapNotNull null
                t + SCAN_TO_END_MS to stepMm(dbz)
            }.toMap()
            return if (steps.isEmpty()) null else issue to steps
        }

        /**
         * The DWD names a 5-minute step of its radar by the time of the scan - the start of the 5
         * minutes the scan stands for (its hourly sums count the scan of 12:55 into the hour to
         * 13:00). A step is kept under the end of its 5 minutes.
         */
        const val SCAN_TO_END_MS = 5 * 60_000L

        /** RY's 5-minute steps of a point answer: the end of each step's 5 minutes -> its mm ([series], [SCAN_TO_END_MS]). */
        fun steps(root: JsonElement): Map<Long, Double> = series(root).mapKeys { it.key + SCAN_TO_END_MS }

        /** A time series of a point answer: time -> value; "no data" (negative, outside the radars) left out. */
        fun series(root: JsonElement): Map<Long, Double> = root.obj()?.a("features").orEmpty().mapNotNull { e ->
            val p = (e as? JsonObject)?.o("properties") ?: return@mapNotNull null
            val t = runCatching { Instant.parse(p.s("TIME")).toEpochMilli() }.getOrNull() ?: return@mapNotNull null
            // the band's value, named by the layer's file: GRAY_INDEX (RY), RW_HDF5 (RW)
            val v = p.keys.firstOrNull { it != "TIME" }?.let { p.d(it) }?.takeIf { it >= 0.0 } ?: return@mapNotNull null
            t to v
        }.toMap()

        /**
         * The hours: RW's at the full hours (its sum of the hour before); an hour it does not have
         * yet, the sum of RY's twelve 5-minute steps (each ending at its time) – if all are there.
         */
        fun hourly(rw: Map<Long, Double>, ry: Map<Long, Double>): Map<Long, Double> {
            val out = rw.filterKeys { it % HOUR_MS == 0L }.toMutableMap()
            val ends = ry.keys.map { (it + HOUR_MS - 1) / HOUR_MS * HOUR_MS }.toSortedSet()
            for (end in ends) {
                if (end in out) continue
                val steps = (0 until 12).map { ry[end - it * STEP_MS] }
                if (steps.all { it != null }) out[end] = (steps.sumOf { it!! } * 100).let { kotlin.math.round(it) / 100 }
            }
            return out
        }

        /** Open-Meteo's satellite answer: the hour's end -> minutes of sunshine (null hours left out). */
        fun satelliteHours(root: JsonElement): Map<Long, SatelliteHour> {
            val h = root.obj()?.o("hourly") ?: return emptyMap()
            val t = h.longs("time"); val s = h.doubles("sunshine_duration"); val dni = h.doubles("direct_normal_irradiance")
            val ghi = h.doubles("shortwave_radiation"); val dif = h.doubles("diffuse_radiation")
            return t.indices.mapNotNull { i ->
                val time = (t[i] ?: return@mapNotNull null) * 1000
                time to SatelliteHour(s.at(i)?.div(60.0), dni.at(i), ghi.at(i), dif.at(i))
            }.toMap()
        }

        /** The satellite's hours at [lat]/[lon] in minutes of sunshine ([SatelliteSunshine]). */
        fun sunshine(root: JsonElement, lat: Double, lon: Double, lowCloud: (Long) -> Double? = { null }): Map<Long, Double> =
            SatelliteSunshine.minutes(satelliteHours(root), lat, lon, lowCloud)
    }
}
