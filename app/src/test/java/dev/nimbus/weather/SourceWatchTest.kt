/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/SourceWatchTest.kt
 * The client's calls tell the sources' health how long a host took to answer, and when it did not.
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
import dev.nimbus.weather.util.SourceWatch
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Cache
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class SourceWatchTest {
    @get:Rule val tmp = TemporaryFolder()
    private var online = true
    private val health = SourceHealth(slowMs = SLOW_MS, sourceOf = { if (it == WITNESS) null else Source.DWD_MAPS })
        .apply { repeat(3) { answered(WITNESS, 0, 200) } }
    private val client = OkHttpClient.Builder()
        .eventListenerFactory(SourceWatch(health, online = { online }))
        .readTimeout(READ_MS, TimeUnit.MILLISECONDS)
        .build()
    private val slow = listOf(Trouble(Source.DWD_MAPS, silent = false))
    private val silent = listOf(Trouble(Source.DWD_MAPS, silent = true))

    private fun answer(code: Int = 200, afterMs: Long = 0, maxAge: Int = 0) = MockResponse.Builder()
        .code(code).body("x").headersDelay(afterMs, TimeUnit.MILLISECONDS)
        .apply { if (maxAge > 0) setHeader("Cache-Control", "max-age=$maxAge") }
        .build()

    private fun served(answers: List<MockResponse>, act: (MockWebServer) -> Unit) = MockWebServer().use { server ->
        answers.forEach(server::enqueue)
        server.start()
        act(server)
    }

    private fun get(server: MockWebServer, with: OkHttpClient = client, path: String = "/wms") =
        runCatching { with.newCall(Request.Builder().url(server.url(path)).build()).execute().use { it.body.string() } }

    @Test fun quickAnswersAreNoTrouble() = served(List(3) { answer() }) { server ->
        repeat(3) { get(server) }
        assertEquals(emptyList<Trouble>(), health.troubled.value)
    }

    @Test fun answersThatLetTheAppWaitAreSlow() = served(List(3) { answer(afterMs = SLOW_MS + 100) }) { server ->
        repeat(3) { get(server) }
        assertEquals(slow, health.troubled.value)
    }

    @Test fun anAnswerThatDoesNotComeInTimeCountsAsNone() = served(List(3) { answer(afterMs = READ_MS * 3) }) { server ->
        repeat(3) { get(server) }
        assertEquals(silent, health.troubled.value)
    }

    @Test fun turnedAwayAsOverloadedCountsThoughItCameAtOnce() = served(List(3) { answer(code = 503) }) { server ->
        repeat(3) { get(server) }
        assertEquals(slow, health.troubled.value)
    }

    @Test fun aHostThatCannotBeReachedCountsAsNone() {
        val port = MockWebServer().use { it.start(); it.port }
        repeat(3) { runCatching { client.newCall(Request.Builder().url("http://127.0.0.1:$port/wms").build()).execute() } }
        assertEquals(silent, health.troubled.value)
    }

    @Test fun aCallTheAppGivesUpAtOnceTellsNothing() = served(List(3) { answer(afterMs = READ_MS / 2) }) { server ->
        repeat(3) { givenUpAfter(server, 20) }
        assertEquals(emptyList<Trouble>(), health.troubled.value)
    }

    @Test fun aCallGivenUpAfterASlowWaitCountsAsNone() = served(List(3) { answer(afterMs = READ_MS * 3) }) { server ->
        repeat(3) { givenUpAfter(server, SLOW_MS + 150) }
        assertEquals(silent, health.troubled.value)
    }

    @Test fun aNameThatCannotBeResolvedTellsNothing() {
        val lost = client.newBuilder().dns(object : Dns { override fun lookup(hostname: String) = throw UnknownHostException(hostname) }).build()
        repeat(3) { runCatching { lost.newCall(Request.Builder().url("http://maps.example/wms").build()).execute() } }
        assertEquals(emptyList<Trouble>(), health.troubled.value)
    }

    @Test fun withoutAWorkingNetworkNoAnswerTellsNothing() = served(List(3) { answer(afterMs = READ_MS * 3) }) { server ->
        online = false
        repeat(3) { get(server) }
        assertEquals(emptyList<Trouble>(), health.troubled.value)
    }

    @Test fun answersFromTheCacheAreNotTold() = served(List(3) { answer(afterMs = SLOW_MS + 100, maxAge = 600) }) { server ->
        val kept = client.newBuilder().cache(Cache(tmp.newFolder("http"), 1_000_000)).build()
        repeat(3) { get(server, kept, "/wms?$it") }
        assertEquals(3, server.requestCount)
        repeat(4) { round -> repeat(3) { get(server, kept, "/wms?$it") } }
        assertEquals(3, server.requestCount)
        assertEquals(slow, health.troubled.value)
    }

    /**
     * While a large answer of the host is still coming in, three answers let the app wait as long
     * as in [answersThatLetTheAppWaitAreSlow]: they wait behind the download, which tells nothing
     * of how soon the host answers.
     */
    @Test fun aWaitBehindTheHostsOwnDownloadTellsNothing() = served(listOf(large()) + List(3) { answer(afterMs = SLOW_MS + 100) }) { server ->
        val download = Thread { get(server, path = "/file") }
        download.start()
        Thread.sleep(LARGE_MS / 10)
        repeat(3) { get(server) }
        assertEquals(true, download.isAlive)
        download.join(JOIN_MS)
        assertEquals(emptyList<Trouble>(), health.troubled.value)
    }

    /** The same waits while the download comes from another host: that host's files excuse nothing. */
    @Test fun aDownloadFromAnotherHostExcusesNoWait() = served(List(3) { answer(afterMs = SLOW_MS + 100) }) { server ->
        served(listOf(large())) { files ->
            val sameMachine = if (server.url("/").host == LOOPBACK) LOOPBACK_NAME else LOOPBACK
            val file = files.url("/file").newBuilder().host(sameMachine).build()
            val download = Thread { runCatching { client.newCall(Request.Builder().url(file).build()).execute().use { it.body.string() } } }
            download.start()
            Thread.sleep(LARGE_MS / 10)
            repeat(3) { get(server) }
            assertEquals(true, download.isAlive)
            download.join(JOIN_MS)
            assertEquals(slow, health.troubled.value)
        }
    }

    private fun large() = MockResponse.Builder().code(200).body("x".repeat(LARGE))
        .throttleBody(LARGE / 20L, LARGE_MS / 20, TimeUnit.MILLISECONDS).build()

    private fun givenUpAfter(server: MockWebServer, ms: Long) {
        val call = client.newCall(Request.Builder().url(server.url("/wms")).build())
        val giveUp = Thread { Thread.sleep(ms); call.cancel() }
        giveUp.start()
        runCatching { call.execute().use { it.body.string() } }
        giveUp.join(JOIN_MS)
    }

    private companion object {
        const val SLOW_MS = 300L
        const val READ_MS = 900L
        const val JOIN_MS = 5_000L
        const val LARGE = 200_000
        const val LARGE_MS = 3_000L
        const val WITNESS = "witness.example"
        const val LOOPBACK = "127.0.0.1"
        const val LOOPBACK_NAME = "localhost"
    }
}
