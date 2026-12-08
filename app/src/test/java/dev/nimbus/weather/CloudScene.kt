/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/CloudScene.kt
 * Satellite pictures for the tests of the clouds' motion: made-up ones, and the service's own.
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

import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.floor

/**
 * A made-up view from the satellite, [w] x [h] pixels: dark textured ground with the lights of
 * towns, under bright textured clouds that drift. The same on every run.
 */
internal class CloudScene(val w: Int, val h: Int) {
    /** Lights of towns: bright points of the ground, every 37 pixels. */
    val lights = (0 until (w / 37) * (h / 37)).map { (20 + it % (w / 37) * 37) to (25 + it / (w / 37) * 37) }

    /** A value 0..1 at every lattice point. */
    private fun lattice(x: Int, y: Int, seed: Int): Float {
        var n = x * 374761393 + y * 668265263 + seed * 1274126177
        n = (n xor (n ushr 13)) * 1103515245
        return ((n xor (n ushr 16)) and 0xFFFF) / 65535f
    }

    /** Smooth noise 0..1 with features [cell] pixels wide. */
    private fun noise(x: Float, y: Float, cell: Float, seed: Int): Float {
        val gx = x / cell
        val gy = y / cell
        val ix = floor(gx).toInt()
        val iy = floor(gy).toInt()
        val fx = gx - ix
        val fy = gy - iy
        val top = lattice(ix, iy, seed) * (1 - fx) + lattice(ix + 1, iy, seed) * fx
        val bottom = lattice(ix, iy + 1, seed) * (1 - fx) + lattice(ix + 1, iy + 1, seed) * fx
        return top * (1 - fy) + bottom * fy
    }

    /** How much of a pixel the clouds cover (0..1) when they have moved by ([sx], [sy]); none right of [until]. */
    fun cover(x: Int, y: Int, sx: Float, sy: Float, until: Int = w): Float =
        if (x - sx >= until) 0f else ((noise(x - sx, y - sy, 24f, 1) - 0.5f) / 0.15f).coerceIn(0f, 1f)

    /**
     * The picture with the clouds moved by ([sx], [sy]) - none right of [until], none at all
     * without [clouds] -, every pixel's brightness times [light] at its place plus [brighter].
     */
    fun picture(
        sx: Float, sy: Float, clouds: Boolean = true, until: Int = w, brighter: Int = 0, light: (Int, Int) -> Float = { _, _ -> 1f },
    ) = IntArray(w * h) { i ->
        val x = i % w
        val y = i / w
        val ground = if (lights.any { (lx, ly) -> x - lx in 0..1 && y - ly in 0..1 }) 220f else 40f + 40f * noise(x.toFloat(), y.toFloat(), 9f, 2)
        val cloud = 170f + 50f * noise(x - sx, y - sy, 7f, 3)
        val a = if (clouds) cover(x, y, sx, sy, until) else 0f
        grey((ground * (1 - a) + cloud * a) * light(x, y) + brighter)
    }

    companion object {
        fun grey(v: Float) = v.toInt().coerceIn(0, 255).let { (0xFF shl 24) or (it shl 16) or (it shl 8) or it }

        fun brightness(c: Int) = ((c shr 16 and 0xFF) * 77 + (c shr 8 and 0xFF) * 150 + (c and 0xFF) * 29) / 256f

        /** The mean difference in brightness of two pictures. */
        fun apart(p: IntArray, q: IntArray): Double = p.indices.sumOf { abs(brightness(p[it]) - brightness(q[it])).toDouble() } / p.size

        /**
         * The service's picture of 6 December 2026 at [hhmm] UTC, 256 x 256 pixels, 461 km around
         * Hannover: the night's picture until the sun rises about 08:00, the day's after.
         */
        fun morning(hhmm: String): IntArray {
            val name = "fixtures/eumetsat_geocolour_hannover_20261206_$hhmm.jpg"
            val image = CloudScene::class.java.classLoader!!.getResourceAsStream(name)!!.use { ImageIO.read(it) }
            return IntArray(MORNING_SIDE * MORNING_SIDE).also { image.getRGB(0, 0, MORNING_SIDE, MORNING_SIDE, it, 0, MORNING_SIDE) }
        }

        /**
         * The service's picture of 6 December 2026 at [hhmm] UTC as the app takes it for a view
         * some 280 km wide around Hannover: [NIGHT_W] x [NIGHT_H] pixels, its cells smoothed. The
         * night's picture: grey high clouds drift east-south-east over the low ones.
         */
        fun night(hhmm: String): IntArray {
            val name = "fixtures/eumetsat_geocolour_hannover_night_20261206_$hhmm.jpg"
            val image = CloudScene::class.java.classLoader!!.getResourceAsStream(name)!!.use { ImageIO.read(it) }
            return IntArray(NIGHT_W * NIGHT_H).also { image.getRGB(0, 0, NIGHT_W, NIGHT_H, it, 0, NIGHT_W) }
        }

        const val NIGHT_W = 263
        const val NIGHT_H = 512
        /** Kilometres a pixel of [night]. */
        const val NIGHT_KM = 1.077

        const val MORNING_SIDE = 256
        /** Kilometres a pixel of [morning]. */
        const val MORNING_KM = 1.1
    }
}
