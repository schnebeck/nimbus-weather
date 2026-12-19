/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/CloudTrust.kt
 * The motion a pair of satellite pictures is moved by: its own, the way of the pairs before, or none.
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

import kotlin.math.hypot
import kotlin.math.max

/**
 * What two pictures alone say about the clouds' motion between them: the [flow], the share
 * (0..1) of what their blocks found that [agreed] with it - 0 where they found nothing - and how
 * many [blocks] that were.
 */
internal class Found(val flow: Flow, val agreed: Float, val blocks: Int)

/**
 * Clouds keep their way: over the time between two pictures the wind that carries them hardly
 * turns, and neighbouring clouds drift alike. Two pictures that show the same clouds give a
 * motion like that. Two that do not - the service draws the night from other measurements than
 * the day, and between the two a cloud changes its look, some turn from bright to dark - give
 * matches of chance: blocks that point all ways, a field that runs against the one before. So the
 * pairs of a row are moved along one way, the motion last believed:
 * - A pair's own motion is believed, and is the way from then on, when it is like the way, or
 *   like what the pair before found - two pairs in a row do not find the same by chance.
 * - Where no way is known, it is believed when most of what its own blocks found agrees with it
 *   ([MAJORITY]), enough of them to check one against the other ([WITNESSES]).
 * - A pair whose own motion is not believed is moved along the way, as long as a pair has found
 *   the like within [KEEPS_MS]: the clouds go on as they did, they do not stop for a picture.
 *   With no way to go on, the pair's pictures are blended.
 * - A pair that found no motion at all moves nothing, whatever the way: clouds that well up
 *   where they are, or dissolve there, stay in their place. The way goes on with the pairs after.
 * - A pair whose pictures did not come says nothing: it is moved along the way like a pair that
 *   is not believed.
 * A row's first pair has no pair before it; the pairs before it are found for the way alone
 * ([runUp]), so the row starts along the way the clouds came and not from rest.
 * Remembers what the pairs found and the way after each, by the picture each ended with; unit
 * tested.
 */
internal class CloudTrust {
    /** What a pair [found], the [way] after it (null: none) and how long ago ([agedMs]) a pair found the like. */
    private class Seen(val found: Found, val way: Flow?, val agedMs: Long)

    private val seen = object : LinkedHashMap<String, Seen>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Seen>) = size > KEPT
    }

    /** Is no pair known that ended with the picture [from]: a pair from there starts a row? */
    @Synchronized fun cold(from: String) = seen[from] == null

    /**
     * The motion to move the pair of pictures from [from] to [to] by, [stepMs] apart: what the
     * two [found] (null: the pictures to find it in did not come), the way of the pairs before,
     * or none. The names tell a picture and the distance in time to its neighbours, so the pair
     * that ended with [from] is the one before this.
     */
    @Synchronized fun motion(from: String, to: String, found: Found?, stepMs: Long): Flow {
        val before = seen[from]
        val aged = (before?.agedMs ?: 0L) + stepMs
        val way = before?.way?.takeIf { aged <= KEEPS_MS }
        if (found != null && believed(found, before?.found, way)) {
            seen[to] = Seen(found, found.flow, 0L)
            return found.flow
        }
        seen[to] = Seen(found ?: Found(Flow.still(), 0f, 0), way, aged)
        return if (found != null && found.agreed <= 0f) Flow.still() else way ?: Flow.still()
    }

    companion object {
        /** A pair's motion stands by itself when at least this share of what its blocks found agrees with it, */
        const val MAJORITY = 0.5f
        /** and at least this many blocks agree: fewer cannot be checked against their neighbours. */
        const val WITNESSES = 4
        /** Two motions are alike when they differ by no more than this share of the faster one's speed, */
        const val ALIKE = 0.5f
        /** and by this many pixels a picture besides: below that the blocks cannot tell. */
        const val SLACK = 2f
        /** A way holds this long after the last pair that found the like. */
        const val KEEPS_MS = 90 * 60_000L
        /** The pairs found before a row's first one. */
        const val RUN_UP = 3
        private const val KEPT = 64

        /** The pictures of the [RUN_UP] pairs before the picture of [time], [stepMs] apart, the earliest first. */
        fun runUp(time: Long, stepMs: Long): List<Long> = (RUN_UP downTo 1).map { time - it * stepMs }

        /** Is the motion a pair [found] believed, the pair before having found [before] (null: unknown), the [way] up to it known or not (null)? */
        fun believed(found: Found, before: Found?, way: Flow?): Boolean {
            if (found.agreed <= 0f) return false
            if (way != null && alike(found.flow, way)) return true
            if (before != null && before.agreed > 0f && alike(found.flow, before.flow)) return true
            return way == null && found.agreed >= MAJORITY && found.blocks >= WITNESSES
        }

        /** Are two motions alike: block by block - the second read at the first's lattice - no farther apart, in the mean, than [ALIKE] of the faster one's mean speed and [SLACK]? */
        fun alike(a: Flow, to: Flow): Boolean {
            val b = if (a.u.size == to.u.size) to else to.onto(a)
            var apart = 0f
            var speedA = 0f
            var speedB = 0f
            for (i in a.u.indices) {
                apart += hypot(a.u[i] - b.u[i], a.v[i] - b.v[i])
                speedA += hypot(a.u[i], a.v[i])
                speedB += hypot(b.u[i], b.v[i])
            }
            return apart <= ALIKE * max(speedA, speedB) + SLACK * a.u.size
        }
    }
}
