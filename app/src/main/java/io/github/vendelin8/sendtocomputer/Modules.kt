/*
    This file is part of Send To Computer  Copyright (C) 2019  Jimmy <https://github.com/jimmod/ShareToComputer>.
    Copyright (C) 2026 Gergely Bódi (vendelin8)
    Modified by Gergely Bódi (vendelin8) on 2026-12-22 for Send To Computer.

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

import androidx.fragment.app.Fragment
import io.github.vendelin8.sendtocomputer.gateway.ActivityHelper
import io.github.vendelin8.sendtocomputer.ui.main.MainViewModel
import io.github.vendelin8.sendtocomputer.ui.receive.ReceiveNavigation
import io.github.vendelin8.sendtocomputer.ui.receive.ReceiveViewModel
import io.github.vendelin8.sendtocomputer.ui.send.SendViewModel
import io.github.vendelin8.sendtocomputer.ui.setting.SettingNavigation
import io.github.vendelin8.sendtocomputer.webserver.WebServerMultipleFiles
import io.github.vendelin8.sendtocomputer.webserver.WebServerSingleFile
import io.github.vendelin8.sendtocomputer.webserver.WebServerText
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module


val applicationModule = module {
    factory { (port: Int) -> WebServerText(port) }
    factory { (port: Int) -> WebServerSingleFile(get(), port) }
    factory { (port: Int) -> WebServerMultipleFiles(get(), port) }
    factory { (fragment: Fragment) -> SettingNavigation(fragment) }
    factory { ActivityHelper() }
    viewModel { SendViewModel(get(), get()) }
    viewModel { MainViewModel(get()) }
    viewModel { (fragment: Fragment) ->
        ReceiveViewModel(
            get(),
            ReceiveNavigation(fragment, get())
        )
    }
}

object Module {
    const val PORT = "PORT"
}
