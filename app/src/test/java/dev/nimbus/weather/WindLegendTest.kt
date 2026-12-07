/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/WindLegendTest.kt
 * With the wind layer on, the radar screen's legend names the unit of the wind's numbers.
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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import dev.nimbus.weather.data.model.WindUnit
import dev.nimbus.weather.ui.radar.WindLegend
import dev.nimbus.weather.ui.radar.WindScale
import dev.nimbus.weather.util.NBSP
import dev.nimbus.weather.util.Texts
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The wind layer writes a number at every arrow. Its legend says what the numbers count in: the
 * layer's colours with the speed each begins at, and the unit behind the last.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "de-w411dp-h2400dp-xxhdpi", application = android.app.Application::class)
class WindLegendTest {
    @get:Rule val compose = createComposeRule()

    private fun name(unit: WindUnit) = ApplicationProvider.getApplicationContext<android.content.Context>().getString(Texts.windUnit(unit))

    /** The colours change at Beaufort 6, 8 and 10; the numbers are those speeds in the chosen unit. */
    @Test fun theStepsInEveryUnit() {
        assertEquals(listOf(0, 39, 62, 89), WindScale.STEPS.map { it.first })
        assertEquals(4, WindScale.STEPS.map { it.second }.toSet().size)
        assertEquals(listOf("0", "39", "62", "89"), WindScale.numbers(WindUnit.KMH))
        assertEquals(listOf("0", "6", "8", "10"), WindScale.numbers(WindUnit.BEAUFORT))
        assertEquals(listOf("0", "11", "17", "25"), WindScale.numbers(WindUnit.MS))
        assertEquals(listOf("0", "21", "33", "48"), WindScale.numbers(WindUnit.KNOTS))
        assertEquals(listOf("0", "24", "39", "55"), WindScale.numbers(WindUnit.MPH))
    }

    /** The legend names the layer and, behind its last number, the unit - whichever is chosen. */
    @Test fun theLegendNamesTheUnit() {
        var unit = WindUnit.KMH
        compose.setContent { Column { WindLegend(unit) } }
        compose.onNodeWithText("Wind").assertIsDisplayed()
        compose.onNodeWithText("39").assertIsDisplayed()
        compose.onNodeWithText("89" + NBSP + name(WindUnit.KMH)).assertIsDisplayed()
    }

    @Test fun theLegendInBeaufortAndKnots() {
        compose.setContent {
            Column {
                WindLegend(WindUnit.BEAUFORT)
                WindLegend(WindUnit.KNOTS)
            }
        }
        compose.onNodeWithText("10" + NBSP + name(WindUnit.BEAUFORT)).assertIsDisplayed()
        compose.onNodeWithText("48" + NBSP + name(WindUnit.KNOTS)).assertIsDisplayed()
    }
}
