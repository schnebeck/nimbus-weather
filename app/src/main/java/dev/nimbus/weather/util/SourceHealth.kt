/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/util/SourceHealth.kt
 * Which of the app's sources answers slowly or not at all right now, told from the app's own calls.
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
package dev.nimbus.weather.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The sources whose answers are watched: the ones most of the app's pages rest on, each answering
 * within a second or two when it is well. [operator] tells sources of one house apart from
 * those of another; [onMap] marks the ones the radar map draws from.
 *
 * [timed] is off for the file server: its radar files are large, and a request sent after a
 * download was given up waits behind what of it is still on the way. How long that takes tells
 * of the line's speed as much as of the server, so only its failures count. Measured on 1 Jan
 * 2027: the newest file held 20.9 MB and came at 0.2 to 0.3 MB/s.
 */
enum class Source(val operator: String, val domain: String, val onMap: Boolean, val timed: Boolean = true) {
    DWD_MAPS("dwd", "maps.dwd.de", true),
    DWD_FILES("dwd", "opendata.dwd.de", true, timed = false),
    BRIGHT_SKY("brightsky", "api.brightsky.dev", false),
    OPEN_METEO("open-meteo", "api.open-meteo.com", false),
    EUMETVIEW("eumetsat", "view.eumetsat.int", true);

    companion object {
        fun of(host: String): Source? = entries.firstOrNull { host == it.domain }
    }
}

/**
 * How the watched sources answered in the last minutes, told from the calls the app makes anyway;
 * no call is made for it. A source is troubled when at least [LEAST] of its calls ended within
 * [WINDOW_MS] and half or more of the latest [LATEST] of them waited [slowMs] or longer for the
 * answer's first byte, got no answer, or were turned away as overloaded (503, 504). It is silent
 * when none of them got an answer.
 *
 * A source is named only with witnesses that the device's own connection is well: the calls to
 * the hosts of other operators, watched or not. [LEAST] or more of them from within [WINDOW_MS]
 * decide, else as many from within [WITNESS_MS]; where half or more of them were bad as well,
 * or there are none to tell, nothing is reported.
 *
 * Measured on 1 Jan 2027 between 18:15 and 18:21 UTC: maps.dwd.de took 7 to 17 s to the first
 * byte of valid answers, while opendata.dwd.de and api.brightsky.dev answered within 1.2 s.
 */
class SourceHealth(
    private val slowMs: Long = SLOW_MS,
    private val sourceOf: (String) -> Source? = Source::of,
    private val now: () -> Long = System::currentTimeMillis,
) {
    data class Trouble(val source: Source, val silent: Boolean)

    private class Ended(val at: Long, val bad: Boolean, val answered: Boolean)

    private val ended = HashMap<String, ArrayDeque<Ended>>()
    private val reported = MutableStateFlow<List<Trouble>>(emptyList())

    /** The troubled sources as of the last call or [refresh], in the order of [Source]. */
    val troubled: StateFlow<List<Trouble>> = reported

    /** The answer's first byte came after a wait of [waitedMs], with the status [code]. */
    fun answered(host: String, waitedMs: Long, code: Int) = note(host, Ended(now(), slow(host, waitedMs) || code in OVERLOADED, true))

    /** The call ended without an answer. */
    fun unanswered(host: String) = note(host, Ended(now(), bad = true, answered = false))

    /** Whether a wait of [waitedMs] for an answer of [host] counts as slow. */
    fun slow(host: String, waitedMs: Long) = waitedMs >= slowMs && sourceOf(host)?.timed != false

    /** Judges anew by the clock: calls older than [WINDOW_MS] do not count. */
    @Synchronized
    fun refresh() {
        reported.value = judged()
    }

    @Synchronized
    private fun note(host: String, call: Ended) {
        val calls = ended.getOrPut(host) { ArrayDeque() }
        calls.addLast(call)
        while (calls.size > LATEST) calls.removeFirst()
        reported.value = judged()
    }

    private fun judged(): List<Trouble> {
        val troubled = within(WINDOW_MS).filterValues { it.size >= LEAST && mostlyBad(it) }.mapNotNull { (host, calls) -> sourceOf(host)?.let { it to calls } }
        if (troubled.isEmpty()) return emptyList()
        val operators = troubled.map { it.first.operator }.toSet()
        fun others(ms: Long) = within(ms).filterKeys { host -> sourceOf(host)?.let { it.operator in operators } != true }.values.flatten()
        val witnesses = sequenceOf(WINDOW_MS, WITNESS_MS).map(::others).firstOrNull { it.size >= LEAST } ?: return emptyList()
        if (mostlyBad(witnesses)) return emptyList()
        return troubled.map { (source, calls) -> Trouble(source, calls.none { it.answered }) }.sortedBy { it.source.ordinal }
    }

    private fun within(ms: Long): Map<String, List<Ended>> {
        val since = now() - ms
        return ended.mapValues { (_, calls) -> calls.filter { it.at >= since } }
    }

    private fun mostlyBad(calls: List<Ended>) = calls.count { it.bad } * 2 >= calls.size

    companion object {
        const val SLOW_MS = 5_000L
        const val WINDOW_MS = 3 * 60_000L
        const val WITNESS_MS = 15 * 60_000L
        const val LATEST = 8
        const val LEAST = 3
        private val OVERLOADED = setOf(503, 504)
    }
}
