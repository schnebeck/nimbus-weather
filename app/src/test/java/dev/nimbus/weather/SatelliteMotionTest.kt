/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/SatelliteMotionTest.kt
 * The satellite layer moves the clouds between two pictures while playing, where the setting and the pace allow.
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

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import dev.nimbus.weather.data.model.Settings
import dev.nimbus.weather.data.remote.JsonCodec
import dev.nimbus.weather.ui.radar.MotionChoice
import dev.nimbus.weather.ui.radar.SatelliteLayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-w411dp-h4000dp", application = android.app.Application::class)
class SatelliteMotionTest {
    @get:Rule val compose = createComposeRule()
    private fun t(iso: String) = Instant.parse(iso).toEpochMilli()
    private val now = t("2026-10-11T20:00:00Z")
    private val server = MockWebServer()

    @After fun close() = server.close()

    /** A layer whose service answers every request with a picture of the size asked for. */
    private fun layer(): SatelliteLayer {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val w = request.url.queryParameter("width")!!.toInt()
                val h = request.url.queryParameter("height")!!.toInt()
                val jpeg = java.io.ByteArrayOutputStream().also {
                    Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.GRAY) }.compress(Bitmap.CompressFormat.JPEG, 80, it)
                }.toByteArray()
                return MockResponse.Builder().code(200).setHeader("Content-Type", "image/jpeg").body(okio.Buffer().write(jpeg)).build()
            }
        }
        server.start()
        return SatelliteLayer(CoroutineScope(Dispatchers.Unconfined), OkHttpClient(), server.url("/wms").toString()).apply { setView(52.2, 52.6, 9.4, 10.1) }
    }

    /** Plays the layer at [time] until [done] or for [beats] beats of 50 ms. */
    private fun play(layer: SatelliteLayer, time: Long, beats: Int = 100, done: () -> Boolean = { false }) {
        var beat = 0
        while (beat++ < beats && !done()) {
            layer.at(time, playing = true, stepMs = SatelliteLayer.STEP_MS, now = now)
            Thread.sleep(50)
        }
    }

    /** Playing at a pace that shows a pair of pictures long enough: the clouds are moved, from the pair's beginning on. */
    @Test fun playingTheCloudsAreMoved() {
        val layer = layer()
        layer.pairMs = 1000f
        play(layer, t("2026-10-11T14:31:00Z")) { layer.shown?.moved == true }
        assertEquals(SatelliteLayer.Blend(t("2026-10-11T14:30:00Z"), t("2026-10-11T14:40:00Z"), 0.1f, moved = true), layer.shown)
        // standing: the picture alone
        layer.at(t("2026-10-11T14:31:00Z"), playing = false, stepMs = SatelliteLayer.STEP_MS, now = now)
        assertEquals(SatelliteLayer.Blend(t("2026-10-11T14:30:00Z"), null, 0f), layer.shown)
    }

    /** The setting off: both pictures show, blended in place. */
    @Test fun switchedOffThePicturesAreBlended() {
        val layer = layer()
        layer.pairMs = 1000f
        layer.motion = false
        play(layer, t("2026-10-11T14:31:00Z")) { layer.shown?.after != null }
        play(layer, t("2026-10-11T14:31:00Z"), beats = 10)
        assertEquals(SatelliteLayer.Blend(t("2026-10-11T14:30:00Z"), t("2026-10-11T14:40:00Z"), 0.1f), layer.shown)
    }

    /** A pace at which a pair of pictures is over within a few beats: nothing to move, they are blended. */
    @Test fun aPairTooShortIsBlended() {
        val layer = layer()
        layer.pairMs = MotionChoice.MIN_PAIR_MS - 1
        play(layer, t("2026-10-11T14:31:00Z")) { layer.shown?.after != null }
        play(layer, t("2026-10-11T14:31:00Z"), beats = 10)
        assertEquals(false, layer.shown?.moved)
    }

    /** "Move the clouds smoothly": on by default, kept, in the radar's group of the settings. */
    @Test fun theSetting() {
        assertTrue(Settings().satelliteMotion)
        assertTrue(JsonCodec.decodeFromString(Settings.serializer(), "{}").satelliteMotion)
        val off = JsonCodec.encodeToString(Settings.serializer(), Settings(satelliteMotion = false))
        assertFalse(JsonCodec.decodeFromString(Settings.serializer(), off).satelliteMotion)
        var settings by mutableStateOf(Settings())
        compose.setContent { dev.nimbus.weather.ui.settings.SettingsScreen(settings, { settings = it(settings) }, {}, {}) }
        compose.waitForIdle()
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val title = context.getString(R.string.settings_satellite_motion)
        fun top(text: Int) = compose.onNodeWithText(context.getString(text)).fetchSemanticsNode().boundsInRoot.top
        assertTrue(top(R.string.settings_satellite_motion) in top(R.string.settings_radar_autoplay)..top(R.string.settings_preload_radar))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(title))
        compose.onNodeWithText(title).performClick()
        compose.waitForIdle()
        assertFalse(settings.satelliteMotion)
    }
}
