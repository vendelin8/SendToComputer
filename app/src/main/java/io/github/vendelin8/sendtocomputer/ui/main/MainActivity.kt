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
package io.github.vendelin8.sendtocomputer.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.databinding.DataBindingUtil
import androidx.navigation.NavController
import androidx.navigation.Navigation
import io.github.vendelin8.sendtocomputer.R
import io.github.vendelin8.sendtocomputer.ShareRequest
import io.github.vendelin8.sendtocomputer.databinding.ActivityMainBinding
import io.github.vendelin8.sendtocomputer.logging.MyLog

class MainActivity : AppCompatActivity() {

    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MyLog.i("onCreate")
        DataBindingUtil.setContentView<ActivityMainBinding>(
            this,
            R.layout.activity_main
        )

        var request: ShareRequest? = null
        var viewTabPos: Int? = null

        if (intent.action == "io.github.vendelin8.sendtocomputer.VIEW_SERVE") {
            viewTabPos = intent.getIntExtra("viewTabPos", -1)
        } else {
            request = intent.generateShareRequest()
        }

        val bundle = if (viewTabPos != null) {
            MainFragment.createViewTabBundle(viewTabPos)
        } else if (request != null) {
            MainFragment.createBundle(request)
        } else {
            Bundle()
        }

        navController = Navigation.findNavController(this, R.id.main_nav_fragment)
        navController.setGraph(R.navigation.nav_main, bundle)
    }

    override fun onDestroy() {
        MyLog.i("onDestroy")
        super.onDestroy()
    }

    private fun Intent.generateShareRequest(): ShareRequest? {
        if (action == Intent.ACTION_SEND) {
            val uri = getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                ?: clipData?.let { data ->
                    (0 until data.itemCount).firstNotNullOfOrNull { index -> data.getItemAt(index).uri }
                }
            uri?.let {
                return ShareRequest.ShareRequestSingleFile(uri)
            }
            if (type?.startsWith("text") == true) {
                val text = getCharSequenceExtra(Intent.EXTRA_TEXT)
                    ?: clipData?.let { data ->
                        (0 until data.itemCount).firstNotNullOfOrNull { index -> data.getItemAt(index).text }
                    }
                return text?.let { ShareRequest.ShareRequestText(it.toString()) }
            }
        } else if (action == Intent.ACTION_SEND_MULTIPLE) {
            (getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                ?: clipData?.let { data ->
                    (0 until data.itemCount).mapNotNull { index -> data.getItemAt(index).uri }
                })?.let { uris ->
                return ShareRequest.ShareRequestMultipleFile(uris)
            }
        } else {
            MyLog.w("Unknown action: $action|$type")
        }
        return null
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp() || super.onSupportNavigateUp()
    }
}
