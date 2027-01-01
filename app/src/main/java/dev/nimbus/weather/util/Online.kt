/*
 * Nimbus - app/src/main/java/dev/nimbus/weather/util/Online.kt
 * Whether the device has a network that reaches the internet.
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
package dev.nimbus.weather.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object Online {
    /**
     * Whether the active network reaches the internet as the system has checked it. A network
     * through a VPN counts as working: the system does not check those on every version.
     */
    fun works(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = manager.activeNetwork ?: return false
        val can = manager.getNetworkCapabilities(network) ?: return false
        return can.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) || can.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }
}
