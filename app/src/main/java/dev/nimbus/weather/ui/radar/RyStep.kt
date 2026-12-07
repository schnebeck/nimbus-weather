/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/RyStep.kt
 * One step of the DWD's RY composite as its file gives it: the precipitation the radars measured.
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

import kotlin.math.round

/**
 * A step of the RY composite out of its HDF5 file: the precipitation the radars measured in 5
 * minutes, on the grid of [DwdProjection] - a number times [gain] plus [offset] is its rate in mm
 * per hour, [nodata] marks a cell no radar reaches.
 */
internal class RyStep(private val grid: Grid16, private val gain: Double, private val offset: Double, private val nodata: Int) {
    /**
     * The mm of the step's 5 minutes in the composite's cell [index] (row * columns + column,
     * from the north-west), to a ten-thousandth; null where no radar reaches.
     */
    fun mm(index: Int): Double? {
        val v = grid.at(index)
        if (v == nodata) return null
        val rate = (v * gain + offset).coerceAtLeast(0.0)
        return round(rate / STEPS_AN_HOUR * 10_000) / 10_000
    }

    companion object {
        private const val STEPS_AN_HOUR = 12
        private const val DATA = "dataset1/data1/data"
        private const val SCALING = "dataset1/data1/what"

        /**
         * The step in the HDF5 file [file]; null if it is not one of this grid: other dimensions,
         * the scaling missing, or a file of another make. Its corners stand in a storage
         * [Hdf5] does not read: the grid is told by its dimensions.
         */
        fun read(file: ByteArray): RyStep? = runCatching {
            val h5 = Hdf5(file)
            val grid = h5.grid16(h5.path(DATA))
            val scaling = h5.doubles(h5.path(SCALING))
            if (grid.rows != DwdProjection.ROWS || grid.cols != DwdProjection.COLS) return null
            RyStep(grid, scaling.getValue("gain"), scaling.getValue("offset"), scaling.getValue("nodata").toInt())
        }.getOrNull()
    }
}
