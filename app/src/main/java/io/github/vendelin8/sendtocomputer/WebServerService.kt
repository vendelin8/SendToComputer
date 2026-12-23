/*
    This file is part of Send To Computer  Copyright (C) 2019  Jimmy <https://github.com/jimmod/ShareToComputer>.
    Copyright (C) 2026 Gergely Bódi (vendelin8)
    Modified by Gergely Bódi (vendelin8) on 2026-12-23 for Send To Computer.

    Send To Computer is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    Send To Computer is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with Send To Computer.  If not, see <https://www.gnu.org/licenses/>.
*/
@file:Suppress("DEPRECATION")

package io.github.vendelin8.sendtocomputer

import android.app.*
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.*
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.MutableLiveData
import io.github.vendelin8.sendtocomputer.coroutines.TestableDispatchers
import io.github.vendelin8.sendtocomputer.ext.getPrimaryUrl
import io.github.vendelin8.sendtocomputer.ext.getServerBaseUrls
import io.github.vendelin8.sendtocomputer.logging.MyLog
import io.github.vendelin8.sendtocomputer.ui.main.MainActivity
import io.github.vendelin8.sendtocomputer.webserver.WebServer
import io.github.vendelin8.sendtocomputer.webserver.WebServerMultipleFiles
import io.github.vendelin8.sendtocomputer.webserver.WebServerSingleFile
import io.github.vendelin8.sendtocomputer.webserver.WebServerText
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.core.parameter.parametersOf
import java.io.IOException
import java.net.Inet4Address
import java.net.ServerSocket
import android.content.pm.ServiceInfo

class WebServerService : Service() {

    private var webServer: WebServer? = null
    private var stopper: StopperThread? = null
    private var request: ShareRequest? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var wlanStatusReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        isRunning.value = true

