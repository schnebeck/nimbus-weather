/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/data/model/Settings.kt
 * User settings: forecast model, units (defaults by country) and options.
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

package dev.nimbus.weather.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ForecastModel(
    val openMeteoId: String,
    /**
     * A regional model of a single grid: its name and grid. It has data only for its area and its
     * first two or three days – elsewhere and after them the gap fill (Open-Meteo's best match).
     */
    val part: ModelPart? = null,
) {
    DWD_ICON("icon_seamless"),
    BEST_MATCH("best_match"),
    ECMWF("ecmwf_ifs025"),
    METEO_FRANCE("meteofrance_seamless"),
    /** MET Nordic (MET Norway): Scandinavia and northern Germany. */
    MET_NORWAY("metno_nordic", ModelPart("metno_nordic", "MET Nordic", 1.0)),
    /** KNMI Harmonie (Netherlands): the Netherlands and north-western Germany. */
    KNMI("knmi_harmonie_arome_netherlands", ModelPart("knmi_harmonie_arome_netherlands", "KNMI Harmonie", 2.0)),
    /** DMI Harmonie (Denmark): much of northern, western and central Europe. */
    DMI("dmi_harmonie_arome_europe", ModelPart("dmi_harmonie_arome_europe", "DMI Harmonie", 2.0)),
    /** UK Met Office (UKV): the British Isles and around them. */
    UKMO("ukmo_uk_deterministic_2km", ModelPart("ukmo_uk_deterministic_2km", "UK Met Office", 2.0)),
    /** MeteoSwiss ICON-CH1 and -CH2: Switzerland and the Alps. */
    METEOSWISS_CH1("meteoswiss_icon_ch1", ModelPart("meteoswiss_icon_ch1", "MeteoSwiss ICON-CH1", 1.0)),
    METEOSWISS_CH2("meteoswiss_icon_ch2", ModelPart("meteoswiss_icon_ch2", "MeteoSwiss ICON-CH2", 2.0)),
    /** GeoSphere Austria AROME: Austria and the Alps. */
    GEOSPHERE("geosphere_arome_austria", ModelPart("geosphere_arome_austria", "GeoSphere AROME", 2.5)),
    /** ItaliaMeteo ICON-2I: Italy and the Alps. */
    ITALIA("italia_meteo_arpae_icon_2i", ModelPart("italia_meteo_arpae_icon_2i", "ItaliaMeteo ICON-2I", 2.2)),
}

@Serializable
enum class TemperatureUnit { CELSIUS, FAHRENHEIT }

@Serializable
enum class WindUnit { KMH, MS, MPH, KNOTS, BEAUFORT }

@Serializable
enum class PrecipitationUnit { MM, INCH }

/**
 * Cards of the weather page that can be sorted and switched off in the settings. [TILES] is the
 * block of small tiles (feels like … pressure), which have an order of their own.
 */
@Serializable
enum class WeatherCard {
    ALERTS, HOURLY, DAILY, PRECIPITATION, RADAR, FEELS_LIKE, UV_INDEX, WIND, HUMIDITY, VISIBILITY, PRESSURE,
    SUN, MOON, AIR_QUALITY, POLLEN, GAUGES, BATHING, COMMUNITY, MODELS, SPREAD, TILES, PRESSURE_CHART;

    companion object {
        /** Default order of the page below the alerts (which always stay on top). */
        val DEFAULT_ORDER = listOf(PRECIPITATION, HOURLY, DAILY, RADAR, TILES, PRESSURE_CHART, SUN, MOON, AIR_QUALITY, POLLEN, GAUGES, BATHING, COMMUNITY, MODELS, SPREAD)
        /** Alternatives that are off until switched on (e.g. the pressure chart next to the small tile). */
        val OPT_IN = setOf(PRESSURE_CHART)
        val DEFAULT_TILES = listOf(FEELS_LIKE, UV_INDEX, WIND, HUMIDITY, VISIBILITY, PRESSURE)

        // How much each card matters to most people – it decides the views ([PageView]), not the
        // order: the core, then the pollen (for many a must), the small tiles, sky and air, the special.
        val CORE = setOf(PRECIPITATION, HOURLY, DAILY, RADAR)
        val SKY = setOf(SUN, MOON, AIR_QUALITY)
        val SPECIAL = setOf(GAUGES, BATHING, COMMUNITY, MODELS, SPREAD, PRESSURE_CHART)
    }
}

