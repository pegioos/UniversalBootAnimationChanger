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

package com.universalbootanimationchanger

import android.content.Context

class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("ubac_prefs", Context.MODE_PRIVATE)

    /** "system", "white" or "black". */
    var themeMode: String
        get() = prefs.getString("theme_mode", "system") ?: "system"
        set(value) {
            prefs.edit().putString("theme_mode", value).apply()
        }

    /** "Run service.sh at boot" switch. Stays on or off until the user changes it. */
    var serviceEnabled: Boolean
        get() = prefs.getBoolean("service_enabled", false)
        set(value) {
            prefs.edit().putBoolean("service_enabled", value).apply()
        }

    /** Bootanimation paths (system, product, dark variants...) that get bind-mounted. */
    var selectedPaths: Set<String>
        get() = prefs.getStringSet("selected_paths", emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet("selected_paths", value.toSet()).apply()
        }

    /** Paths found by the last scan, kept so the list survives leaving the screen or the app. */
    var scannedPaths: Set<String>
        get() = prefs.getStringSet("scanned_paths", emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet("scanned_paths", value.toSet()).apply()
        }

    /** File name in the library of the animation that is currently switched to. */
    var appliedFile: String?
        get() = prefs.getString("applied_file", null)
        set(value) {
            prefs.edit().putString("applied_file", value).apply()
        }

    /** Length in seconds for one library animation (set after import/create or in its length dialog). */
    fun lengthFor(fileName: String): Int =
        prefs.getInt("len_$fileName", DEFAULT_SECONDS).coerceIn(0, 600)

    fun setLengthFor(fileName: String, seconds: Int) {
        prefs.edit().putInt("len_$fileName", seconds.coerceIn(0, 600)).apply()
    }

    companion object {
        const val DEFAULT_SECONDS = 12
    }
}
