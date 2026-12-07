/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/LookBackRetryTest.kt
 * The look-back of the place shown: current once loaded, asked again after a load that failed.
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

import android.app.Application
import androidx.lifecycle.viewModelScope
import dev.nimbus.weather.data.model.Place
import dev.nimbus.weather.data.model.Settings
import dev.nimbus.weather.data.remote.BrightSkySource
import dev.nimbus.weather.data.remote.CommunitySource
import dev.nimbus.weather.data.remote.HistorySource
import dev.nimbus.weather.data.remote.OpenMeteoSource
import dev.nimbus.weather.data.remote.PollenSource
import dev.nimbus.weather.data.repo.Freshness
import dev.nimbus.weather.data.repo.LocationProvider
import dev.nimbus.weather.data.repo.RecordState
import dev.nimbus.weather.data.repo.Store
import dev.nimbus.weather.data.repo.WeatherRepository
import dev.nimbus.weather.ui.MainViewModel
import dev.nimbus.weather.ui.ViewModelDeps
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The cards with today's readings wait for the look-back ([LookBackCardsTest]): so its record is
 * out of date until the place's page asked for it, current once it is loaded - and a load that
 * failed is asked again after a while, the cards do not stay yellow.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class LookBackRetryTest {
    private val server = MockWebServer()
    @Volatile private var failing = true
    @Volatile private var asked = 0

    @After fun tearDown() = server.close()

    @Test fun aFailedLookBackIsAskedAgain() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.url.queryParameter("past_days") == null) return MockResponse.Builder().code(404).build()
                asked++
                return if (failing) MockResponse.Builder().code(500).build()
                else MockResponse.Builder().code(200).body(Fixtures.text("openmeteo_history.json")).build()
            }
        }
        server.start()
        val app: Application = RuntimeEnvironment.getApplication()
        val base = server.url("/").toString().trimEnd('/')
        val offline = OkHttpClient.Builder().addInterceptor { throw java.io.IOException("offline in the test") }.build()
        val repo = WeatherRepository(OpenMeteoSource(offline), BrightSkySource(offline), CommunitySource(offline), PollenSource(offline))
        // outside the DWD's area: the look-back is the model's alone, no station to miss
        val shown = Place("a", "Madrid", latitude = 40.4168, longitude = -3.7038)
        val other = Place("b", "Sevilla", latitude = 37.3891, longitude = -5.9845)
        val store = Store(app)
        runBlocking {
            store.updateSettings { Settings(preloadRadar = false) }
            store.updatePlaces { listOf(shown, other) }
        }
        val vm = MainViewModel(app, ViewModelDeps(store, repo, LocationProvider(app), HistorySource(OkHttpClient(), base, base), offline, offline))
        try { askedAgain(vm, shown, other) } finally {
            // the store is one per process: the next test finds it as it was, and this view model works no more
            vm.viewModelScope.cancel()
            runBlocking { store.updatePlaces { emptyList() }; store.updateSettings { Settings() } }
        }
    }

    private fun askedAgain(vm: MainViewModel, shown: Place, other: Place) {
        until("started") { vm.state.value.initialized && vm.state.value.selectedPlaceId == shown.id && vm.state.value.states[shown.id] != null }
        vm.onResume()
        // the page of the place shown asks for its look-back: the load fails
        vm.loadHistory(shown.id)
        until("the failed load") { vm.state.value.states[shown.id]?.historyError == true }
        assertEquals(RecordState.STALE, vm.shelf.lookBack(shown.id).state)
        assertEquals(1, asked)
        // after the pause it is asked again by itself - and is current
        failing = false
        shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(Freshness.STALE_RETRY_MS))
        until("the look-back") { vm.state.value.states[shown.id]?.history != null && vm.shelf.lookBack(shown.id).state == RecordState.CURRENT }
        assertEquals(2, asked)
        // the place not shown was not asked for: its look-back is not current
        assertEquals(RecordState.STALE, vm.shelf.lookBack(other.id).state)
    }

    private fun until(what: String, done: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!done()) {
            shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20))
            if (System.currentTimeMillis() > end) throw AssertionError("not reached: $what")
            Thread.sleep(20)
        }
    }
}
