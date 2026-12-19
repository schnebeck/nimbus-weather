/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/AskedInVainTest.kt
 * A picture that did not come is not asked for again at once.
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

import dev.nimbus.weather.ui.radar.AskedInVain
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AskedInVainTest {
    private var clock = 1_000_000L
    private val vain = AskedInVain(now = { clock })

    /** What did not come waits half a minute, then it may be asked for again. */
    @Test fun whatDidNotComeWaitsHalfAMinute() {
        assertFalse(vain.waits("picture"))
        vain.asked("picture", came = false)
        assertTrue(vain.waits("picture"))
        clock += AskedInVain.WAIT_MS - 1
        assertTrue(vain.waits("picture"))
        clock += 1
        assertFalse(vain.waits("picture"))
    }

    /** What came does not wait, nor does anything else. */
    @Test fun whatCameDoesNotWait() {
        vain.asked("picture", came = false)
        assertFalse(vain.waits("another"))
        vain.asked("picture", came = true)
        assertFalse(vain.waits("picture"))
    }
}