/**
 * The weather page at a glance: [COMPACT] the core and the pollen; [NORMAL] all, sky, air and the
 * special cards folded; [FULL] all open.
 */
enum class PageView { COMPACT, NORMAL, FULL }

/** Colour scale of the radar: high-contrast (green/yellow/red, turquoise/white/violet) or the calm blue one (blue/violet/magenta, grey/white). */
@Serializable
enum class RadarColors { CONTRAST, BLUE }

/** Layers over the radar that can be on when it opens. */
@Serializable
enum class RadarOverlay { TEMPERATURE, WIND, SATELLITE, LIGHTNING, WARNINGS }

@Serializable
data class Settings(
    /** Open-Meteo's best match unless chosen otherwise: it takes the finest model for each place. */
    val model: ForecastModel = ForecastModel.BEST_MATCH,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH,
    val precipitationUnit: PrecipitationUnit = PrecipitationUnit.MM,
    val useStationObservations: Boolean = true,
    /** The wind as barbs (where it comes from, its strength in strokes) instead of arrows (where it blows to). */
    val windBarbs: Boolean = false,
    val animationsEnabled: Boolean = true,
    /** Status and navigation bar hidden; a swipe from the edge shows them for a moment. Double-tapping the sky switches it. */
    val fullscreen: Boolean = false,
    /** A full-screen button in the top bar as well (off: the double-tap only). */
    val fullscreenButton: Boolean = false,
    /**
     * Keep the radar loop of the place last seen on the radar loaded ahead: while the app is
     * shown, and about every half hour in the background while the battery is not low.
     */
    val preloadRadar: Boolean = true,
    /** … over mobile data too (off: Wi-Fi only). */
    val preloadRadarMobile: Boolean = false,
    /** Pollen types shown in the pollen card (at least one). */
    val pollenTypes: Set<PollenType> = PollenType.entries.toSet(),
    /** Cards the user switched off. */
    val hiddenCards: Set<WeatherCard> = emptySet(),
    /** Opt-in cards ([WeatherCard.OPT_IN]) the user switched on. */
    val enabledCards: Set<WeatherCard> = emptySet(),
    /** Cards folded on the weather page to their title and one line (the arrow in their title). */
    val foldedCards: Set<WeatherCard> = emptySet(),
    /** Today in the 10-day forecast closed by the user: it opens closed from then on (until opened again). */
    val todayClosed: Boolean = false,
    /** Own order of the cards (see [orderedCards]); empty = default. */
    val cardOrder: List<WeatherCard> = emptyList(),
    /** Own order of the small tiles (see [orderedTiles]); empty = default. */
    val tileOrder: List<WeatherCard> = emptyList(),
    val radarColors: RadarColors = RadarColors.BLUE,
    /**
     * The radar opens on "now" and plays by itself once the forecast is loaded (the past loads
     * meanwhile); off, it stays on "now" until play is pressed.
     */
    val radarAutoplay: Boolean = true,
    /**
     * While the radar plays, the satellite's clouds move from one picture to the next along their
     * motion; off, the two pictures are blended in place (less to compute on every beat).
     */
    val satelliteMotion: Boolean = true,
    /** The radar's zoom as the full view was last left; the preview shows the same scale. Null: the defaults. */
    val radarZoom: Double? = null,
    /** Layers on when the radar opens (each can be switched there as before). */
    val radarOverlays: Set<RadarOverlay> = emptySet(),
    /**
     * Precipitation as a chart of its own under the temperature (10-day forecast, look-back):
     * amount and chance; off, the bars stay in the temperature chart (one combined chart).
     */
    val separatePrecipitation: Boolean = true,
    /**
     * Today's chart in the 10-day forecast: the coloured curve the readings alone and the dashed
     * one the forecast of the whole day, as in the look-back's course of the day; off, the
     * coloured curve goes on as the forecast from the last reading on.
     */
    val todayMeasuredVsForecast: Boolean = false,
    /** The precipitation card on a dry day: one line with the next precipitation – off, hidden. */
    val showDryPrecipitation: Boolean = true,
    /** The note at the end of the weather page offering the views ([PageView]) was answered or closed. */
    val viewHintDone: Boolean = false,
    /** Radius of the bathing water card in km. */
    val bathingRadiusKm: Int = 50,
    /** Favourite bathing waters (EU ids), shown at any distance. */
    val bathingFavorites: Set<String> = emptySet(),
    /**
     * The DWD's weather warnings from this level on (1 weather warning … 4 extreme): the warnings
     * card shows them, the weaker ones in a line of their own, and the notices tell of them.
     */
    val warningLevel: Int = 2,
    /** Notices at all (off until switched on: the system's permission is asked for then). */
    val notices: Boolean = false,
    /** … of the weather warnings from [warningLevel] on. */
    val noticeWarnings: Boolean = true,
    /** … of the gauges reaching an alert level ([gaugeStage]): those shown for the place and the [watchedGauges]. */
    val noticeGauges: Boolean = true,
    /** The alert level from which a gauge is told of (1–3). */
    val gaugeStage: Int = 1,
    /** … of the states' flood warnings for the place. */
    val noticeFloods: Boolean = false,
    /** … of precipitation coming after hours without ([dev.nimbus.weather.notify.Notices.rain]). */
    val noticeRain: Boolean = true,
    /** Gauges marked with the star: told of wherever the place shown is. */
    val watchedGauges: List<WatchedGauge> = emptyList(),
) {
    fun shows(card: WeatherCard) = if (card in WeatherCard.OPT_IN) card in enabledCards else card !in hiddenCards

    /** Switches a card on or off. */
    fun withCard(card: WeatherCard, on: Boolean): Settings =
        if (card in WeatherCard.OPT_IN) copy(enabledCards = if (on) enabledCards + card else enabledCards - card)
        else copy(hiddenCards = if (on) hiddenCards - card else hiddenCards + card)

    /** The page order: the user's, cards added in later versions at their default place. */
    fun orderedCards(): List<WeatherCard> = merged(cardOrder, WeatherCard.DEFAULT_ORDER)
    fun orderedTiles(): List<WeatherCard> = merged(tileOrder, WeatherCard.DEFAULT_TILES)

    /**
     * The cards [shown] on the page in a new order: they take the places they had among all
     * cards, those not on the page (hidden, without data here) keep theirs.
     */
    fun withPageOrder(shown: List<WeatherCard>): Settings = copy(cardOrder = placed(orderedCards(), shown))
    /** The small tiles [shown] in a new order, as [withPageOrder]. */
    fun withTileOrder(shown: List<WeatherCard>): Settings = copy(tileOrder = placed(orderedTiles(), shown))

    /** The page as [view] has it: which cards are on and which folded; the order stays. */
    fun withView(view: PageView): Settings {
        val extra = WeatherCard.SKY + WeatherCard.SPECIAL
        return when (view) {
            PageView.COMPACT -> copy(
                hiddenCards = extra + WeatherCard.TILES - WeatherCard.OPT_IN,
                enabledCards = enabledCards - WeatherCard.OPT_IN, foldedCards = emptySet(),
            )
            PageView.NORMAL -> copy(hiddenCards = emptySet(), foldedCards = extra)
            PageView.FULL -> copy(hiddenCards = emptySet(), foldedCards = emptySet())
        }
    }

    /** The view the page is in; null: arranged by hand, none of them. */
    fun view(): PageView? = PageView.entries.firstOrNull { v ->
        val s = withView(v)
        s.hiddenCards == hiddenCards && s.enabledCards == enabledCards && s.foldedCards == foldedCards
    }

    companion object {
        /** [all] with the places of the cards in [shown] taken by them in their new order. */
        private fun placed(all: List<WeatherCard>, shown: List<WeatherCard>): List<WeatherCard> {
            val set = shown.toSet()
            val next = shown.filter { it in all }.iterator()
            return all.map { if (it in set && next.hasNext()) next.next() else it }
        }

        /** [own] order with the cards it lacks inserted after their default predecessor. */
        fun merged(own: List<WeatherCard>, default: List<WeatherCard>): List<WeatherCard> {
            val out = own.filter { it in default }.distinct().toMutableList()
            default.forEachIndexed { i, c ->
                if (c in out) return@forEachIndexed
                val before = default.subList(0, i).lastOrNull { it in out }
                out.add(before?.let { out.indexOf(it) + 1 } ?: 0, c)
            }
            return out
        }

        private val FAHRENHEIT_COUNTRIES = setOf("US", "LR", "MM", "BS", "BZ", "KY", "PW", "FM", "MH")

        /** Defaults for a first start: units as customary in the country of the device locale. */
        fun forLocale(locale: java.util.Locale): Settings {
            val country = locale.country.uppercase()
            val imperial = country in FAHRENHEIT_COUNTRIES
            return Settings(
                temperatureUnit = if (imperial) TemperatureUnit.FAHRENHEIT else TemperatureUnit.CELSIUS,
                windUnit = if (imperial || country == "GB") WindUnit.MPH else WindUnit.KMH,
                precipitationUnit = if (imperial) PrecipitationUnit.INCH else PrecipitationUnit.MM,
            )
        }
    }
}

