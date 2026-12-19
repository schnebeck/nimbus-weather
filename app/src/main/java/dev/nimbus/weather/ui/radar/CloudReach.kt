/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/CloudReach.kt
 * Where the clouds' motion between two satellite pictures is found: in the view's pictures or in wider ones.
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

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Where the clouds' motion between two satellite pictures is found. Clouds cross a close view
 * within one pair of pictures: of what the earlier picture shows the later one shows little, and
 * the two tell no motion. So a view narrower than the wide area has its motion found in pictures
 * of that area around it, loaded for this alone and never shown: [SIDE] pixels of [PX_M] metres
 * in the map's projection each way - at 52 degrees north 640 km of pixels 5 km wide, some 3.4 kB
 * a picture. The two pictures of a measurement lie [GAP_MS] apart, however far apart the shown
 * ones are: in that time the clouds change little, and the fastest ones stay within reach. A view
 * that reaches as far as the wide area serves itself.
 *
 * Measured on the pictures of 7 Dec 2026 around Hannover for a view 45 km wide, its pictures half
 * an hour apart: from its own pictures 8 of 51 pairs get a motion, from the wide ones all 51 - in
 * 45 of them 92 to 100 % of what the blocks find agrees; against the true pictures 10 minutes
 * apart the pictures between are off by 156.9 (16 pairs summed) instead of 184.7 blended. In
 * the storm of 24 Jan 2025 over Ireland the wide pictures 10 minutes apart show clouds
 * of 140 km/h in the mean and 270 km/h at the fastest; half an hour apart the same clouds come
 * out at 100 and 140 km/h.
 */
internal object CloudReach {
    /** The fastest clouds looked for (km/h). */
    const val MAX_KMH = 260.0
    /** The wide picture's side, in pixels. */
    const val SIDE = 128
    /** A pixel of the wide picture, in metres of the map's projection. */
    const val PX_M = 8192.0
    /** The wide picture's middle lies on a lattice of this many of its pixels: a view moved a little keeps its wide pictures. */
    const val SNAP = 8
    /** The two wide pictures a motion is measured between lie this far apart, at most. */
    const val GAP_MS = 10 * 60_000L

    /** The time between the two wide pictures a pair [stepMs] long is measured by. */
    fun gap(stepMs: Long) = min(GAP_MS, stepMs)

    /** The largest motion to look for between two pictures [ms] apart, in pixels of the area [g]. */
    fun maxShift(g: FieldGeo, ms: Long) = (MAX_KMH * ms / 3_600_000.0 / g.pxKm).toFloat().coerceAtLeast(2f)

    /**
     * The area the motion of the pictures of [g] is found in: [g] itself where it reaches as far
     * as the wide area, else the wide area around its middle - with coarser pixels where [g] is
     * longer than the wide area's side.
     */
    fun area(g: FieldGeo): FieldGeo {
        val across = g.maxX - g.minX
        val down = g.maxY - g.minY
        if (min(across, down) >= SIDE * PX_M) return g
        val pxM = max(PX_M, max(across, down) / SIDE)
        val snap = SNAP * pxM
        val cx = ((g.minX + g.maxX) / 2 / snap).roundToLong() * snap
        val cy = ((g.minY + g.maxY) / 2 / snap).roundToLong() * snap
        val half = SIDE * pxM / 2
        return FieldGeo(cx - half, cy - half, cx + half, cy + half, SIDE, SIDE)
    }

    /** The motion [flow], found in the pixels of the area [from], in the pixels of the area [g] taken [by] times coarser. */
    fun seen(flow: Flow, from: FieldGeo, g: FieldGeo, by: Int): Flow {
        val px = g.pxM * by
        return flow.seenIn((from.pxM / px).toFloat(), ((from.minX - g.minX) / px).toFloat(), ((g.maxY - from.maxY) / px).toFloat())
    }
}
