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

data class RootStatus(
    val working: Boolean,
    val manager: String,
    val version: String,
    val supported: Boolean,
    val note: String
)

object RootStatusChecker {
    /** `@` is used instead of `$` so the shell snippet can live in a raw Kotlin string. */
    private val SCRIPT = """
echo uid=@(id -u)
if command -v magisk >/dev/null 2>&1; then
  echo mgr=Magisk
  echo ver=@(magisk -V 2>/dev/null)
elif [ -e /data/adb/ksud ] || command -v ksud >/dev/null 2>&1; then
  echo "mgr=KernelSU / KSU Next / SukiSU"
  echo ver=@(ksud -V 2>/dev/null)
elif [ -e /data/adb/apd ]; then
  echo mgr=APatch
  echo ver=@(apd -V 2>/dev/null)
else
  echo mgr=Unknown
  echo ver=-
fi
""".trimIndent().replace('@', '$')

    fun check(): RootStatus {
        val r = Shell.run(SCRIPT)
        val fields = r.out.lines().mapNotNull { line ->
            val eq = line.indexOf('=')
            if (eq > 0) line.substring(0, eq) to line.substring(eq + 1) else null
        }.toMap()

        if (fields["uid"] != "0") {
            val note = if (r.out.isBlank()) {
                "No answer from su. Grant root to this app in your root manager."
            } else {
                "Root was denied or is not installed."
            }
            return RootStatus(false, "None", "-", false, note)
        }

        val manager = fields["mgr"] ?: "Unknown"
        val version = fields["ver"]?.takeIf { it.isNotBlank() } ?: "-"
        // Tested range for Magisk: 26 up to 31.1 (version codes 26000 to 31199).
        val supported = if (manager == "Magisk") (version.toIntOrNull() ?: 0) in 26000..31199 else true
        val note = if (supported) "Root is active." else "Magisk version is outside the tested range (26 to 31.1)."
        return RootStatus(true, manager, version, supported, note)
    }
}
