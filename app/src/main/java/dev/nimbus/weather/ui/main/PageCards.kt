/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/main/PageCards.kt
 * The cards of the weather page: their list, status dots and popping in when their data arrive.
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

package dev.nimbus.weather.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import dev.nimbus.weather.ui.components.CardStatus
import dev.nimbus.weather.ui.components.LocalCardStatus

/** One card of the weather page; [fullSpan] cards span all columns on a tablet. */
internal class PageItem(val key: String, val fullSpan: Boolean = false, val content: @Composable () -> Unit) {
    /** The same card with what a long press on it offers ([dev.nimbus.weather.ui.components.CardMenu]). */
    fun withMenu(menu: dev.nimbus.weather.ui.components.CardMenu) = PageItem(key, fullSpan) {
        CompositionLocalProvider(dev.nimbus.weather.ui.components.LocalCardMenu provides menu) { content() }
    }
}

/** The menus of the page's cards by card – for the small tiles inside their block. */
internal val LocalPageMenus = staticCompositionLocalOf<((dev.nimbus.weather.data.model.WeatherCard) -> dev.nimbus.weather.ui.components.CardMenu)?> { null }

/**
 * In the columns of a tablet, a card between two wide ones (or a wide one and the end) would
 * stand alone in its row, the other column empty – e.g. "precipitation today" right above the
 * hourly row: it gets the full width.
 */
internal fun spanLonely(items: List<PageItem>): List<PageItem> =
    items.mapIndexed { i, it -> if (!it.fullSpan && lonely(items.map { p -> p.fullSpan }, i)) PageItem(it.key, true, it.content) else it }

/** Whether the narrow item [i] of a list ([wide]: which items span all columns) stands alone between wide ones. */
internal fun lonely(wide: List<Boolean>, i: Int): Boolean =
    !wide[i] && (i == 0 || wide[i - 1]) && (i == wide.lastIndex || wide[i + 1])

/**
 * Which cards of a page came later than the rest: the first list of a page is there; a key that
 * joins a later list arrived (its data came in, or the card was switched on) and is [fresh] for
 * [FRESH_MS] – long enough to pop in when it is drawn, never again when it scrolls back into view.
 */
internal class Arrivals(private val clock: () -> Long = System::currentTimeMillis) {
    private var known: Set<String>? = null
    private val since = HashMap<String, Long>()

    fun note(keys: List<String>) {
        val k = known
        if (k != null) for (key in keys) if (key !in k) since[key] = clock()
        known = keys.toSet()
    }

    fun fresh(key: String): Boolean = since[key]?.let { clock() - it < FRESH_MS } == true

    companion object { const val FRESH_MS = 2_000L }
}

/**
 * The data part a card of the page shows (its status dot follows it); null: no dot (the header
 * space, banners, the footer, the model comparison loaded on demand, the note on the views and
 * the lists for arranging). The spread of the forecast has a record of its own ([cardStatusOf]).
 */
internal fun cardParts(key: String): Set<dev.nimbus.weather.data.model.DataPart>? = when (key) {
    "header-space", "offline", "sources", "models", "spread", "view-hint", "arrange", "arrange-tiles" -> null
    "alerts" -> setOf(dev.nimbus.weather.data.model.DataPart.FORECAST, dev.nimbus.weather.data.model.DataPart.ALERTS, dev.nimbus.weather.data.model.DataPart.FLOOD)
    "aqi" -> setOf(dev.nimbus.weather.data.model.DataPart.AIR_QUALITY)
    "pollen" -> setOf(dev.nimbus.weather.data.model.DataPart.POLLEN)
    "community" -> setOf(dev.nimbus.weather.data.model.DataPart.COMMUNITY)
    "gauge" -> setOf(dev.nimbus.weather.data.model.DataPart.GAUGES)
    "bathing" -> setOf(dev.nimbus.weather.data.model.DataPart.BATHING)
    // the cards showing the hours and quarter hours ahead: by the radar's nowcast where it covers them
    // (and the sky of the hours with MOSMIX weighed in)
    "hourly", "daily" -> setOf(dev.nimbus.weather.data.model.DataPart.FORECAST, dev.nimbus.weather.data.model.DataPart.NOWCAST, dev.nimbus.weather.data.model.DataPart.MOSMIX)
    "precip" -> setOf(dev.nimbus.weather.data.model.DataPart.FORECAST, dev.nimbus.weather.data.model.DataPart.NOWCAST)
    // the values now: the station's readings where it measures
    "tiles" -> setOf(dev.nimbus.weather.data.model.DataPart.FORECAST, dev.nimbus.weather.data.model.DataPart.STATION)
    else -> if (key.startsWith("tile-")) setOf(dev.nimbus.weather.data.model.DataPart.FORECAST, dev.nimbus.weather.data.model.DataPart.STATION)
        else setOf(dev.nimbus.weather.data.model.DataPart.FORECAST)
}

/** Status of the card [key] when [stale] parts still show older values. */
internal fun cardStatus(key: String, stale: Set<dev.nimbus.weather.data.model.DataPart>): CardStatus? =
    cardParts(key)?.let { parts -> if (parts.any { it in stale }) CardStatus.STALE else CardStatus.FRESH }

