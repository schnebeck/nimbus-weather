/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/MotionChoice.kt
 * Whether the satellite's clouds are moved between two pictures, or the pictures blended in place.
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

/**
 * Moving the clouds takes a picture drawn on every beat of the playback; blending two pictures in
 * place takes none. So the motion holds only while the device draws its pictures fast enough -
 * first with fewer pixels, then not at all -, and a pair of pictures is shown moved only from its
 * beginning. Pure decisions, unit tested.
 */
internal class MotionChoice {
    /** The device draws the moved pictures fast enough ([drawn]); once lost, it stays lost. */
    @Volatile var holds = true
        private set
    /** The pixels a moved picture may have: fewer once the device proved too slow for more ([drawn]). */
    @Volatile var budget = BUDGETS.first()
        private set
    private var pictures = 0
    private var sumMs = 0f
    private var blended: String? = null

    /**
     * A moved picture took [ms] to draw. After the first [WARM_UP] pictures (the code is still
     * being compiled) every [WINDOW] pictures are judged together: a mean above [LIMIT_MS] - half
     * a beat, the rest is the radar's - takes the next smaller of the [BUDGETS], and ends the
     * motion when there is none.
     */
    fun drawn(ms: Float) {
        pictures++
        if (pictures <= WARM_UP) return
        sumMs += ms
        if ((pictures - WARM_UP) % WINDOW != 0) return
        val slow = sumMs / WINDOW > LIMIT_MS
        sumMs = 0f
        if (!slow) return
        val next = BUDGETS.indexOf(budget) + 1
        if (next < BUDGETS.size) budget = BUDGETS[next] else holds = false
    }

    /**
     * Is the pair of pictures [pair] shown moved, the share [f] (0..1) of the way through it?
     * Only when its motion is [ready] - and when it came ready early: up to [EARLY] the picture
     * blended in place is nearly the earlier picture, as the moved one is, so the change from one
     * to the other does not show. A pair still blended after that stays blended to its end.
     */
    fun moves(pair: String, ready: Boolean, f: Float): Boolean {
        if (!holds || pair == blended) return false
        // another pair: the one before is over
        blended = null
        if (ready) return true
        if (f > EARLY) blended = pair
        return false
    }

    companion object {
        /** Pixels of a moved picture: as many as the first, the fewer ones where the device is too slow. */
        val BUDGETS = listOf(150_000, 60_000)
        const val WARM_UP = 10
        const val WINDOW = 20
        const val LIMIT_MS = 25f
        const val EARLY = 0.2f

        /**
         * Is the motion tried on the device at all? Not on a [lowRam] device or with an app
         * memory (ActivityManager.memoryClass, [memoryClassMb]) below 160 MB: there the radar's
         * own picture is drawn small already ([RadarPlayer.fieldSideFor]), nothing is to spare.
         */
        fun fits(memoryClassMb: Int, lowRam: Boolean) = !lowRam && memoryClassMb >= 160

        /** A pair of pictures must show at least this long (ms) for its clouds to be moved: about six pictures of the playback. */
        const val MIN_PAIR_MS = 300f
    }
}
