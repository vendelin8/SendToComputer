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
package io.github.vendelin8.sendtocomputer.logging

import org.koin.core.logger.Level
import org.koin.core.logger.Logger
import org.koin.core.logger.MESSAGE

class KoinLogger : Logger() {

    override fun display(level: Level, msg: MESSAGE) {
        when (level) {
            Level.DEBUG -> MyLog.d(msg)
            Level.INFO -> MyLog.i(msg)
            Level.WARNING -> MyLog.w(msg)
            Level.ERROR -> MyLog.e(msg)
            Level.NONE -> Unit
        }
    }

}