/**
 * Whether the card [key] shows today's readings beside the forecast (the hours over, measured):
 * they are the look-back's, fetched when the place's page is shown - until they are there the
 * card still changes, so it is as current as the look-back.
 */
internal fun showsLookBack(key: String): Boolean = key == "daily" || key == "precip" || key == "pressure-chart"

/**
 * Status of the card [key] by all it shows: its parts ([stale]: the ones out of date) and, where
 * it shows today's readings ([showsLookBack]), the look-back ([lookBackCurrent]).
 */
internal fun cardStatus(key: String, stale: Set<dev.nimbus.weather.data.model.DataPart>, lookBackCurrent: Boolean): CardStatus? =
    cardStatus(key, stale)?.let { byParts -> if (showsLookBack(key) && !lookBackCurrent) CardStatus.STALE else byParts }

/**
 * The status of card [key]: by its parts and the look-back, the spread of the forecast by its own
 * record. The look-back's record is read only by the cards showing it: its events draw no other.
 */
@Composable
private fun cardStatusOf(key: String, stale: Set<dev.nimbus.weather.data.model.DataPart>, shelf: dev.nimbus.weather.data.repo.Shelf, placeId: String): CardStatus? =
    if (key == "spread") { if (shelf.spreadState(placeId) == dev.nimbus.weather.data.repo.RecordState.CURRENT) CardStatus.FRESH else CardStatus.STALE }
    else cardStatus(key, stale, lookBackCurrent = !showsLookBack(key) || shelf.lookBackState(placeId) == dev.nimbus.weather.data.repo.RecordState.CURRENT)

/**
 * One card of the page: popping in when it arrived, with its status dot – read from the records of
 * its parts: when one of them goes out of date or arrives, this card alone is drawn anew.
 */
@Composable
internal fun Card(item: PageItem, arrivals: Arrivals, placeId: String) {
    val shelf = LocalShelf.current
    val stale = cardParts(item.key)?.filterTo(mutableSetOf()) { shelf.stateOf(placeId, it) != dev.nimbus.weather.data.repo.RecordState.CURRENT }.orEmpty()
    // the protocol of the view (debug builds): each card drawn, with the parts it shows out of date
    if (dev.nimbus.weather.BuildConfig.DEBUG) android.util.Log.d("NimbusCard", "$placeId ${item.key} stale=$stale")
    PopIn(arrivals.fresh(item.key)) {
        CompositionLocalProvider(LocalCardStatus provides cardStatusOf(item.key, stale, shelf, placeId)) {
            Box(Modifier.testTag("card-${item.key}")) { item.content() }
        }
    }
}

/** The model of what is current ([dev.nimbus.weather.data.repo.Shelf]) – provided by the app's root. */
val LocalShelf = androidx.compose.runtime.staticCompositionLocalOf {
    dev.nimbus.weather.data.repo.Shelf(kotlinx.coroutines.MainScope())
}

/** Overshoots a little before it settles – the "pop". */
private val Pop = androidx.compose.animation.core.Easing { t -> val x = t - 1f; x * x * (2.70158f * x + 1.70158f) + 1f }

/**
 * A card that arrives: first its place opens in the list (the cards below slide down), then it
 * pops in from small to its size. [fresh] false: simply there (the same layout, so a card never
 * loses its state when the flag changes).
 */
@Composable
private fun PopIn(fresh: Boolean, content: @Composable () -> Unit) {
    val state = remember { androidx.compose.animation.core.MutableTransitionState(!fresh).apply { targetState = true } }
    androidx.compose.animation.AnimatedVisibility(
        state,
        enter = androidx.compose.animation.expandVertically(
            androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            expandFrom = Alignment.Top, clip = false,
        ) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(380, delayMillis = 240, easing = Pop), initialScale = 0.6f) +
            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, delayMillis = 240)),
    ) { content() }
}

/**
 * Cards shown open for the moment, their fold in the settings kept: a widget part led to them.
 * Folding one of them folds it back.
 */
internal class OpenForNow {
    var cards by androidx.compose.runtime.mutableStateOf(emptySet<dev.nimbus.weather.data.model.WeatherCard>())
}
internal val LocalOpenForNow = androidx.compose.runtime.staticCompositionLocalOf { OpenForNow() }

/**
 * [content]'s card folds on the weather page to its title and one line – kept per card in the
 * settings, so it opens again as it was left.
 */
@androidx.compose.runtime.Composable
internal fun Foldable(card: dev.nimbus.weather.data.model.WeatherCard, content: @androidx.compose.runtime.Composable () -> Unit) {
    val settingsFolded = card in LocalSettings.current.foldedCards
    val forNow = LocalOpenForNow.current
    val folded = settingsFolded && card !in forNow.cards
    val update = LocalSettingsUpdater.current
    val fold = dev.nimbus.weather.ui.components.CardFold(folded) {
        if (settingsFolded && card in forNow.cards) forNow.cards -= card
        else update { s -> s.copy(foldedCards = if (card in s.foldedCards) s.foldedCards - card else s.foldedCards + card) }
    }
    androidx.compose.runtime.CompositionLocalProvider(dev.nimbus.weather.ui.components.LocalCardFold provides fold) { content() }
}
