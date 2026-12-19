/*
 * Copyright (C) 2026 pegioos
 *
 * This file is part of UniversalBootAnimationChanger.
 *
 * UniversalBootAnimationChanger is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * UniversalBootAnimationChanger is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with UniversalBootAnimationChanger. If not, see <https://www.gnu.org/licenses/>.
 */

package com.universalbootanimationchanger.root

data class ShellResult(val code: Int, val out: String) {
    val ok: Boolean get() = code == 0
}

object Shell {
    /** Wraps [arg] in single quotes so the POSIX shell treats it as one literal word. */
    fun quote(arg: String): String = "'" + arg.replace("'", "'\\''") + "'"

    /** Runs [command] as root (`su -c`) and waits for it to finish. stderr is merged into the output. */
    fun run(command: String): ShellResult = try {
        val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        val out = process.inputStream.bufferedReader().use { it.readText() }
        ShellResult(process.waitFor(), out.trim())
    } catch (e: Exception) {
        ShellResult(-1, e.message ?: "su is not available")
    }
}
