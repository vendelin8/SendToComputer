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
package io.github.vendelin8.sendtocomputer

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import io.github.vendelin8.sendtocomputer.ui.setting.SettingNavigation
import io.github.vendelin8.sendtocomputer.webserver.WebServerMultipleFiles
import io.github.vendelin8.sendtocomputer.webserver.WebServerSingleFile
import io.github.vendelin8.sendtocomputer.webserver.WebServerText
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.inject
import org.koin.test.mock.declareMock
import org.mockito.Mockito
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.io.File

@RunWith(RobolectricTestRunner::class)
class WebServerServiceTest : KoinTest {

    private val application by lazy { ApplicationProvider.getApplicationContext<Application>() }
    private val webServerText by inject<WebServerText>()
    private val webServerSingleFile by inject<WebServerSingleFile>()
    private val webServerMultipleFiles by inject<WebServerMultipleFiles>()

    private val testModule = module {
        single { webServerText }
        single { webServerSingleFile }
        single { webServerMultipleFiles }
    }

    @Before
    fun before() {
        startKoin {
            modules(testModule)
        }
        declareMock<WebServerText>()
        declareMock<WebServerSingleFile>()
        declareMock<WebServerMultipleFiles>()
        Mockito.`when`(webServerText.lastAccessTime).thenReturn(System.currentTimeMillis())
        Mockito.`when`(webServerSingleFile.lastAccessTime).thenReturn(System.currentTimeMillis())
        Mockito.`when`(webServerMultipleFiles.lastAccessTime).thenReturn(System.currentTimeMillis())
    }

    @After
    fun after() {
        stopKoin()
    }

    @Test
    fun intent_doesnt_contain_request() {
        val service = Robolectric.buildService(WebServerService::class.java).create()
        service.startCommand(0, 0)

        val shadow = Shadows.shadowOf(service.get())
        Assert.assertEquals(true, shadow.isStoppedBySelf)
    }

    @Test
    fun intent_request_text() {
        val text = "Hello World"
        val request = ShareRequest.ShareRequestText(text)
        val service = Robolectric.buildService(
            WebServerService::class.java,
            WebServerService.createIntent(application, request)
        ).create()
        service.startCommand(0, 0)

        val shadow = Shadows.shadowOf(service.get())
        Assert.assertEquals(false, shadow.isStoppedBySelf)
        Mockito.verify(webServerText).setText(text)
        Mockito.verify(webServerText).start()
    }

    @Test
    fun intent_request_single_file() {
        val uri = Uri.fromFile(File.createTempFile("temp", "del"))
        val request = ShareRequest.ShareRequestSingleFile(uri)
        val service = Robolectric.buildService(
            WebServerService::class.java,
            WebServerService.createIntent(application, request)
        ).create()
        service.startCommand(0, 0)

        val shadow = Shadows.shadowOf(service.get())
        Assert.assertEquals(false, shadow.isStoppedBySelf)
        Mockito.verify(webServerSingleFile).setUri(uri)
        Mockito.verify(webServerSingleFile).start()
    }

    @Test
    fun intent_request_multiple_files() {
        val uris = listOf<Uri>(
            Uri.fromFile(File.createTempFile("temp", "del")),
            Uri.fromFile(File.createTempFile("temp", "del")),
            Uri.fromFile(File.createTempFile("temp", "del"))
        )
        val request = ShareRequest.ShareRequestMultipleFile(uris)
        val service = Robolectric.buildService(
            WebServerService::class.java,
            WebServerService.createIntent(application, request)
        ).create()
        service.startCommand(0, 0)

        val shadow = Shadows.shadowOf(service.get())
        Assert.assertEquals(false, shadow.isStoppedBySelf)
        Mockito.verify(webServerMultipleFiles).setUris(uris)
        Mockito.verify(webServerMultipleFiles).start()
    }

    @Test
    fun share_intent_forwards_uri_read_grants() {
        val uris = listOf(
            Uri.parse("content://share.provider/item/1"),
            Uri.parse("content://share.provider/item/2")
        )

        val singleIntent = WebServerService.createIntent(
            application,
            ShareRequest.ShareRequestSingleFile(uris[0])
        )
        val multipleIntent = WebServerService.createIntent(
            application,
            ShareRequest.ShareRequestMultipleFile(uris)
        )

        Assert.assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, singleIntent.flags)
        Assert.assertEquals(uris[0], singleIntent.clipData?.getItemAt(0)?.uri)
        Assert.assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, multipleIntent.flags)
        Assert.assertEquals(uris.size, multipleIntent.clipData?.itemCount)
        Assert.assertEquals(uris[1], multipleIntent.clipData?.getItemAt(1)?.uri)
    }

    @Test
    fun test() {

        val test = Mockito.mock(SettingNavigation::class.java)
        Mockito.doNothing().`when`(test).openAboutScreen()
        test.openAboutScreen()

    }

}
