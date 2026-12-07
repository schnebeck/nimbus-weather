/*
 * Nimbus - app/src/test/java/dev/nimbus/weather/MapContrastTest.kt
 * Over a satellite picture the map's lines have a dark rim.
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

import dev.nimbus.weather.ui.radar.MapContrast
import dev.nimbus.weather.ui.radar.MapStyle
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A road drawn in the brightness of the clouds under it cannot be seen. While the satellite
 * picture shows, every line of the map has a dark rim; without the picture the map is as it is.
 */
class MapContrastTest {
    private val plain = MapStyle.fillsFirst(MapStyle.slate(Fixtures.json("openfreemap_dark_style.json").jsonObject))
    private val style = MapContrast.under(plain)

    private fun layers(s: JsonObject) = (s["layers"] as JsonArray).map { it as JsonObject }
    private fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.content
    private fun JsonObject.id() = text("id")!!
    private fun rims() = layers(style).filter { it.id().endsWith(MapContrast.SUFFIX) }

    /** Every line of the map - roads, railways, rivers, borders - has its rim, and nothing else has one. */
    @Test fun everyLineHasItsRim() {
        val lines = layers(plain).filter { it.text("type") == "line" }.map { it.id() }
        assertTrue("$lines", lines.containsAll(listOf("highway_motorway_inner", "highway_minor", "railway", "waterway", "boundary_country_z5-")))
        assertEquals(lines.map { it + MapContrast.SUFFIX }, rims().map { it.id() })
        assertEquals(layers(plain).map { it.id() }, layers(style).map { it.id() }.filterNot { it.endsWith(MapContrast.SUFFIX) })
    }

    /** The rims lie over the areas and the pictures and under every line and name: a line is never covered by a rim. */
    @Test fun theRimsLieUnderAllLines() {
        val all = layers(style)
        val firstRim = all.indexOfFirst { it.id().endsWith(MapContrast.SUFFIX) }
        val lastRim = all.indexOfLast { it.id().endsWith(MapContrast.SUFFIX) }
        assertTrue(all.take(firstRim).none { it.text("type") in setOf("line", "symbol") })
        assertEquals(rims().size, lastRim - firstRim + 1)
        assertTrue(all.drop(lastRim + 1).all { it.text("type") in setOf("line", "symbol") })
        // the pictures go in front of the first line or name: that is the first rim
        assertEquals(firstRim, MapStyle.radarIndex(all))
    }

    /** A rim is dark, lies along both sides of its line in the line's own width, on the line's data, and is not shown by itself. */
    @Test fun aRimFramesItsLine() {
        val road = layers(plain).first { it.id() == "highway_motorway_inner" }
        val rim = rims().first { it.id() == "highway_motorway_inner" + MapContrast.SUFFIX }
        val paint = rim["paint"] as JsonObject
        assertEquals((road["paint"] as JsonObject)["line-width"], paint["line-gap-width"])
        val colour = MapStyle.parseColor((paint["line-color"] as JsonPrimitive).content)!!
        assertTrue("dark: $colour", colour.lightness < 0.15 && colour.a >= 0.5)
        for (key in listOf("source", "source-layer", "filter", "minzoom")) assertEquals(key, road[key], rim[key])
        assertTrue(rims().all { (it["layout"] as JsonObject).text("visibility") == "none" })
        // the lines themselves are light: rim and line differ clearly
        val line = MapStyle.toSlate(MapStyle.Rgba(0.1, 0.1, 0.1, 1.0), isLine = true)
        assertTrue(line.lightness - colour.lightness > 0.4)
    }

    /** A dashed line (a path, a state's border) has one dark line under it, seen between its dashes; a pattern without gaps is no dashed line. */
    @Test fun aDashedLineHasADarkLineUnderIt() {
        fun paint(id: String) = rims().first { it.id() == id + MapContrast.SUFFIX }["paint"] as JsonObject
        for (id in listOf("highway_path", "boundary_state")) {
            assertNull(id, paint(id)["line-gap-width"])
            assertNull(id, paint(id)["line-dasharray"])
            assertTrue(id, (paint(id)["line-width"] as JsonPrimitive).content.toDouble() >= 2.0)
        }
        assertTrue(paint("highway_motorway_casing")["line-gap-width"] != null)
    }

    /** Areas and names have no rim, nor has a line that is not shown. */
    @Test fun onlyShownLinesHaveARim() {
        val all = layers(plain)
        assertNull(MapContrast.rim(all.first { it.text("type") == "fill" }))
        assertNull(MapContrast.rim(all.first { it.text("type") == "symbol" }))
        val line = all.first { it.text("type") == "line" }
        assertNull(MapContrast.rim(JsonObject(line + ("layout" to JsonObject(mapOf("visibility" to JsonPrimitive("none")))))))
    }
}
