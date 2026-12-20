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

import android.content.Context
import android.net.Uri
import com.universalbootanimationchanger.boot.Library
import com.universalbootanimationchanger.root.Shell
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/**
 * Same pipeline as BootStudio: ffmpeg extracts scaled PNG frames into part0/, a desc.txt is
 * written, and the result is packed as a STORED zip in the library.
 */
object Mp4Converter {
    private const val BINARY_ASSET = "ffmpeg-bin"

    private fun hashStream(input: InputStream): String = input.use { stream ->
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(65536)
        while (true) {
            val n = stream.read(buf)
            if (n < 0) break
            md.update(buf, 0, n)
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Copies an asset to [dest] when its content differs from the file already there, so a newer
     * ffmpeg-bin in the APK replaces the old copy without clearing app data.
     */
    private fun syncAsset(ctx: Context, asset: String, dest: File): Boolean {
        val wanted = hashStream(ctx.assets.open(asset))
        if (dest.exists() && hashStream(dest.inputStream()) == wanted) return true
        val tmp = File(dest.parentFile, dest.name + ".tmp")
        ctx.assets.open(asset).use { input -> tmp.outputStream().use { input.copyTo(it) } }
        return tmp.renameTo(dest)
    }

    /**
     * FFmpeg loads libz.so from its own folder. If the assets do not provide one, the app loads
     * the zlib that Android already gives apps (System.loadLibrary), finds the file it came from,
     * and copies it to filesDir/libz.so. No root needed for this step.
     */
    private fun ensureZlib(ctx: Context) {
        val target = File(ctx.filesDir, "libz.so")
        if (target.isFile) return
        try {
            System.loadLibrary("z")
        } catch (e: UnsatisfiedLinkError) {
            error("Android did not provide zlib to this app: ${e.message}")
        }
        val path = File("/proc/self/maps").readLines()
            .map { it.substringAfterLast(' ') }
            .firstOrNull { it.endsWith("/libz.so") || it.endsWith("/libz.so.1") }
            ?: error("zlib is loaded, but its file location was not found")
        File(path).copyTo(target, overwrite = true)
    }

    private fun installBinary(ctx: Context): File? = try {
        val bin = File(ctx.filesDir, "ffmpeg")
        if (!syncAsset(ctx, BINARY_ASSET, bin)) {
            null
        } else {
            bin.setExecutable(true, false)
            ctx.assets.list("")
                ?.filter { it.startsWith("lib") && (it.endsWith(".so") || it.contains(".so.")) }
                ?.forEach { syncAsset(ctx, it, File(ctx.filesDir, it)) }
            bin
        }
    } catch (e: Exception) {
        null
    }

    fun convert(ctx: Context, source: Uri, name: String, width: Int, height: Int, fps: Int): Result<File> = runCatching {
        val bin = installBinary(ctx)
            ?: error("FFmpeg binary missing. Put your build in app/src/main/assets/ffmpeg-bin")

        val work = File(ctx.cacheDir, "bootanim_work").apply { deleteRecursively(); mkdirs() }
        val part0 = File(work, "part0").apply { mkdirs() }
        val src = File(work, "source.mp4")
        ctx.contentResolver.openInputStream(source)?.use { input ->
            src.outputStream().use { input.copyTo(it) }
        } ?: error("Cannot read the selected video")

        // Only the first video stream is used; audio is ignored (-an).
        val args = listOf(
            "-y", "-nostdin", "-i", src.absolutePath,
            "-map", "0:v:0", "-an",
            "-vf", "scale=$width:$height,fps=$fps",
            "${part0.absolutePath}/%05d.png"
        )
        // Runs as root like BootStudio does. The output is then chowned back to the app.
        val uid = ctx.applicationInfo.uid
        ensureZlib(ctx)
        val cmd = "LD_LIBRARY_PATH=${Shell.quote(ctx.filesDir.absolutePath)} " +
            "${Shell.quote(bin.absolutePath)} ${args.joinToString(" ") { Shell.quote(it) }}; " +
            "chown -R $uid:$uid ${Shell.quote(work.absolutePath)}"
        val r = Shell.run(cmd)
        if (part0.list().isNullOrEmpty()) error("FFmpeg produced no frames: ${r.out.takeLast(300)}")

        val desc = File(work, "desc.txt").apply { writeText("$width $height $fps\np 0 0 part0\n") }
        val out = File(Library.dir(ctx), "mp4_${Library.sanitize(name, "animation")}_${System.currentTimeMillis()}.zip")
        check(ZipWriter.writeStored(out, desc, part0)) { "Packing the zip failed" }
        work.deleteRecursively()
        out
    }
}
