/*
 * Copyright (C) 2026 Gergely Bódi (vendelin8)
 * Modified by Gergely Bódi (vendelin8) on 2026-12-22 for Send To Computer.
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

package io.github.vendelin8.sendtocomputer.logging

class MyUncaughtExceptionHandler(private val handler: Thread.UncaughtExceptionHandler?) :
    Thread.UncaughtExceptionHandler {
    override fun uncaughtException(t: Thread, e: Throwable) {
        MyLog.e("uncaughtException", e)
        handler?.uncaughtException(t, e)
    }
}
