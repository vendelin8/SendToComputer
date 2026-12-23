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

package io.github.vendelin8.sendtocomputer

import android.app.Application
import android.app.Instrumentation
import android.content.ClipData
import android.content.ClipDescription
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers
import androidx.test.espresso.intent.rule.IntentsTestRule
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.vendelin8.sendtocomputer.ui.main.MainActivity
import org.hamcrest.Matchers
import org.junit.After
import org.junit.Assert.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.Shadows
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val uiRule = IntentsTestRule(MainActivity::class.java, false, false)

    private val activity by lazy { uiRule.activity }
    private val application by lazy { ApplicationProvider.getApplicationContext<Application>() }

    @Before
    fun before() {
        ShadowLooper.pauseMainLooper()
        startKoin {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(applicationModule)
        }
    }

    @After
    fun after() {
        stopKoin()
        uiRule.finishActivity()
    }

    @Test
    fun open_launcher_should_not_start_service() {
        launchActivity()

        assertServiceNotStarted()
    }

    @Test
    fun share_text_should_start_service() {
        launchActivity(intentShareText)

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestText(text)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_text_no_wifi_should_not_start_service() {
        application.setupNoConnection()

        launchActivity(intentShareText)

        assertServiceNotStarted()
    }

    @Test
    fun share_single_file_should_start_service() {
        launchActivity(intentShareUri)

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestSingleFile(uri)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_single_file_from_clip_data_should_start_service() {
        launchActivity(intentShareUriFromClipData)

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestSingleFile(uri)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_text_mime_uri_from_clip_data_should_start_service() {
        launchActivity(intentShareTextMimeUriFromClipData)

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestSingleFile(uri)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_multiple_file_should_start_service() {
        launchActivity(intentShareUris)

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestMultipleFile(uris)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_multiple_files_from_clip_data_should_start_service() {
        launchActivity(intentShareUrisFromClipData)

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestMultipleFile(uris)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_file_select_one_file() {
        launchActivity()
        setupDummyForActionGetContent_singleFile()

        pressShareFileButton()

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestSingleFile(uri)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_file_select_multiple_files() {
        launchActivity()
        setupDummyForActionGetContent_multipleFiles()

        pressShareFileButton()

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestMultipleFile(uris)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_image_select_one_file() {
        launchActivity()
        setupDummyForActionPick_singleMedia()

        pressShareImageVideoButton()

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestSingleFile(uri)
        )
        assertServiceStarted(expectedIntent)
    }

    @Test
    fun share_image_select_multiple_files() {
        launchActivity()
        setupDummyForActionPick_multipleMedia()

        pressShareImageVideoButton()

        val expectedIntent = WebServerService.createIntent(
            ApplicationProvider.getApplicationContext(),
            ShareRequest.ShareRequestMultipleFile(uris)
        )
        assertServiceStarted(expectedIntent)
    }

    private fun setupDummyForActionGetContent_singleFile() {
        val resultIntent = Intent().apply {
            data = uri
        }
        val result = Instrumentation.ActivityResult(AppCompatActivity.RESULT_OK, resultIntent)
        Intents.intending(IntentMatchers.hasAction(Intent.ACTION_OPEN_DOCUMENT)).respondWith(result)
    }

    private fun setupDummyForActionGetContent_multipleFiles() {
        val resultIntent = Intent().apply {
            val item = ClipData.Item(uris[0])
            clipData = ClipData("", emptyArray(), item).apply {
                addItem(ClipData.Item(uris[1]))
            }
        }
        val result = Instrumentation.ActivityResult(AppCompatActivity.RESULT_OK, resultIntent)
        Intents.intending(IntentMatchers.hasAction(Intent.ACTION_OPEN_DOCUMENT)).respondWith(result)
    }

    private fun setupDummyForActionPick_singleMedia() {
        val resultIntent = Intent().apply {
            val item = ClipData.Item(uri)
            clipData = ClipData("", emptyArray(), item)
        }
        val result = Instrumentation.ActivityResult(AppCompatActivity.RESULT_OK, resultIntent)
        Intents.intending(IntentMatchers.hasAction(Intent.ACTION_PICK)).respondWith(result)
    }

    private fun setupDummyForActionPick_multipleMedia() {
        val resultIntent = Intent().apply {
            val item = ClipData.Item(uris[0])
            clipData = ClipData("", emptyArray(), item).apply {
                addItem(ClipData.Item(uris[1]))
            }
        }
        val result = Instrumentation.ActivityResult(AppCompatActivity.RESULT_OK, resultIntent)
        Intents.intending(IntentMatchers.hasAction(Intent.ACTION_PICK)).respondWith(result)
    }

    private fun launchActivity(intent: Intent? = null) {
        uiRule.launchActivity(intent)
    }

    private fun pressShareFileButton() {
        onView(withId(R.id.share_file)).perform(click())
    }

    private fun pressShareImageVideoButton() {
        onView(withId(R.id.share_media)).perform(click())
    }

    private fun assertServiceStarted(expectedIntent: Intent) {
        val serviceIntent = Shadows.shadowOf(activity).nextStartedService
        assertThat(serviceIntent, ExtraMatchers.sameComponentAs(expectedIntent))
        assertThat(serviceIntent, ExtraMatchers.sameExtrasAs(expectedIntent))
    }

    private fun assertServiceNotStarted() {
        val serviceIntent = Shadows.shadowOf(activity).nextStartedService
        assertThat(serviceIntent, Matchers.nullValue())
    }

    companion object {
        private const val text = "Hello World"
        private val intentShareText = Intent().apply {
            action = Intent.ACTION_SEND
            type = ClipDescription.MIMETYPE_TEXT_PLAIN
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val uri = Uri.fromFile(File.createTempFile("temp", "del"))!!
        val intentShareUri = Intent().apply {
            action = Intent.ACTION_SEND
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
        }
        val intentShareUriFromClipData = Intent().apply {
            action = Intent.ACTION_SEND
            type = "image/png"
            clipData = ClipData("shared content", arrayOf("image/png"), ClipData.Item(uri))
        }
        val intentShareTextMimeUriFromClipData = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/uri-list"
            clipData = ClipData("shared content", arrayOf("text/uri-list"), ClipData.Item(uri))
        }
        val uris = arrayListOf(
            Uri.fromFile(File.createTempFile("temp", "del")),
            Uri.fromFile(File.createTempFile("temp2", "del"))
        )
        val intentShareUris = Intent().apply {
            action = Intent.ACTION_SEND_MULTIPLE
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        }
        val intentShareUrisFromClipData = Intent().apply {
            action = Intent.ACTION_SEND_MULTIPLE
            type = "image/png"
            clipData = ClipData("shared content", arrayOf("image/png"), ClipData.Item(uris[0])).apply {
                addItem(ClipData.Item(uris[1]))
            }
        }

    }
}
