/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/SourceHealthTest.kt
 * A source that answers slowly or not at all is named; the device's own connection is not blamed on it.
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

import dev.nimbus.weather.util.Source
import dev.nimbus.weather.util.SourceHealth
import dev.nimbus.weather.util.SourceHealth.Trouble
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceHealthTest {
    private var clock = 1_000_000L
    private val health = SourceHealth(now = { clock })
    private val maps = Source.DWD_MAPS.domain
    private val files = Source.DWD_FILES.domain
    private val sky = Source.BRIGHT_SKY.domain
    private val sat = Source.EUMETVIEW.domain
    private val model = Source.OPEN_METEO.domain
    private val mapsSlow = listOf(Trouble(Source.DWD_MAPS, silent = false))
    private val nothing = emptyList<Trouble>()

    private fun quick(host: String, times: Int) = repeat(times) { health.answered(host, 400, 200) }
    private fun slow(host: String, times: Int) = repeat(times) { health.answered(host, 9_000, 200) }
    private fun none(host: String, times: Int) = repeat(times) { health.unanswered(host) }
    private fun later(minutes: Int) { clock += minutes * 60_000L }
    private fun troubled() = health.troubled.value

    @Test fun theWaitsMeasuredOnTheFirstOfJanuaryAreTrouble() {
        listOf(14_166L, 11_610L, 7_340L, 16_565L).forEach { health.answered(maps, it, 200) }
        quick(files, 3)
        quick(sky, 3)
        assertEquals(mapsSlow, troubled())
    }

    @Test fun fewerThanThreeCallsTellNothing() {
        quick(model, 3)
        slow(maps, 2)
        assertEquals(nothing, troubled())
        slow(maps, 1)
        assertEquals(mapsSlow, troubled())
    }

    @Test fun halfOfTheCallsSlowIsTroubleFewerAreNot() {
        quick(model, 3)
        slow(maps, 1)
        quick(maps, 2)
        assertEquals(nothing, troubled())
        slow(maps, 1)
        assertEquals(mapsSlow, troubled())
    }

    @Test fun aWaitJustUnderFiveSecondsIsNotSlow() {
        quick(model, 3)
        repeat(3) { health.answered(maps, SourceHealth.SLOW_MS - 1, 200) }
        assertEquals(nothing, troubled())
        repeat(3) { health.answered(maps, SourceHealth.SLOW_MS, 200) }
        assertEquals(mapsSlow, troubled())
    }

    @Test fun turnedAwayAsOverloadedCountsLikeSlow() {
        quick(model, 3)
        repeat(3) { health.answered(maps, 100, 503) }
        assertEquals(mapsSlow, troubled())
    }

    @Test fun aPictureTheServiceDoesNotHaveIsNoTrouble() {
        quick(model, 3)
        repeat(8) { health.answered(sat, 150, 502) }
        assertEquals(nothing, troubled())
    }

    @Test fun whereNoCallGotAnAnswerTheSourceIsSilent() {
        quick(model, 3)
        none(maps, 3)
        assertEquals(listOf(Trouble(Source.DWD_MAPS, silent = true)), troubled())
        slow(maps, 1)
        assertEquals(mapsSlow, troubled())
    }

    @Test fun afterThreeMinutesOldCallsDoNotCount() {
        quick(model, 3)
        slow(maps, 4)
        clock += SourceHealth.WINDOW_MS - 1
        health.refresh()
        assertEquals(mapsSlow, troubled())
        clock += 2
        health.refresh()
        assertEquals(nothing, troubled())
    }

    @Test fun quickAnswersAfterwardsEndTheTrouble() {
        quick(model, 3)
        slow(maps, 3)
        quick(maps, 3)
        assertEquals(mapsSlow, troubled())
        quick(maps, 1)
        assertEquals(nothing, troubled())
    }

    @Test fun onlyTheLatestEightCallsCount() {
        quick(model, 3)
        none(maps, 20)
        quick(maps, 4)
        assertEquals(1, troubled().size)
        quick(maps, 1)
        assertEquals(nothing, troubled())
    }

    @Test fun withoutAnotherHostToTellNoSourceIsNamed() {
        slow(maps, 4)
        none(files, 3)
        assertEquals(nothing, troubled())
        quick(model, 2)
        assertEquals(nothing, troubled())
        quick(sky, 1)
        assertEquals(listOf(Trouble(Source.DWD_MAPS, silent = false), Trouble(Source.DWD_FILES, silent = true)), troubled())
    }

    @Test fun witnessesOfTheLastQuarterHourStillTell() {
        quick(model, 3)
        later(14)
        slow(maps, 3)
        assertEquals(mapsSlow, troubled())
        later(2)
        slow(maps, 3)
        assertEquals(nothing, troubled())
    }

    @Test fun otherHostsSlowJustNowOutweighGoodAnswersBefore() {
        quick(model, 3)
        later(5)
        slow(maps, 4)
        assertEquals(mapsSlow, troubled())
        slow(model, 1)
        slow(sky, 2)
        assertEquals(nothing, troubled())
    }

    @Test fun hostsThatAreNotWatchedAreWitnessesAsWell() {
        quick("tiles.openfreemap.org", 3)
        slow(maps, 4)
        assertEquals(mapsSlow, troubled())
        later(1)
        none("nominatim.openstreetmap.org", 1)
        none("data.sensor.community", 2)
        assertEquals(nothing, troubled())
    }

    @Test fun oneSlowCallElsewhereDoesNotClearTheSource() {
        quick(model, 3)
        slow(maps, 4)
        slow("thredds.met.no", 1)
        assertEquals(mapsSlow, troubled())
    }

    @Test fun twoOperatorsTroubledWhileAThirdAnswersWellAreBothNamed() {
        slow(sat, 3)
        none(maps, 3)
        quick(sky, 3)
        assertEquals(listOf(Trouble(Source.DWD_MAPS, silent = true), Trouble(Source.EUMETVIEW, silent = false)), troubled())
    }

    @Test fun theFileServersWaitsTellNothingItsFailuresDo() {
        quick(model, 3)
        slow(files, 8)
        assertEquals(nothing, troubled())
        none(files, 4)
        assertEquals(listOf(Trouble(Source.DWD_FILES, silent = false)), troubled())
        none(files, 4)
        assertEquals(listOf(Trouble(Source.DWD_FILES, silent = true)), troubled())
    }

    @Test fun anotherSourceOfTheSameOperatorIsNoWitness() {
        slow(maps, 3)
        quick(files, 8)
        assertEquals(nothing, troubled())
    }

    @Test fun aHostThatIsNotWatchedIsNeverNamed() {
        quick(model, 3)
        none("thredds.met.no", 8)
        none("ensemble-api.open-meteo.com", 8)
        assertEquals(nothing, troubled())
        assertNull(Source.of("ensemble-api.open-meteo.com"))
        assertEquals(Source.OPEN_METEO, Source.of("api.open-meteo.com"))
    }
}
