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

package com.universalbootanimationchanger.media

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.util.Collections
import java.util.zip.ZipFile
import kotlin.math.max

data class BootPart(val type: Char, val loop: Int, val pause: Int, val folder: String)

/** Parsed desc.txt: line 1 is "width height fps", following lines are "type loop pause folder". */
data class BootDesc(val width: Int, val height: Int, val fps: Int, val parts: List<BootPart>)

class BootPreview(
    val frames: List<ImageBitmap>,
    /** Indices into [frames] in the order they are shown. */
    val sequence: List<Int>,
    val fps: Int,
    val aspect: Float
)

object BootAnimReader {
    private val IMAGE_EXT = setOf("png", "jpg", "jpeg", "webp")
    private val SPACES = Regex("\\s+")

    fun readDesc(zip: File): BootDesc? = try {
        ZipFile(zip).use { z ->
            z.getEntry("desc.txt")?.let { e -> parseDesc(z.getInputStream(e).bufferedReader().readLines()) }
        }
    } catch (e: Exception) {
        null
    }

    fun parseDesc(lines: List<String>): BootDesc? {
        val clean = lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        if (clean.isEmpty()) return null
        val head = clean[0].split(SPACES)
        if (head.size < 3) return null
        val width = head[0].toIntOrNull() ?: return null
        val height = head[1].toIntOrNull() ?: return null
        val fps = head[2].toIntOrNull() ?: 30
        val parts = clean.drop(1).mapNotNull { line ->
            val t = line.split(SPACES)
            if (t.size < 4) return@mapNotNull null
            val loop = t[1].toIntOrNull() ?: return@mapNotNull null
            val pause = t[2].toIntOrNull() ?: return@mapNotNull null
            BootPart(t[0][0].lowercaseChar(), loop, pause, t[3].removePrefix("./").trim('/'))
        }
        return if (width > 0 && height > 0 && parts.isNotEmpty()) BootDesc(width, height, fps, parts) else null
    }

    private fun folderOf(name: String): String = name.replace('\\', '/').substringBeforeLast('/', "")

    /**
     * Decodes frames for on-screen preview (downscaled, capped). Loop counts of 0 (= forever on
     * device) are previewed as one pass, so preview timing is approximate.
     */
    fun loadPreview(zip: File, desc: BootDesc, maxFrames: Int = 180): BootPreview? {
        val sample = max(1, desc.height / 720)
        val frames = mutableListOf<ImageBitmap>()
        val sequence = mutableListOf<Int>()
        ZipFile(zip).use { z ->
            val entries = Collections.list(z.entries()).filter { !it.isDirectory }
            for (part in desc.parts) {
                if (frames.size >= maxFrames) break
                val indices = mutableListOf<Int>()
                entries
                    .filter { folderOf(it.name) == part.folder && it.name.substringAfterLast('.').lowercase() in IMAGE_EXT }
                    .sortedBy { it.name }
                    .forEach { entry ->
                        if (frames.size < maxFrames) {
                            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                            val bitmap = z.getInputStream(entry).use { BitmapFactory.decodeStream(it, null, opts) }
                            if (bitmap != null) {
                                frames.add(bitmap.asImageBitmap())
                                indices.add(frames.lastIndex)
                            }
                        }
                    }
                if (indices.isEmpty()) continue
                repeat(max(part.loop, 1)) { sequence.addAll(indices) }
                repeat(part.pause) { sequence.add(indices.last()) }
            }
        }
        if (frames.isEmpty() || sequence.isEmpty()) return null
        return BootPreview(frames, sequence, desc.fps.coerceAtLeast(1), desc.width.toFloat() / desc.height)
    }
}
