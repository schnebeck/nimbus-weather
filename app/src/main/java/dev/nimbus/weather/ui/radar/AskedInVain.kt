/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/AskedInVain.kt
 * What was asked for and did not come is not asked for again at once.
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

import java.util.concurrent.ConcurrentHashMap

/**
 * Remembers what was asked for in vain. A picture the service does not have is wanted again on
 * every beat of the playback; asked for each time, it would mean several requests a second for
 * something that is not there. So what did not come [waits] for [waitMs] before it is asked for
 * again. [now]: the clock (ms).
 */
internal class AskedInVain(private val waitMs: Long = WAIT_MS, private val now: () -> Long = System::currentTimeMillis) {
    private val at = ConcurrentHashMap<String, Long>()

    /** [key] was asked for: it [came], or it did not. */
    fun asked(key: String, came: Boolean) {
        if (came) at.remove(key) else at[key] = now()
    }

    /** Is [key] not to be asked for yet? */
    fun waits(key: String): Boolean {
        val last = at[key] ?: return false
        return now() - last < waitMs
    }

    companion object {
        const val WAIT_MS = 30_000L
    }
}
