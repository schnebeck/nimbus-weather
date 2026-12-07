/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/CloudTrust.kt
 * Whether the motion found between two satellite pictures is believed, or the two are blended.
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
 * matches of chance: blocks that point all ways, a field that runs against the one before. A
 * picture between two moved along such a motion is worse than the two blended in place, so a
 * pair's motion is believed only
 * - when it is like the motion the pair before found, or
 * - when most of what its own blocks found agrees with it ([MAJORITY]), enough of them to check
 *   one against the other ([WITNESSES]), and no believed motion of the pair before speaks
 *   against it.
 * A pair not believed moves nothing: its pictures are blended. Remembers what the pairs found,
 * by the picture each ended with; unit tested.
 */
internal class CloudTrust {
    private class Seen(val found: Found, val believed: Boolean)

    private val seen = object : LinkedHashMap<String, Seen>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Seen>) = size > KEPT
    }

    /**
     * The motion to move the pair of pictures from [from] to [to] by: what the two [found], or
     * none. The names tell a picture and the distance in time to its neighbours, so the pair
     * that ended with [from] is the one before this.
     */
    @Synchronized fun motion(from: String, to: String, found: Found): Flow {
        val before = seen[from]
        val believed = believed(found, before?.found, before?.believed == true)
        seen[to] = Seen(found, believed)
        return if (believed) found.flow else Flow.still()
    }

    companion object {
        /** A pair's motion stands by itself when at least this share of what its blocks found agrees with it. */
        const val MAJORITY = 0.5f
        /** and at least this many blocks agree: fewer cannot be checked against their neighbours. */
        const val WITNESSES = 4
        /** Two motions are alike when they differ by no more than this share of the faster one's speed, */
        const val ALIKE = 0.5f
        /** and by this many pixels a picture besides: below that the blocks cannot tell. */
        const val SLACK = 2f
        private const val KEPT = 64

        /** Is the motion a pair [found] believed, the pair before having found [before] (null: unknown), [beforeBelieved] or not? */
        fun believed(found: Found, before: Found?, beforeBelieved: Boolean): Boolean {
            if (found.agreed <= 0f) return false
            if (before != null && before.agreed > 0f && before.flow.u.size == found.flow.u.size) {
                if (alike(found.flow, before.flow)) return true
                if (beforeBelieved) return false
            }
            return found.agreed >= MAJORITY && found.blocks >= WITNESSES
        }

        /** Are two motions on the same lattice alike: block by block no farther apart, in the mean, than [ALIKE] of the faster one's mean speed and [SLACK]? */
        fun alike(a: Flow, b: Flow): Boolean {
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
