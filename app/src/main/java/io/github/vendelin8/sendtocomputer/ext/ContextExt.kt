/*
 * Copyright (C) 2026 Gergely Bódi (vendelin8)
 * Modified by Gergely Bódi (vendelin8) on 2026-12-23 for Send To Computer.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.vendelin8.sendtocomputer.ext

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.OpenableColumns
import io.github.vendelin8.sendtocomputer.Application
import io.github.vendelin8.sendtocomputer.R
import io.github.vendelin8.sendtocomputer.logging.MyLog
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface


internal fun Context.getAppName(): String = getString(R.string.app_name)

internal fun Context.getFileName(uri: Uri): String {
    val displayName = if (uri.scheme == "content") {
        runCatching {
            contentResolver.query(uri, null, null, null, null).use { cursor ->
                if (cursor != null && cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (columnIndex >= 0) cursor.getString(columnIndex) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    } else {
        null
    }
    return displayName?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.takeIf { it.isNotBlank() }
        ?: "shared-content"
}

internal fun Context.getPrimaryIp(): String {
    MyLog.i("Primary Ip: ${(applicationContext as Application).primaryIp.value!!}")
    return (applicationContext as Application).primaryIp.value!!
}

public fun getUrl(ip: String, port: Int) = "http://$ip:$port"

internal fun Context.getPrimaryUrl(port: Int): String = getUrl(getPrimaryIp(), port)

public fun prioritizedIps(): List<String> {
    val intfs = ArrayList(NetworkInterface.getNetworkInterfaces().toList())
    intfs.sortByDescending {
        if (it.displayName.matches(Regex("wlan.*"))) {
            return@sortByDescending 1000
        }
        if (it.displayName.matches(Regex("rmnet.*"))) {
            return@sortByDescending 500
        }
        return@sortByDescending 10
    }
    return intfs.flatMap { intf ->
        Iterable { intf.inetAddresses.asSequence().filter { addr ->
            !addr.isLoopbackAddress && !addr.isLinkLocalAddress
        }.iterator() }
    }.sortedByDescending { ip ->
        if (ip is Inet4Address) {
            1000
        } else {
            0
        }
    }.map { it.hostAddress }.filterNotNull()
}

public fun getServerBaseUrlsFromIpPort(primaryIp: String, port: Int): String {
    val ipAddrs = prioritizedIps()

    MyLog.i("IP address: ${ipAddrs.joinToString()}")
    return ipAddrs.map { "http://$it:$port" }.joinToString("\n")
}

internal fun Context.getServerBaseUrls(port: Int): String = getServerBaseUrlsFromIpPort(getPrimaryIp(), port)

internal fun Context.getAppVersionName(): String {
    var v = ""
    try {
        v = packageManager.getPackageInfo(packageName, 0).versionName ?: "Unknown"
    } catch (e: PackageManager.NameNotFoundException) {
    }
    return v
}

internal fun Context.getAppVersionCode(): Long {
    var v = 0L
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            v = packageManager.getPackageInfo(packageName, 0).longVersionCode
        } else {
            @Suppress("DEPRECATION")
            v = packageManager.getPackageInfo(packageName, 0).versionCode.toLong()
        }
    } catch (e: PackageManager.NameNotFoundException) {
    }
    return v
}

internal fun Context.isOnWifi(): Boolean {
    val connectivityManager =
        getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager? ?: return false
    connectivityManager.allNetworks.forEach {
        if (connectivityManager.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) return true
    }
    return false
}

internal fun Context.convertDpToPx(dp: Float): Float {
    return dp * this.resources.displayMetrics.density
}
