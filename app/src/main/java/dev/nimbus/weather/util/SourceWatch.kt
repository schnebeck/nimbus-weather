/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/util/SourceWatch.kt
 * Tells the sources' health how each of the client's calls was answered.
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

import okhttp3.Call
import okhttp3.EventListener
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.io.InterruptedIOException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap

/**
 * Watches every call of the client it is given to and tells [health] how long the host let the
 * app wait from the request sent to the first byte of its answer, or that no answer came. An
 * answer from the cache alone is no call to the host and is not told.
 *
 * Only the quiet part of a wait is counted: the time in which no body of another answer of the
 * same host was coming in. Where a host's files come in slowly, a later answer's first byte
 * waits behind them on the shared connection; such a wait tells of the download, not of how
 * soon the host answers. Measured on 1 Jan 2027: opendata.dwd.de delivered its radar files at
 * 0.2 to 0.3 MB/s on a line that carried 8 MB/s from elsewhere; of six requests sent to it in
 * a row, the first was answered after 0.2 s and the ones behind it after 1.0, 2.7, 4.7, 7.3
 * and 7.8 s.
 *
 * A call that ends without an answer counts against the host after a quiet wait that was slow,
 * or when the connection failed or broke. Left out as telling of the app or the device: a call
 * given up or timed out before such a wait, a host name that could not be resolved, and any
 * call while [online] says the device has no working network.
 */
class SourceWatch(
    private val health: SourceHealth,
    private val clock: () -> Long = System::nanoTime,
    private val online: () -> Boolean = { true },
) : EventListener.Factory {
    private val quiet = ConcurrentHashMap<String, QuietTime>()

    override fun create(call: Call): EventListener = Watch(call.request().url.host)

    private inner class Watch(private var host: String) : EventListener() {
        private var line = quiet.getOrPut(host) { QuietTime(clock) }
        private var quietAtAsking: Long? = null
        private var answered = false
        private var comingIn = false

        override fun requestHeadersEnd(call: Call, request: Request) {
            bodyOver()
            host = request.url.host
            line = quiet.getOrPut(host) { QuietTime(clock) }
            quietAtAsking = line.total()
            answered = false
        }

        override fun responseHeadersEnd(call: Call, response: Response) {
            val since = quietAtAsking ?: return
            answered = true
            health.answered(host, waited(since), response.code)
            comingIn = true
            line.bodyStarts()
        }

        override fun responseBodyEnd(call: Call, byteCount: Long) = bodyOver()

        override fun callEnd(call: Call) = bodyOver()

        override fun callFailed(call: Call, ioe: IOException) {
            bodyOver()
            if (answered || !online()) return
            val since = quietAtAsking
            val againstTheHost = when {
                since == null -> !call.isCanceled() && ioe !is UnknownHostException
                health.slow(host, waited(since)) -> true
                else -> !call.isCanceled() && ioe !is InterruptedIOException
            }
            if (againstTheHost) health.unanswered(host)
        }

        private fun bodyOver() {
            if (!comingIn) return
            comingIn = false
            line.bodyEnds()
        }

        private fun waited(quietThen: Long) = (line.total() - quietThen) / 1_000_000
    }
}

/** The time, by [clock], in which no answer's body was coming in from one host. */
internal class QuietTime(private val clock: () -> Long) {
    private var bodies = 0
    private var quietSince = clock()
    private var closed = 0L

    @Synchronized
    fun bodyStarts() {
        if (bodies++ == 0) closed += clock() - quietSince
    }

    @Synchronized
    fun bodyEnds() {
        if (--bodies == 0) quietSince = clock()
    }

    @Synchronized
    fun total(): Long = closed + if (bodies == 0) clock() - quietSince else 0L
}
