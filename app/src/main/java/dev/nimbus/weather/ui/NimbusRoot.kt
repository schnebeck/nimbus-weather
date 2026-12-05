/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/NimbusRoot.kt
 * Top-level navigation between weather pages, radar, places and settings.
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

package dev.nimbus.weather.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nimbus.weather.ui.components.ExplainHost
import dev.nimbus.weather.ui.main.MainScreen
import dev.nimbus.weather.ui.places.PlacesScreen
import dev.nimbus.weather.ui.radar.RadarScreen
import dev.nimbus.weather.ui.settings.SettingsScreen

@Composable
fun NimbusRoot(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        viewModel.onLocationPermissionResult(result.values.any { it })
    }
    val requestLocation = {
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
    }

    BackHandler(enabled = state.backStack.size > 1) { viewModel.back() }

    ExplainHost {
    CompositionLocalProvider(
        dev.nimbus.weather.ui.main.LocalSettingsUpdater provides viewModel::updateSettings,
        dev.nimbus.weather.ui.main.LocalShelf provides viewModel.shelf,
    ) {
    // Full screen (setting), or – with button navigation – the app ending above the buttons on
    // this dark ground; with gesture navigation the sky goes on under the handle
    dev.nimbus.weather.ui.components.SystemBarsVisibility(state.settings.fullscreen)
    val navMode = dev.nimbus.weather.ui.components.navBarMode(state.settings.fullscreen, dev.nimbus.weather.ui.components.hasNavButtons())
    val reserve = navMode == dev.nimbus.weather.ui.components.NavBarMode.RESERVED
    Box(Modifier.fillMaxSize().background(Color(0xFF0E1726))) {
        if (!state.initialized) return@Box
        CompositionLocalProvider(dev.nimbus.weather.ui.components.LocalNavBarReserved provides reserve) {
        AnimatedContent(
            modifier = if (reserve) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier,
            targetState = state.screen,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.96f)) togetherWith
                    (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 1.02f))
            },
            contentKey = { it::class },
            label = "screen",
        ) { screen ->
            when (screen) {
                Screen.Main -> MainScreen(
                    state = state,
                    onSelect = viewModel::select,
                    onRefresh = viewModel::refresh,
                    onOpenRadar = { viewModel.navigate(Screen.Radar(it)) },
                    onOpenRadarDay = { id, day -> viewModel.navigate(Screen.Radar(id, day)) },
                    onOpenLightning = { id -> viewModel.navigate(Screen.Radar(id, lightning = true)) },
                    onOpenPlaces = { viewModel.navigate(Screen.Places) },
                    onRequestModels = viewModel::loadModels,
                    onRequestSpread = viewModel::loadSpread,
                    onRequestHistory = { viewModel.loadHistory(it) },
                    onRequestLocation = requestLocation,
                    onSidebar = viewModel::onSidebar,
                    onJumped = viewModel::jumped,
                )
                Screen.Places -> PlacesScreen(
                    state = state,
                    search = viewModel::search,
                    onAdd = { viewModel.addPlace(it); viewModel.back() },
                    onRemove = viewModel::removePlace,
                    onReorder = viewModel::reorderPlaces,
                    onSetModel = { place, model -> viewModel.setPlaceModel(place.id, model) },
                    onDuplicate = viewModel::duplicatePlace,
                    onOpen = { viewModel.select(it); viewModel.back() },
                    onSettings = { viewModel.navigate(Screen.Settings) },
                    onRequestLocation = requestLocation,
                    onBack = { viewModel.back() },
                )
                Screen.Settings -> SettingsScreen(
                    settings = state.settings,
                    onChange = viewModel::updateSettings,
                    onOpenLicenses = { viewModel.navigate(Screen.Licenses) },
                    onBack = { viewModel.back() },
                    noticePlace = (state.pages.firstOrNull { it.id == state.selectedPlaceId } ?: state.pages.firstOrNull())?.name,
                )
                Screen.Licenses -> dev.nimbus.weather.ui.settings.LicensesScreen(onBack = { viewModel.back() })
                is Screen.Radar -> {
                    val place = state.pages.firstOrNull { it.id == screen.placeId } ?: state.pages.firstOrNull()
                    RadarScreen(place = place, temperatureUnit = state.settings.temperatureUnit, windUnit = state.settings.windUnit, windBarbs = state.settings.windBarbs, archiveDay = screen.day, lightningFirst = screen.lightning, overlays = state.settings.radarOverlays, autoplay = state.settings.radarAutoplay, satelliteMotion = state.settings.satelliteMotion,
                        startZoom = state.settings.radarZoom, onZoomLeft = { z -> viewModel.updateSettings { it.copy(radarZoom = z) } }, onBack = { viewModel.back() })
                }
            }
        }
        }
    }
    }
    }
}
