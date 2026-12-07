/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/LookBackCardsTest.kt
 * A card is current only when all it shows is there: today's readings, the preview's newest picture.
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

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.junit4.createComposeRule
import dev.nimbus.weather.data.model.DataPart
import dev.nimbus.weather.data.repo.Shelf
import dev.nimbus.weather.ui.components.CardStatus
import dev.nimbus.weather.ui.components.LocalCardStatus
import dev.nimbus.weather.ui.main.Arrivals
import dev.nimbus.weather.ui.main.Card
import dev.nimbus.weather.ui.main.LocalShelf
import dev.nimbus.weather.ui.main.PageItem
import dev.nimbus.weather.ui.main.cardStatus
import dev.nimbus.weather.ui.main.previewStatus
import dev.nimbus.weather.ui.main.showsLookBack
import dev.nimbus.weather.ui.radar.RadarPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A green dot says that nothing more comes for the card. The cards showing today's readings
 * (days, precipitation, pressure) get them from the look-back, which is loaded when the place's
 * page is shown; the radar preview shows a stored picture until the newest is fetched. Until then
 * their dots are yellow.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class LookBackCardsTest {
    @get:Rule val compose = createComposeRule()

    private val withReadings = listOf("daily", "precip", "pressure-chart")
    private val others = listOf("hourly", "tiles", "tile-wind", "sun", "moon", "aqi", "pollen", "gauge", "bathing", "community", "alerts", "radar")

    /** Days, precipitation and pressure are current only with the look-back; no other card asks for it. */
    @Test fun theCardsOfTodaysReadingsNeedTheLookBack() {
        for (key in withReadings) {
            assertTrue(key, showsLookBack(key))
            assertEquals(key, CardStatus.STALE, cardStatus(key, emptySet(), lookBackCurrent = false))
            assertEquals(key, CardStatus.FRESH, cardStatus(key, emptySet(), lookBackCurrent = true))
            // a part out of date keeps the card yellow, whatever the look-back
            assertEquals(key, CardStatus.STALE, cardStatus(key, setOf(DataPart.FORECAST), lookBackCurrent = true))
        }
        for (key in others) {
            assertFalse(key, showsLookBack(key))
            assertEquals(key, CardStatus.FRESH, cardStatus(key, emptySet(), lookBackCurrent = false))
        }
        assertNull(cardStatus("sources", emptySet(), lookBackCurrent = false))
    }

    /**
     * Switched to a place whose weather is current while its look-back is still to come: its
     * cards with today's readings are yellow and turn green when the look-back is there - the
     * others are green all along and are not drawn anew.
     */
    @Test fun switchedToAPlaceItsCardsWaitForTheLookBack() {
        val shelf = Shelf(kotlinx.coroutines.MainScope())
        compose.runOnUiThread {
            val now = System.currentTimeMillis()
            for (part in DataPart.entries) shelf.part("b", part).arrived(now)
        }
        val keys = withReadings + listOf("hourly", "tiles", "sun")
        val drawn = keys.associateWith { 0 }.toMutableMap()
        val shown = mutableMapOf<String, CardStatus?>()
        val items = keys.map { key ->
            PageItem(key) {
                val status = LocalCardStatus.current
                SideEffect { drawn[key] = drawn.getValue(key) + 1; shown[key] = status }
            }
        }
        val arrivals = Arrivals()
        compose.setContent {
            CompositionLocalProvider(LocalShelf provides shelf) {
                Column { for (item in items) Card(item, arrivals, "b") }
            }
        }
        compose.waitForIdle()
        for (key in withReadings) assertEquals(key, CardStatus.STALE, shown[key])
        for (key in listOf("hourly", "tiles", "sun")) assertEquals(key, CardStatus.FRESH, shown[key])
        val before = drawn.toMap()

        compose.runOnUiThread { shelf.lookBack("b").arrived(System.currentTimeMillis()) }
        compose.waitForIdle()
        for (key in withReadings) assertEquals(key, CardStatus.FRESH, shown[key])
        for (key in listOf("hourly", "tiles", "sun")) assertEquals("$key drawn for nothing", before.getValue(key), drawn.getValue(key))

        // the look-back out of date (its time up, a reload under way): yellow again
        compose.runOnUiThread { shelf.lookBack("b").stale() }
        compose.waitForIdle()
        for (key in withReadings) assertEquals(key, CardStatus.STALE, shown[key])
    }

    /** The radar preview: yellow while it shows a stored picture, green with the newest - never greener than the page says. */
    @Test fun thePreviewIsCurrentWithItsNewestPicture() {
        assertEquals(CardStatus.STALE, previewStatus(CardStatus.FRESH, newest = false))
        assertEquals(CardStatus.FRESH, previewStatus(CardStatus.FRESH, newest = true))
        assertEquals(CardStatus.STALE, previewStatus(CardStatus.STALE, newest = true))
        assertNull(previewStatus(null, newest = false))
    }

    /** The newest picture is fetched once for a load of the weather: the next load asks for it anew, another view too. */
    @Test fun theNewestPictureBelongsToALoad() {
        val key = RadarPreview.key(52.3759, 9.732, 380, 220, 10.5)
        val load = 1_791_219_000_000L
        assertFalse(RadarPreview.showsNewest(key, load))
        RadarPreview.newestFetched(key, load)
        assertTrue(RadarPreview.showsNewest(key, load))
        assertFalse("the next load", RadarPreview.showsNewest(key, load + 600_000L))
        assertFalse("another place", RadarPreview.showsNewest(RadarPreview.key(48.137, 11.575, 380, 220, 10.5), load))
        assertFalse("another scale", RadarPreview.showsNewest(RadarPreview.key(52.3759, 9.732, 380, 220, 8.0), load))
    }
}
