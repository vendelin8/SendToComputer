/*
 *     This file is part of Send To Computer  Copyright (C) 2019  Jimmy <https://github.com/jimmod/ShareToComputer>.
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

package io.github.vendelin8.sendtocomputer.gateway

import android.app.Instrumentation
import android.content.Intent
import android.util.SparseArray
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import com.google.zxing.integration.android.IntentIntegrator
import io.github.vendelin8.sendtocomputer.AllOpen
import io.github.vendelin8.sendtocomputer.coroutines.TestableDispatchers
import io.github.vendelin8.sendtocomputer.logging.MyLog
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

@AllOpen
class ActivityHelper {

    fun startActivityForResult(
        activity: FragmentActivity,
        intent: Intent
    ): Instrumentation.ActivityResult? {
        if (activity.isFinishing) {
            return null
        }
        val result = CompletableDeferred<Instrumentation.ActivityResult>()
        val requestCode = (Math.random() * 1000).toInt()

        var fragment = activity.supportFragmentManager.findFragmentByTag(TAG) as FragmentHelper?
        if (fragment == null) {
            fragment = FragmentHelper()
            GlobalScope.launch(TestableDispatchers.Main) {
                MyLog.d("Add headless fragment")
                activity.supportFragmentManager
                    .beginTransaction()
                    .add(fragment, TAG)
                    .commitNowAllowingStateLoss()
            }
        }
        fragment.addMapping(requestCode, result)

        GlobalScope.launch(TestableDispatchers.Main) {
            fragment.startActivityForResult(intent, requestCode)
        }
        return runBlocking {
            return@runBlocking result.await()
        }
    }


    fun startQrCodeScan(activity: FragmentActivity): Instrumentation.ActivityResult? {
        if (activity.isFinishing) {
            return null
        }
        val result = CompletableDeferred<Instrumentation.ActivityResult>()
        val requestCode = IntentIntegrator.REQUEST_CODE

        var fragment = activity.supportFragmentManager.findFragmentByTag(TAG) as FragmentHelper?
        if (fragment==null) {
            fragment = FragmentHelper()
            GlobalScope.launch(TestableDispatchers.Main) {
                MyLog.d("Add headless fragment")
                activity.supportFragmentManager
                    .beginTransaction()
                    .add(fragment, TAG)
                    .commitNowAllowingStateLoss()
            }
        }
        fragment.addMapping(requestCode, result)

        GlobalScope.launch(TestableDispatchers.Main) {
            IntentIntegrator.forSupportFragment(fragment).initiateScan()
        }
        return runBlocking {
            return@runBlocking result.await()
        }
    }

}

class FragmentHelper : Fragment() {

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        MyLog.i("onActivityResult $requestCode|$resultCode|${data?.extras?.keySet()}")
        map[requestCode].complete(Instrumentation.ActivityResult(resultCode, data))
        map.remove(requestCode)
    }

    fun addMapping(requestCode: Int, result: CompletableDeferred<Instrumentation.ActivityResult>) {
        MyLog.d("Add result code mapping $requestCode|")
        map.put(requestCode, result)
    }

    companion object {
        private val map = SparseArray<CompletableDeferred<Instrumentation.ActivityResult>>()
    }

}

private const val TAG = "startActivityForResult"
