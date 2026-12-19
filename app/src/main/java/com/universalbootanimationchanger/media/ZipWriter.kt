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

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ZipWriter {
    /** Writes desc.txt plus the part folder as an uncompressed (STORED) zip, the format bootanimation expects. */
    fun writeStored(output: File, desc: File, partDir: File): Boolean = try {
        ZipOutputStream(BufferedOutputStream(FileOutputStream(output))).use { zos ->
            zos.setMethod(ZipOutputStream.STORED)
            addEntry(zos, "desc.txt", desc.readBytes())
            partDir.listFiles()
                ?.filter { it.isFile }
                ?.sortedBy { it.name }
                ?.forEach { addEntry(zos, "${partDir.name}/${it.name}", it.readBytes()) }
        }
        true
    } catch (e: Exception) {
        false
    }

    private fun addEntry(zos: ZipOutputStream, name: String, bytes: ByteArray) {
        val checksum = CRC32().apply { update(bytes) }
        val entry = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = bytes.size.toLong()
            compressedSize = bytes.size.toLong()
            crc = checksum.value
        }
        zos.putNextEntry(entry)
        zos.write(bytes)
        zos.closeEntry()
    }
}
