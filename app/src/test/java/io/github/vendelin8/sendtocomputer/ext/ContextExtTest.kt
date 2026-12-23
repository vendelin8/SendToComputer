/*
 *     This file is part of Send To Computer  Copyright (C) 2019  Jimmy <https://github.com/jimmod/ShareToComputer>.
 *     Copyright (C) 2026 Gergely Bódi (vendelin8)
 *     Modified by Gergely Bódi (vendelin8) on 2026-12-23 for Send To Computer.
 *
 *     Send To Computer is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Send To Computer is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with Send To Computer.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package io.github.vendelin8.sendtocomputer.ext

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import io.github.vendelin8.sendtocomputer.setupNoConnection
import io.github.vendelin8.sendtocomputer.setupOtherConnection
import io.github.vendelin8.sendtocomputer.setupVpnConnection
import io.github.vendelin8.sendtocomputer.setupWifiConnection
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class ContextExtTest {

    private val application by lazy { ApplicationProvider.getApplicationContext<Application>() }

    @Before
    fun before() {
        application.setupNoConnection()
    }

    @Test
    fun isOnWifi_no_connectivity_manager() {
        @Suppress("DEPRECATION")
        Shadows.shadowOf(application).setSystemService(Context.CONNECTIVITY_SERVICE, null)
        assertEquals(false, application.isOnWifi())
    }

    @Test
    fun isOnWifi_no_network() {
        application.setupNoConnection()
        assertEquals(false, application.isOnWifi())
    }

    @Test
    fun isOnWifi_connected_to_wifi() {
        application.setupWifiConnection()
        assertEquals(true, application.isOnWifi())
    }

    @Test
    fun isOnWifi_connected_to_wifi_and_vpn() {
        application.setupWifiConnection()
        application.setupVpnConnection()
        application.setupOtherConnection()
        assertEquals(true, application.isOnWifi())
    }

    @Test
    fun getFileName_content_uri_without_display_name_or_path() {
        assertEquals("shared-content", application.getFileName(Uri.parse("content://share.provider")))
    }

}