        val refreshIpAndRestart = {
            GlobalScope.launch(TestableDispatchers.Main) {
                (application as Application).refreshPrimaryIp()
                restart()
            }
        }

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onLosing(network: Network, maxMsToLive: Int) {
                refreshIpAndRestart()
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                refreshIpAndRestart()
            }
        }

        (getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager).registerNetworkCallback(
            NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
                .build(),
            networkCallback
        )

        this.networkCallback = networkCallback

        val wlanStatusReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                Handler().postDelayed({ refreshIpAndRestart() }, 1000)
            }
        }
        registerReceiver(wlanStatusReceiver, IntentFilter().apply {
            addAction("android.net.wifi.WIFI_AP_STATE_CHANGED")
            addAction(WifiManager.SUPPLICANT_CONNECTION_CHANGE_ACTION)
        })
        this.wlanStatusReceiver = wlanStatusReceiver
    }

    fun restart() {
        webServer?.stop()
        stopper?.cancel()

        request?.let { request ->
            val port = findFreePort()
            webServer = when (request) {
                is ShareRequest.ShareRequestText -> get<WebServerText>(parameters = {
                    parametersOf(
                        port
                    )
                }).apply {
                    setText(
                        request.text
                    )
                }
                is ShareRequest.ShareRequestSingleFile -> get<WebServerSingleFile>(parameters = {
                    parametersOf(
                        port
                    )
                }).apply {
                    setUri(
                        request.uri
                    )
                }
                is ShareRequest.ShareRequestMultipleFile -> get<WebServerMultipleFiles>(parameters = {
                    parametersOf(
                        port
                    )
                }).apply {
                    setUris(
                        request.uris
                    )
                }
            }
            stopper = StopperThread(this, webServer!!).also { it.start() }
            WebServerService.port.value = port
            webServer!!.start()
            startForeground(NOTIFICATION_ID, createNotification())
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        MyLog.i("onStartCommand")
        startForeground(NOTIFICATION_ID, createNotification())
        intent?.getParcelableExtra<ShareRequest>(EXTRA_REQUEST)?.let { request ->
            this.request = request
            restart()
            return START_STICKY
        }

        stopSelf()
        return START_NOT_STICKY
    }

    private fun findFreePort(): Int {
        for (port in 8080..8100) {
            var socket: ServerSocket? = null
            try {
                socket = ServerSocket(port)
            } catch (ex: IOException) {
                continue
            } finally {
                try {
                    socket?.close()
                } catch (ex: IOException) {
                }
            }
            MyLog.i("free port: $port")
            return port
        }
        MyLog.e("no free port found")
        throw IOException("no free port found")
    }

    private fun createNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.channel_name)
            val descriptionText = getString(R.string.channel_description)
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(Application.CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            // Register the channel with the system
            val notificationManager = NotificationManagerCompat.from(this)
            notificationManager.createNotificationChannel(channel)
        }
        val stopIntent = ActionActivity.stopShareIntent(this)
        val stopPendingIntent = TaskStackBuilder.create(this).run {
            addNextIntentWithParentStack(stopIntent)
            getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val builder = NotificationCompat.Builder(this, Application.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(
                getString(
                    R.string.notification_server_text,
                    this.getPrimaryUrl(WebServerService.port.value!!)
                )
            )
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText(getString(
                    R.string.notification_server_text,
                    this.getServerBaseUrls(WebServerService.port.value!!)
                ))
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(TaskStackBuilder.create(this).run {
                addNextIntentWithParentStack(Intent(this@WebServerService, MainActivity::class.java).apply {
                    action = "io.github.vendelin8.sendtocomputer.VIEW_SERVE"
                    putExtra("viewTabPos", 0)
                })
                getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            })
            .addAction(
                R.mipmap.ic_launcher, getString(R.string.stop_share),
                stopPendingIntent
            )
        return builder.build()
    }

    override fun onDestroy() {
        MyLog.i("onDestroy")
        networkCallback?.let {
            (getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager).unregisterNetworkCallback(
                it
            )
        }
        wlanStatusReceiver?.let {
            unregisterReceiver(wlanStatusReceiver)
        }
        webServer?.stop()
        stopper?.cancel()
        isRunning.value = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    companion object {
        private const val EXTRA_REQUEST = "request"
        private const val NOTIFICATION_ID = 1945

        var isRunning = MutableLiveData<Boolean>().apply { value = false }
        var port = MutableLiveData<Int>().apply { value = 8080 }

        fun createIntent(context: Context, request: ShareRequest?): Intent {
            return Intent(context, WebServerService::class.java).apply {
                request?.let {
                    putExtra(EXTRA_REQUEST, it)
                    val uris = when (it) {
                        is ShareRequest.ShareRequestText -> emptyList()
                        is ShareRequest.ShareRequestSingleFile -> listOf(it.uri)
                        is ShareRequest.ShareRequestMultipleFile -> it.uris
                    }
                    uris.firstOrNull()?.let { firstUri ->
                        clipData = ClipData(
                            ClipDescription("Shared content", arrayOf("text/uri-list")),
                            ClipData.Item(firstUri)
                        )
                        uris.drop(1).forEach { uri ->
                            clipData?.addItem(ClipData.Item(uri))
                        }
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
            }
        }
    }

}

class StopperThread(
    private val service: Service,
    private val webServer: WebServer,
    private val autoStopTime: Int = TIME_AUTO_STOP
) : Thread() {

    private var isStopped = false

    override fun run() {
        while (!isStopped) {
            val autoStopTime = webServer.lastAccessTime + autoStopTime
            if (System.currentTimeMillis() >= autoStopTime) {
                MyLog.i("Auto stop service after ${autoStopTime}ms")
                service.stopSelf()
                break
            }
            sleep(autoStopTime - System.currentTimeMillis())
        }
    }

    fun cancel() {
        isStopped = true
    }

    companion object {
        private const val TIME_AUTO_STOP = 5 * 60 * 1000
    }
}
