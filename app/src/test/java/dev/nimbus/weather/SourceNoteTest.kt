/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/SourceNoteTest.kt
 * The note of a troubled source on the weather page and in the radar: what it says, and that it ends by itself.
 *
 *   Copyright (C) 2027 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
 *   Produced by Thorsten Schnebeck - the idea, the decisions, the testing.
 *   Written by Anthropic Claude Fable 5.2 - AI generated content.
 *
 *   Free software under the GNU General Public License, version 3 or later.
 *   There is no warranty, to the extent permitted by law. The full text is in
 *   LICENSES/GPL-3.0-or-later.txt.
 *
 * SPDX-FileCopyrightText: (C) 2027 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
 * SPDX-FileContributor: Anthropic Claude Fable 5.2 (AI generated content)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package dev.nimbus.weather

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.nimbus.weather.ui.components.SOURCE_RECHECK_MS
import dev.nimbus.weather.ui.components.SourceBanner
import dev.nimbus.weather.ui.components.mapSourceNotes
import dev.nimbus.weather.ui.components.sourceTrouble
import dev.nimbus.weather.ui.radar.RadarNetStatus
import dev.nimbus.weather.ui.radar.RadarStatusHint
import dev.nimbus.weather.util.Source
import dev.nimbus.weather.util.SourceHealth
import dev.nimbus.weather.util.SourceHealth.Trouble
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = android.app.Application::class)
class SourceNoteTest {
    @get:Rule val compose = createComposeRule()
    private var clock = 1_000_000L
    private val health = SourceHealth(now = { clock }).apply { repeat(3) { answered(Source.OPEN_METEO.domain, 300, 200) } }
    private val app get() = RuntimeEnvironment.getApplication()

    private fun note(how: Int, source: Int) = app.getString(how, app.getString(source))
    private fun slow(source: Source) = repeat(3) { health.answered(source.domain, 9_000, 200) }

    @Test fun theNoteNamesTheSourceAndThatItIsSlow() {
        compose.setContent { SourceBanner(Trouble(Source.DWD_MAPS, silent = false)) }
        compose.onNodeWithText(note(R.string.source_slow, R.string.source_dwd_maps)).assertIsDisplayed()
    }

    @Test fun aSourceWithoutAnyAnswerIsToldAsNotAnswering() {
        compose.setContent { SourceBanner(Trouble(Source.EUMETVIEW, silent = true)) }
        compose.onNodeWithText(note(R.string.source_silent, R.string.source_eumetview)).assertIsDisplayed()
    }

    @Test fun theNoteEndsByTheClockWithoutAnotherCall() {
        slow(Source.DWD_MAPS)
        compose.setContent { Column { sourceTrouble(health).forEach { SourceBanner(it) } } }
        val words = note(R.string.source_slow, R.string.source_dwd_maps)
        compose.onNodeWithText(words).assertIsDisplayed()
        clock += SourceHealth.WINDOW_MS + 1
        compose.mainClock.advanceTimeBy(SOURCE_RECHECK_MS + 100)
        compose.onNodeWithText(words).assertDoesNotExist()
    }

    @Test fun whereTheAppRunsWithoutItsServicesNothingIsTold() {
        compose.setContent { Column { sourceTrouble().forEach { SourceBanner(it) } } }
        compose.onNodeWithText(app.getString(R.string.source_dwd_maps), substring = true).assertDoesNotExist()
    }

    @Test fun theRadarTellsOnlyOfTheSourcesItsMapDrawsFrom() {
        slow(Source.DWD_MAPS)
        slow(Source.BRIGHT_SKY)
        compose.setContent { Column { mapSourceNotes(health).forEach { Text(it) } } }
        compose.onNodeWithText(note(R.string.source_slow, R.string.source_dwd_maps)).assertIsDisplayed()
        compose.onNodeWithText(note(R.string.source_slow, R.string.source_bright_sky)).assertDoesNotExist()
    }

    @Test fun theRadarShowsTheNoteWhereNothingElseIsWrong() {
        compose.setContent { RadarStatusHint(false, false, 10, 10, RadarNetStatus.State(), listOf("the map service is slow"), Modifier) {} }
        compose.onNodeWithText("the map service is slow").assertIsDisplayed()
    }

    @Test fun withoutANoteTheRadarsHintStaysAway() {
        compose.setContent { RadarStatusHint(false, false, 10, 10, RadarNetStatus.State(), emptyList(), Modifier) {} }
        compose.onNodeWithText(app.getString(R.string.radar_reload)).assertDoesNotExist()
        compose.onNodeWithText("the map service is slow").assertDoesNotExist()
    }
}
