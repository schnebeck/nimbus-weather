/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/SatelliteLayer.kt
 * The satellite picture under the radar: Meteosat (EUMETSAT), at the time the radar shows – live
 * and on a day of the look-back.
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

package dev.nimbus.weather.ui.radar

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngQuad
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.sources.ImageSource
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * One picture of the view from EUMETSAT's archive of Meteosat imagery (Meteosat Third Generation,
 * "GeoColour": true colour by day, clouds over the city lights at night; every 10 minutes since
 * September 2024), like the radar a single image the app loads itself – the next one replaces the
 * shown one only when it is complete: no blank tiles while the time moves on. The DWD's satellite
 * layer it replaces had a picture every 3 hours and about a day and a half back – nothing for the
 * look-back's earlier days.
 *
 * Licence: CC BY 4.0, "Contains modified EUMETSAT Meteosat data <year>" ([ATTRIBUTION]).
 */
class SatelliteLayer(
    /** Runs on the main thread (the map's). */
    private val scope: CoroutineScope,
    private val http: OkHttpClient,
    private val wms: String = WMS,
) {
    private var style: Style? = null
    @Volatile private var geo: FieldGeo? = null
    /** The two pictures on the map: [0] the earlier (or the one standing), [1] the later one over it. */
    private val shownKey = arrayOfNulls<String>(2)
    private val shownGeo = arrayOfNulls<FieldGeo>(2)
    /** The pictures as EUMETSAT sent them (JPEG, a few hundred kB): a day of them fits. */
    private val jpegs = object : LruCache<String, ByteArray>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray) = value.size
    }
    /** The pictures unpacked (4 MB each): the two shown and the next. */
    private val bitmaps = object : LruCache<String, Bitmap>(20 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val loading = ConcurrentHashMap<String, Deferred<ByteArray?>>()
    private val unpacking = ConcurrentHashMap.newKeySet<String>()
    /** The pictures that did not come: not asked for again at once. */
    private val vain = AskedInVain()
    /** Pictures for the motion alone are unpacked one at a time. */
    private val oneAlone = Mutex()
    /** The last [at]: shown again when a picture it waited for has come. */
    private var last: (() -> Unit)? = null
    /** The pictures between two of the service's, with the clouds moved, while playing. */
    private val between = SatelliteBetween(scope, ::alone) { g, picture ->
        shownKey[0] = null
        put(0, g, BETWEEN, picture)
    }

    /** The clouds are moved between the pictures while playing (the setting, on a device it fits); off, the pictures are blended in place. */
    var motion: Boolean
        get() = between.wanted
        set(value) { between.wanted = value }

    /** How long a pair of pictures shows at the playback's pace (ms): the clouds are moved only in pairs that show long enough. */
    var pairMs: Float
        get() = between.pairMs
        set(value) { between.pairMs = value }

    /** The radar's loop is loaded: only then the device is judged by how long it takes to move the clouds. */
    var steady: Boolean
        get() = between.steady
        set(value) { between.steady = value }

    /** What is shown: the earlier picture's time, the later one's (null: none over it), how far it shows. */
    internal var shown: Blend? = null
        private set

    /** The earlier picture's source (shown alone while standing). */
    fun source(): ImageSource = empty(SOURCE)

    /** The later picture's source, over the earlier one while playing. */
    fun nextSource(): ImageSource = empty(SOURCE_NEXT)

    private fun empty(id: String) = ImageSource(
        id, LatLngQuad(LatLng(1.0, 0.0), LatLng(1.0, 1.0), LatLng(0.0, 1.0), LatLng(0.0, 0.0)), Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888),
    )

    /** A (new) style: its sources start empty. */
    fun install(style: Style) {
        this.style = style
        shownKey.fill(null); shownGeo.fill(null)
    }

    /** The area the pictures are asked for. */
    internal val area: FieldGeo? get() = geo

    /** The visible area changed: the picture covers it with a margin, as fine as the view needs and the cells give ([SatelliteCells.area]). */
    fun setView(south: Double, north: Double, west: Double, east: Double) {
        geo = SatelliteCells.area(geo, south, north, west, east)
    }

    /**
     * Shows the radar's time [time]: standing, its 10-minute picture; [playing], the picture
     * between the two [stepMs] apart around it, by where it lies between them - the clouds moved
     * along their motion ([SatelliteBetween]) or, where that is off or not ready, the two blended
     * in place - and the next ones loaded ahead. A picture not there yet keeps the one before on
     * the map. [shows]: how much the satellite shows at all ([fade]; 0 in the radar's forecast,
     * where there is no picture).
     */
    fun at(time: Long, playing: Boolean, stepMs: Long, now: Long = System.currentTimeMillis(), shows: Float = 1f) {
        val g = geo ?: return
        last = { at(time, playing, stepMs, now, shows) }
        (style?.getLayer(LAYER_ID) as? RasterLayer)?.setProperties(PropertyFactory.rasterOpacity(OPACITY * shows))
        if (shows <= 0f) {
            (style?.getLayer(LAYER_NEXT) as? RasterLayer)?.setProperties(PropertyFactory.rasterOpacity(0f))
            between.rest()
            shown = null
            return
        }
        if (!playing) between.rest()
        val b = blend(time, now, playing, stepMs)
        listOfNotNull(b.before, b.after).forEach { fetch(g, it) }
        if (playing) (2..AHEAD).map { b.before + it * stepMs }.filter { it <= newest(now) }.forEach { fetch(g, it) }
        // a view's motion is found in wide pictures around it: loaded ahead like the shown ones
        val wide = CloudReach.area(g)
        if (playing && between.moves && wide !== g) {
            val starts = (0..AHEAD).map { b.before + it * stepMs }
            starts.flatMap { listOf(it, it + CloudReach.gap(stepMs)) }.distinct().filter { it <= newest(now) }.forEach { fetch(wide, it) }
        }
        val earlier = picture(g, b.before) ?: return
        val later = b.after?.let { picture(g, it) }
        // the picture after these two unpacked before its turn, and the motion towards it found
        val next = if (playing && b.after != null) picture(g, b.after + stepMs) else null
        val moved = b.after != null && later != null && between.moved(g, b.before, earlier, b.after, later, stepMs, b.f)
        if (b.after != null && later != null && next != null) between.ahead(g, b.after, later, b.after + stepMs, next, stepMs)
        if (!moved) {
            put(0, g, key(g, b.before), earlier)
            if (later != null) put(1, g, key(g, b.after), later)
        }
        // moved, the picture between is the lower layer's; blended, the later picture shows over the earlier
        val over = if (later != null && !moved) b.f else 0f
        (style?.getLayer(LAYER_NEXT) as? RasterLayer)?.setProperties(PropertyFactory.rasterOpacity(OPACITY * over * shows))
        shown = Blend(b.before, b.after.takeIf { later != null }, if (later != null) b.f else 0f, moved)
    }

    /** The picture unpacked, else on its way: [at] again when it is there. */
    private fun picture(g: FieldGeo, time: Long): Bitmap? {
        val k = key(g, time)
        bitmaps.get(k)?.let { return it }
        val jpeg = jpegs.get(k) ?: return null
        if (unpacking.add(k)) scope.launch {
            val bmp = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.let { smooth(it, g) } }
            if (bmp != null) bitmaps.put(k, bmp)
            unpacking.remove(k)
            last?.invoke()
        }
        return null
    }

    /** The picture with its cells' boxes smoothed away ([SatelliteCells.smooth]); as it is where it does not have the area's size. */
    private fun smooth(picture: Bitmap, g: FieldGeo): Bitmap {
        if (picture.width != g.w || picture.height != g.h) return picture
        val pixels = IntArray(g.w * g.h)
        picture.getPixels(pixels, 0, g.w, 0, 0, g.w, g.h)
        SatelliteCells.smooth(pixels, g)
        return Bitmap.createBitmap(pixels, g.w, g.h, Bitmap.Config.ARGB_8888)
    }

    /** The JPEG from the cache, else loading – on in the layer's scope, whoever waited for it gone. */
    private fun fetch(g: FieldGeo, time: Long) {
        val k = key(g, time)
        if (jpegs.get(k) != null || vain.waits(k)) return
        loading.getOrPut(k) {
            scope.async {
                load(g, time).also {
                    if (it != null) jpegs.put(k, it)
                    loading.remove(k)
                    if (it != null) last?.invoke()
                }
            }
        }
    }

    private fun put(i: Int, g: FieldGeo, key: String, bmp: Bitmap) {
        if (shownKey[i] == key) return
        val src = style?.getSource(if (i == 0) SOURCE else SOURCE_NEXT) as? ImageSource ?: return
        if (shownGeo[i] !== g) {
            src.setCoordinates(LatLngQuad(LatLng(g.north, g.west), LatLng(g.north, g.east), LatLng(g.south, g.east), LatLng(g.south, g.west)))
            shownGeo[i] = g
        }
        src.setImage(bmp)
        shownKey[i] = key
    }

    private suspend fun load(g: FieldGeo, time: Long): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            http.newCall(Request.Builder().url(url(g, time, wms)).header("User-Agent", dev.nimbus.weather.data.remote.USER_AGENT).build()).execute().use { r -> if (r.isSuccessful) r.body.bytes() else null }
        }.getOrNull().also { vain.asked(key(g, time), it != null) }
    }

    /**
     * The area's picture of [time] for the clouds' motion alone ([CloudWay]) - a picture before
     * the shown ones, or one of a wide area around the view: the one on its way waited for, else
     * loaded, unpacked by itself and not kept among the pictures for the map.
     */
    private suspend fun alone(g: FieldGeo, time: Long): Bitmap? {
        val k = key(g, time)
        val kept = jpegs.get(k) ?: loading[k]?.await()
        val jpeg = kept ?: (if (vain.waits(k)) null else load(g, time))?.also { jpegs.put(k, it) } ?: return null
        return oneAlone.withLock { withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.let { smooth(it, g) } } }
    }

    /**
     * The earlier picture's time, the later one's (null: none - standing, or the newest), how far
     * the way from the one to the other (0..1), and whether the clouds are moved between them.
     */
    data class Blend(val before: Long, val after: Long?, val f: Float, val moved: Boolean = false)

    companion object {
        /** The name of the area's picture of [time]. */
        internal fun key(g: FieldGeo, time: Long) = "${g.minX.toLong()},${g.minY.toLong()},${g.maxX.toLong()},${g.maxY.toLong()}@$time"

        const val SOURCE = "sat"
        const val SOURCE_NEXT = "sat-next"
        /** The earlier picture's map layer. */
        const val LAYER_ID = "sat"
        /** The later picture's layer (over the earlier one, "sat"). */
        const val LAYER_NEXT = "sat-next"
        /** What the lower layer shows while a picture between two is on it: none of the service's pictures. */
        private const val BETWEEN = "between"
        /** The satellite's opacity over the map. */
        const val OPACITY = 0.75f
        /** Pictures loaded ahead of playback. */
        private const val AHEAD = 4
        const val WMS = "https://view.eumetsat.int/geoserver/wms"
        const val LAYER = "mtg_fd:rgb_geocolour"
        /** The licence's attribution, with the year of the picture (CC BY 4.0). */
        const val ATTRIBUTION = "Contains modified EUMETSAT Meteosat data %d"
        /** A picture every 10 minutes – standing, and playing the live loop … */
        const val STEP_MS = 10 * 60_000L
        /** … playing a day of the look-back every half hour (48 pictures rather than 144). */
        const val DAY_STEP_MS = 30 * 60_000L
        /** The newest picture is about this old. */
        const val LATENCY_MS = 20 * 60_000L
        /** Into the radar's forecast the satellite fades out within this (radar time) while playing. */
        const val FADE_MS = 10 * 60_000L

        /**
         * How much the satellite shows at the radar's time [time]: fully up to [forecastFrom] (the
         * live loop's "now"; null: no forecast), in the forecast nothing – there is no picture of
         * it, only the newest one standing still –, playing faded out within [FADE_MS].
         */
        fun fade(time: Long, forecastFrom: Long?, playing: Boolean): Float = when {
            forecastFrom == null || time <= forecastFrom -> 1f
            !playing -> 0f
            else -> 1f - ((time - forecastFrom).toFloat() / FADE_MS).coerceIn(0f, 1f)
        }

        /** The newest picture there is at [now]. */
        fun newest(now: Long) = Math.floorDiv(now - LATENCY_MS, STEP_MS) * STEP_MS

        /**
         * The picture for the radar's time [frame] at [now]: one of the steps [stepMs] apart, never
         * newer than the newest there is (the radar's forecast steps lie ahead of the satellite).
         */
        fun timeFor(frame: Long, now: Long, stepMs: Long = STEP_MS): Long = Math.floorDiv(minOf(frame, newest(now)), stepMs) * stepMs

        /**
         * The pictures for the radar's time [time]: standing its own; [playing], the one before and
         * the one after it ([stepMs] apart), the later one showing by where [time] lies between them.
         */
        fun blend(time: Long, now: Long, playing: Boolean, stepMs: Long): Blend {
            if (!playing) return Blend(timeFor(time, now), null, 0f)
            val t = minOf(time, newest(now))
            val before = Math.floorDiv(t, stepMs) * stepMs
            val after = (before + stepMs).takeIf { it <= newest(now) } ?: return Blend(before, null, 0f)
            return Blend(before, after, ((t - before).toFloat() / stepMs).coerceIn(0f, 1f))
        }

        /** The WMS request for the picture of [g] at [time]: in the map's projection, with the area's pixels. */
        fun url(g: FieldGeo, time: Long, wms: String = WMS): String {
            return String.format(
                Locale.US, "%s?service=WMS&version=1.3.0&request=GetMap&layers=%s&styles=&format=image/jpeg&crs=EPSG:3857" +
                    "&bbox=%.0f,%.0f,%.0f,%.0f&width=%d&height=%d&time=%s",
                wms, LAYER, g.minX, g.minY, g.maxX, g.maxY, g.w, g.h, RadarSources.isoTime(time),
            )
        }
    }
}
