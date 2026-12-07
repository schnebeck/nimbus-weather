/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/ui/radar/Hdf5Links.kt
 * The second make of HDF5 object headers: their messages, and a group's members named by links.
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

private const val TIMES = 0x20
private const val PHASES = 0x10
private const val ORDERED = 0x04
private const val MESSAGE_HEAD = 4
private const val BLOCK_FRAME = 8
private const val MAX_BLOCKS = 16
private const val MAX_MESSAGES = 256
private const val LINK_TYPE = 0x08
private const val LINK_ORDER = 0x04
private const val LINK_CHARSET = 0x10

/**
 * The messages of the object header of the second make at [h] (its tag "OHDR"), those of its
 * continuation blocks ("OCHK") included. The head tells by its flags what it carries: four times,
 * the two limits of the attributes' storage, and in 1, 2, 4 or 8 bytes the size of its messages.
 */
internal fun Hdf5.taggedMessages(h: Int): List<Hdf5.Message> {
    require(u8(h + 4) == 2)
    val flags = u8(h + 5)
    var p = h + 6
    if (flags and TIMES != 0) p += 16
    if (flags and PHASES != 0) p += 4
    val width = 1 shl (flags and 3)
    require(width <= 4)
    val size = if (width == 1) u8(p) else if (width == 2) u16(p) else u32(p)
    // a message's head: its type, size and flags, and its place in the order of creation where that is kept
    val head = MESSAGE_HEAD + if (flags and ORDERED != 0) 2 else 0
    val blocks = ArrayDeque<Pair<Int, Int>>()
    blocks += (p + width) to size
    val out = ArrayList<Hdf5.Message>()
    var read = 0
    while (blocks.isNotEmpty() && read++ < MAX_BLOCKS) {
        val (start, length) = blocks.removeFirst()
        val end = at(start.toLong() + length)
        var m = start
        while (m + head <= end && out.size < MAX_MESSAGES) {
            val message = Hdf5.Message(u8(m), m + head, u16(m + 1))
            require(message.at + message.size <= end)
            out += message
            if (message.type == Hdf5.CONTINUATION) blocks += block(u64(message.at), u64(message.at + 8))
            m = message.at + message.size
        }
    }
    return out
}

/** The messages' room in the continuation block of [length] bytes at [address]: between its tag and its checksum. */
private fun Hdf5.block(address: Long, length: Long): Pair<Int, Int> {
    val start = at(address, BLOCK_FRAME)
    require(tag(start, "OCHK") && length >= BLOCK_FRAME && length <= bytes.size - start)
    return (start + 4) to (length.toInt() - BLOCK_FRAME)
}

/**
 * The members a group names by links among its [messages]: each name with its object header. A
 * link tells by its flags what stands before its name - its kind (only a link to an object
 * header in this file counts), its place in the order of creation, its character set - and in
 * how many bytes the name's length.
 */
internal fun Hdf5.links(messages: List<Hdf5.Message>): Map<String, Long> {
    val out = LinkedHashMap<String, Long>()
    for (m in messages) {
        if (m.type != Hdf5.LINK) continue
        require(u8(m.at) == 1)
        val flags = u8(m.at + 1)
        var p = m.at + 2
        val toHeader = flags and LINK_TYPE == 0 || u8(p) == 0
        if (flags and LINK_TYPE != 0) p += 1
        if (flags and LINK_ORDER != 0) p += 8
        if (flags and LINK_CHARSET != 0) p += 1
        val width = 1 shl (flags and 3)
        require(width <= 2)
        val length = if (width == 1) u8(p) else u16(p)
        val name = p + width
        require(name + length + 8 <= m.at + m.size)
        if (toHeader) out[String(bytes, name, length, Charsets.US_ASCII)] = u64(name + length)
    }
    return out
}
