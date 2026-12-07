/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/MapContrast.kt
 * Dark rims for the map's lines, shown while a satellite picture lies under them.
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

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The map's lines - roads, railways, rivers, borders - are light, and so is a cloud seen from
 * above: over a satellite picture a road can vanish in a cloud deck of its own brightness. Every
 * line therefore has a dark rim that is shown while the satellite picture is ([SUFFIX]): light
 * line and dark rim together stand out from any ground. The rims lie under all lines, so a
 * junction stays one light area. Pure functions on the style's JSON, unit tested.
 */
internal object MapContrast {
    /** A rim's id is its line's with this ending. */
    const val SUFFIX = "-contrast"
    private const val COLOR = "rgba(10,16,28,0.62)"
    /** A rim's width on each side of its line (px). */
    private const val RIM = 1.2
    /** The width of the dark line under a dashed line (px): it shows in the gaps between the dashes. */
    private const val UNDER_DASHES = 2.4

    /** [style] with a rim for each of its lines, all of them in front of the first line or name, not shown. */
    fun under(style: JsonObject): JsonObject {
        val layers = (style["layers"] as? JsonArray)?.toList() ?: return style
        val rims = layers.mapNotNull { (it as? JsonObject)?.let(::rim) }
        val at = MapStyle.radarIndex(layers)
        return JsonObject(style + ("layers" to JsonArray(layers.take(at) + rims + layers.drop(at))))
    }

    /**
     * The rim of a line layer, null for any other layer and for a line that is not shown: two
     * dark lines along its sides, the line's own width apart. A dashed line has one dark line
     * under it instead - a dash pattern counts in line widths and would not lie beside the dashes.
     */
    fun rim(layer: JsonObject): JsonObject? {
        if ((layer["type"] as? JsonPrimitive)?.content != "line") return null
        val id = (layer["id"] as? JsonPrimitive)?.content ?: return null
        val layout = layer["layout"] as? JsonObject
        if ((layout?.get("visibility") as? JsonPrimitive)?.content == "none") return null
        val paint = layer["paint"] as? JsonObject
        val rimPaint = buildMap {
            put("line-color", JsonPrimitive(COLOR))
            if (dashed(paint)) {
                put("line-width", JsonPrimitive(UNDER_DASHES))
            } else {
                put("line-width", JsonPrimitive(RIM))
                put("line-gap-width", paint?.get("line-width") ?: JsonPrimitive(1))
            }
        }
        val kept = layer.filterKeys { it != "paint" && it != "layout" }
        val hidden = JsonObject(layout.orEmpty() + ("visibility" to JsonPrimitive("none")))
        return JsonObject(kept + mapOf("id" to JsonPrimitive(id + SUFFIX), "paint" to JsonObject(rimPaint), "layout" to hidden))
    }

    /** Has the line gaps: a dash pattern whose gaps are longer than nothing. */
    private fun dashed(paint: JsonObject?): Boolean {
        val pattern = paint?.get("line-dasharray") as? JsonArray ?: return false
        return pattern.filterIndexed { i, _ -> i % 2 == 1 }.any { (it as? JsonPrimitive)?.content?.toDoubleOrNull()?.let { gap -> gap > 0.0 } ?: true }
    }
}