/**
 * The forecast model for [place]: its own, else the one of the settings – "my location" moves, it
 * always takes the settings' one.
 */
fun Settings.modelFor(place: Place): ForecastModel = place.model?.takeIf { !place.isCurrentLocation } ?: model

/** A single model of Open-Meteo: its id, its name, the width of its grid in km. */
@Serializable
data class ModelPart(val id: String, val name: String, val km: Double)

/**
 * The single models Open-Meteo's best match is made of in Europe, finest first: where two give the
 * very same values (a regional model and its European version), the finer is named.
 */
val BestMatchParts = listOf(
    ModelPart("metno_nordic", "MET Nordic", 1.0),
    ModelPart("meteoswiss_icon_ch1", "MeteoSwiss ICON-CH1", 1.0),
    ModelPart("meteofrance_arome_france_hd", "Météo-France AROME HD", 1.5),
    ModelPart("icon_d2", "DWD ICON-D2", 2.0),
    ModelPart("meteoswiss_icon_ch2", "MeteoSwiss ICON-CH2", 2.0),
    ModelPart("knmi_harmonie_arome_netherlands", "KNMI Harmonie", 2.0),
    ModelPart("dmi_harmonie_arome_europe", "DMI Harmonie", 2.0),
    ModelPart("ukmo_uk_deterministic_2km", "UK Met Office", 2.0),
    ModelPart("italia_meteo_arpae_icon_2i", "ItaliaMeteo ICON-2I", 2.2),
    ModelPart("meteofrance_arome_france", "Météo-France AROME", 2.5),
    ModelPart("geosphere_arome_austria", "GeoSphere AROME", 2.5),
    ModelPart("knmi_harmonie_arome_europe", "KNMI Harmonie Europe", 5.5),
    ModelPart("icon_eu", "DWD ICON-EU", 7.0),
    ModelPart("ecmwf_ifs", "ECMWF IFS", 9.0),
    ModelPart("ukmo_global_deterministic_10km", "UK Met Office Global", 10.0),
    ModelPart("meteofrance_arpege_europe", "Météo-France ARPEGE", 11.0),
    ModelPart("icon_global", "DWD ICON", 13.0),
    ModelPart("ecmwf_ifs025", "ECMWF IFS", 25.0),
)

/** Models shown in the model comparison chart (Open-Meteo ids and display names). */
val ComparisonModels = listOf(
    "icon_d2" to "ICON-D2 (DWD)",
    "icon_eu" to "ICON-EU (DWD)",
    "ecmwf_ifs025" to "ECMWF IFS",
    "meteofrance_seamless" to "ARPEGE/AROME",
    "ukmo_seamless" to "UK Met Office",
    "knmi_seamless" to "KNMI Harmonie",
    "metno_seamless" to "MET Norway",
    "gfs_seamless" to "NOAA GFS",
)

/** A gauge marked with the star: its id, names and position (the gauges near it are asked for to find it). */
@Serializable
data class WatchedGauge(val uuid: String, val name: String, val water: String, val latitude: Double, val longitude: Double)
