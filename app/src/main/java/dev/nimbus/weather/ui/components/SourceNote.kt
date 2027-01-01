/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/components/SourceNote.kt
 * The note that a source answers slowly or not at all: its words, and its line on the weather page.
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
package dev.nimbus.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nimbus.weather.NimbusApp
import dev.nimbus.weather.R
import dev.nimbus.weather.util.Source
import dev.nimbus.weather.util.SourceHealth
import kotlinx.coroutines.delay

const val SOURCE_RECHECK_MS = 20_000L

/** The app's record of how its sources answer (none where the app runs without its services). */
@Composable
fun appHealth(): SourceHealth? = (LocalContext.current.applicationContext as? NimbusApp)?.container?.health

/**
 * The sources that answer slowly or not at all right now, by [health]. While the app is shown
 * they are judged anew at once and then every [SOURCE_RECHECK_MS], so that trouble ends by the
 * clock where no call follows; the loop ends with the screen that shows it.
 */
@Composable
fun sourceTrouble(health: SourceHealth? = appHealth()): List<SourceHealth.Trouble> {
    health ?: return emptyList()
    LaunchedWhileShown(health) {
        while (true) {
            health.refresh()
            delay(SOURCE_RECHECK_MS)
        }
    }
    return health.troubled.collectAsState().value
}

/** What is told of a troubled source: its name with what the app takes from it, and how it answers. */
@Composable
fun sourceNote(trouble: SourceHealth.Trouble): String {
    val name = stringResource(
        when (trouble.source) {
            Source.DWD_MAPS -> R.string.source_dwd_maps
            Source.DWD_FILES -> R.string.source_dwd_files
            Source.BRIGHT_SKY -> R.string.source_bright_sky
            Source.OPEN_METEO -> R.string.source_open_meteo
            Source.EUMETVIEW -> R.string.source_eumetview
        },
    )
    return stringResource(if (trouble.silent) R.string.source_silent else R.string.source_slow, name)
}

/** The notes of the troubled sources the radar map draws from. */
@Composable
fun mapSourceNotes(health: SourceHealth? = appHealth()): List<String> = sourceTrouble(health).filter { it.source.onMap }.map { sourceNote(it) }

/** The note as a line of the weather page. */
@Composable
fun SourceBanner(trouble: SourceHealth.Trouble) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x55000000)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = if (trouble.silent) Icons.Outlined.CloudOff else Icons.Outlined.HourglassEmpty
        Icon(icon, null, tint = Color(0xFFFFD27A), modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(sourceNote(trouble), fontSize = 13.sp, color = Color.White)
    }
}
