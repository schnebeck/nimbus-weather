/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/WindScale.kt
 * The wind layer's colours by speed and their legend with the unit of the map's numbers.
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

package dev.nimbus.weather.ui.radar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nimbus.weather.R
import dev.nimbus.weather.data.model.WindUnit
import dev.nimbus.weather.ui.theme.NimbusColors
import dev.nimbus.weather.util.NBSP
import dev.nimbus.weather.util.Texts
import dev.nimbus.weather.util.Units

/** The wind layer's scale: an arrow, a barb and its number are coloured by the speed. */
internal object WindScale {
    /**
     * The speeds (km/h) from which the colour changes, each with its colour: white, from 39 km/h
     * (Beaufort 6) yellow, from 62 (8, gale) orange, from 89 (10, storm) red.
     */
    val STEPS: List<Pair<Int, Int>> = listOf(
        0 to 0xFFFFFFFF.toInt(),
        39 to 0xFFFFE08A.toInt(),
        62 to 0xFFFFA54A.toInt(),
        89 to 0xFFFF5A4A.toInt(),
    )

    /** Each step's speed in [unit], as the map writes its numbers. */
    fun numbers(unit: WindUnit): List<String> = STEPS.map { (kmh, _) -> if (kmh == 0) "0" else Units.windNumber(kmh.toDouble(), unit) }
}

/**
 * The wind layer's legend: its colours in the width of the screen, under each the speed it
 * begins with, and the [unit] of these numbers and of the numbers on the map behind the last.
 */
@Composable
internal fun WindLegend(unit: WindUnit) {
    val labelW = 48.dp
    val numbers = WindScale.numbers(unit)
    val name = stringResource(Texts.windUnit(unit))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.overlay_wind), Modifier.width(labelW), fontSize = 10.sp, color = NimbusColors.Secondary, maxLines = 1)
        Row(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))) {
            for ((_, colour) in WindScale.STEPS) Box(Modifier.weight(1f).fillMaxHeight().background(Color(colour)))
        }
    }
    Row {
        Spacer(Modifier.width(labelW))
        numbers.forEachIndexed { i, number ->
            val text = if (i == numbers.lastIndex) number + NBSP + name else number
            Text(text, Modifier.weight(1f), fontSize = 9.sp, color = NimbusColors.Tertiary, maxLines = 1)
        }
    }
}
