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

package io.github.vendelin8.sendtocomputer.ui.send

import androidx.lifecycle.map
import android.app.Instrumentation
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.MediaStore
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import com.google.gson.Gson
import com.google.zxing.BarcodeFormat
import io.github.vendelin8.sendtocomputer.*
import io.github.vendelin8.sendtocomputer.coroutines.TestableDispatchers
import io.github.vendelin8.sendtocomputer.ext.*
import io.github.vendelin8.sendtocomputer.ext.convertDpToPx
import io.github.vendelin8.sendtocomputer.ext.getPrimaryUrl
import io.github.vendelin8.sendtocomputer.ext.getServerBaseUrls
import io.github.vendelin8.sendtocomputer.gateway.ActivityHelper
import io.github.vendelin8.sendtocomputer.logging.MyLog
import io.github.vendelin8.sendtocomputer.ui.main.MainViewModel
import com.journeyapps.barcodescanner.BarcodeEncoder
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope

@AllOpen
class SendViewModel(context: Context, val activityHelper: ActivityHelper) :
    MainViewModel(context) {

    private val devicePort = WebServerService.port
    private val combinedIpAndPort = MediatorLiveData<Pair<String, Int>>().apply {
        value = Pair("unknown", 8080)
        addSource((context.applicationContext as Application).primaryIp) {
            value = Pair(it, WebUploadService.port.value!!)
        }
        addSource(WebUploadService.port) {
            value = Pair((context.applicationContext as Application).primaryIp.value!!, it)
        }
    }
    private val primaryUrl: LiveData<String> = combinedIpAndPort.map {
        getUrl(it.first, it.second)
    }.apply {
        observeForever { updateWebServerUi() }
    }
    private val serverBaseUrls: LiveData<String> = combinedIpAndPort.map {
        getServerBaseUrlsFromIpPort(it.first, it.second)
    }.apply {
        observeForever {  }
    }
    private val isAbleToShareData = MediatorLiveData<Boolean>().apply {
        addSource(WebUploadService.isRunning) {
            this.value = !it
        }
    }
    private var qrCode = MutableLiveData<Drawable>()
    private var qrCodeBitmap: Bitmap? = null
    lateinit var activity: FragmentActivity

    fun selectFile() {
        MyLog.i("Select File")
        viewModelScope.launch(TestableDispatchers.Default) {
            val intent =
                Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            activityHelper.startActivityForResult(activity, intent)?.let { result ->
                handleSelectFileResult(result)
            }
        }
    }

    fun selectMedia() {
        MyLog.i("Select Media")
        viewModelScope.launch(TestableDispatchers.Default) {
            val intent =
                Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            activityHelper.startActivityForResult(activity, intent)?.let { result ->
                handleSelectFileResult(result)
            }
        }
    }

    // Workaround for https://github.com/SimpleMobileTools/Simple-Gallery/issues/1942 for Simple Gallery...
    fun selectImageOnly() {
        MyLog.i("Select Image Only")
        viewModelScope.launch(TestableDispatchers.Default) {
            val intent =
                Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            activityHelper.startActivityForResult(activity, intent)?.let { result ->
                handleSelectFileResult(result)
            }
        }
    }

    fun isAbleToShare(): LiveData<Boolean> = isAbleToShareData

    private fun handleSelectFileResult(result: Instrumentation.ActivityResult) {
        MyLog.i("*Result: ${result.resultCode}|${result.resultData?.extras?.keySet()}")
        if (result.resultCode == AppCompatActivity.RESULT_OK) {
            result.resultData.data?.run {
                startWebService(ShareRequest.ShareRequestSingleFile(this))
            }
            result.resultData.clipData?.run {
                if (this.itemCount == 1) {
                    startWebService(ShareRequest.ShareRequestSingleFile(this.getItemAt(0).uri))
                } else {
                    val uris = mutableListOf<Uri>()
                    for (i in 0 until this.itemCount) {
                        uris.add(this.getItemAt(i).uri)
                    }
                    startWebService(ShareRequest.ShareRequestMultipleFile(uris))
                }
            }
            updateWebServerUi()
        }
    }

    private fun updateWebServerUi() {
        viewModelScope.launch(TestableDispatchers.Main) {
            qrCodeBitmap?.recycle()
            qrCodeBitmap = generateQrCode()
            qrCode.value = BitmapDrawable(context.resources, qrCodeBitmap)
        }
    }

    private fun generateQrCode(): Bitmap {
        val barcodeEncoder = BarcodeEncoder()
        val barcodeContent = primaryUrl.value
        return barcodeEncoder.encodeBitmap(
            barcodeContent,
            BarcodeFormat.QR_CODE,
            context.convertDpToPx(200F).toInt(), context.convertDpToPx(200F).toInt()
        )
    }

    fun stopShare() {
        stopWebService()
    }


    private fun stopWebService() {
        val intent = WebServerService.createIntent(context, null)
        context.stopService(intent)
    }

    fun isSharing(): MutableLiveData<Boolean> {
        return WebServerService.isRunning
    }

    fun primaryUrl() = primaryUrl
    fun serverBaseUrls() = serverBaseUrls
    fun devicePort() = devicePort
    fun qrCode() = qrCode

    fun copyPrimaryUrl() {
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(
            ClipData.newPlainText("shareToComputerUrl", primaryUrl().value!!)
        )
    }
}
