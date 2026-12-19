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

package com.universalbootanimationchanger.boot

import android.content.Context
import android.net.Uri
import com.universalbootanimationchanger.media.BootAnimReader
import java.io.File

object Library {
    fun dir(ctx: Context): File = File(ctx.filesDir, "library").apply { mkdirs() }

    fun list(ctx: Context): List<File> =
        dir(ctx).listFiles { f -> f.isFile && f.extension.equals("zip", ignoreCase = true) }
            ?.sortedBy { it.name }
            ?: emptyList()

    fun sanitize(raw: String, fallback: String): String {
        val cleaned = raw.substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_', '.', ' ')
        return cleaned.take(60).ifEmpty { fallback }
    }

    /** Name shown in the UI: strips the origin prefix and the timestamp suffix. */
    fun displayName(file: File): String =
        file.nameWithoutExtension
            .replace(Regex("^(zip|mp4)_"), "")
            .replace(Regex("_\\d{10,}$"), "")

    /** Copies a picked .zip into the library after checking that desc.txt is valid. */
    fun importFrom(ctx: Context, uri: Uri, displayName: String?): Result<File> = runCatching {
        val tmp = File(ctx.cacheDir, "import_${System.nanoTime()}.zip")
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            tmp.outputStream().use { input.copyTo(it) }
        } ?: error("Cannot open the selected file")

        if (BootAnimReader.readDesc(tmp) == null) {
            tmp.delete()
            error("Not a boot animation: desc.txt is missing or malformed")
        }
        val base = sanitize(displayName.orEmpty().removeSuffix(".zip"), "imported")
        val target = File(dir(ctx), "zip_${base}_${System.currentTimeMillis()}.zip")
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        target
    }
}
