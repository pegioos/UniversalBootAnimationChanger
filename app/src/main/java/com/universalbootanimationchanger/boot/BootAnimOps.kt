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
import com.universalbootanimationchanger.root.Shell
import com.universalbootanimationchanger.root.ShellResult
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PathStatus(val exists: Boolean, val mounted: Boolean)

object BootAnimOps {
    private fun q(s: String) = Shell.quote(s)
    private fun fail(msg: String) = ShellResult(-1, msg)

    /** Copies a file from app storage into place as root, owned by root with the given mode. */
    private fun pushFile(ctx: Context, content: String, dest: String, mode: String): ShellResult {
        val tmp = File(ctx.cacheDir, "push_${System.nanoTime()}")
        tmp.writeText(content)
        val r = Shell.run("cp ${q(tmp.absolutePath)} ${q(dest)} && chown 0:0 ${q(dest)} && chmod $mode ${q(dest)}")
        tmp.delete()
        return r
    }

    private fun installModule(ctx: Context): ShellResult {
        val dir = Shell.run("mkdir -p ${q(ModuleConfig.ORIGINAL_DIR)}")
        if (!dir.ok) return dir
        val prop = "id=${ModuleConfig.MODULE_ID}\n" +
            "name=UniversalBootAnimationChanger\n" +
            "version=1.1.1\n" +
            "versionCode=3\n" +
            "author=UniversalBootAnimationChanger\n" +
            "description=Systemless boot animation changer (bind mounts)\n"
        return pushFile(ctx, prop, "${ModuleConfig.MODDIR}/module.prop", "644")
    }

    /**
     * For each path: unmount our previous bind, keep a one-time backup of the factory file,
     * then bind-mount the central zip over it. Output contains FAILED on any mount error.
     */
    private fun mountPaths(paths: List<String>): ShellResult {
        val sb = StringBuilder()
        for (p in paths) {
            val backup = "${ModuleConfig.ORIGINAL_DIR}/${ModuleConfig.backupName(p)}"
            sb.append("umount ${q(p)} 2>/dev/null; ")
            sb.append("if [ -f ${q(p)} ] && [ ! -f ${q(backup)} ]; then cp ${q(p)} ${q(backup)}; fi; ")
            sb.append("if [ -f ${q(p)} ] && ! mount --bind ${q(ModuleConfig.CENTRAL)} ${q(p)}; then echo FAILED ${q(p)}; fi; ")
        }
        val r = Shell.run(sb.toString())
        return if (r.out.contains("FAILED")) ShellResult(1, r.out) else r
    }

    /** Puts [zip] in the module as the active animation and mounts it. Does not touch service.sh. */
    private fun install(ctx: Context, zip: File, paths: List<String>): ShellResult {
        if (paths.isEmpty() || !paths.all { ModuleConfig.isSafePath(it) }) {
            return fail("Select at least one valid path in the Paths tab first.")
        }
        var r = installModule(ctx)
        if (!r.ok) return r
        r = Shell.run(
            "rm -f ${q(ModuleConfig.DISABLE)} && " +
                "cp ${q(zip.absolutePath)} ${q(ModuleConfig.CENTRAL)} && " +
                "chown 0:0 ${q(ModuleConfig.CENTRAL)} && chmod 644 ${q(ModuleConfig.CENTRAL)} && " +
                "{ chcon u:object_r:system_file:s0 ${q(ModuleConfig.CENTRAL)} 2>/dev/null || true; }"
        )
        if (!r.ok) return r
        return mountPaths(paths)
    }

    /** Writes the real service.sh (switch on) or the no-op version (switch off). */
    private fun writeService(ctx: Context, paths: List<String>, seconds: Int, on: Boolean): ShellResult {
        val content = if (on) ModuleConfig.buildServiceScript(paths, seconds) else ModuleConfig.DISABLED_SCRIPT
        return pushFile(ctx, content, ModuleConfig.SERVICE, "755")
    }

    /** Switches the active animation. service.sh is rewritten only if the switch is on. */
    suspend fun switchTo(ctx: Context, zip: File, paths: List<String>, seconds: Int, serviceOn: Boolean): ShellResult =
        withContext(Dispatchers.IO) {
            val r = install(ctx, zip, paths)
            if (!r.ok) return@withContext r
            writeService(ctx, paths, seconds, serviceOn)
        }

    /** Turns the "Run service.sh at boot" switch on or off. Writes service.sh right away. */
    suspend fun setServiceEnabled(ctx: Context, enabled: Boolean, paths: List<String>, seconds: Int): ShellResult =
        withContext(Dispatchers.IO) {
            if (enabled && (paths.isEmpty() || !paths.all { ModuleConfig.isSafePath(it) })) {
                return@withContext fail("Select at least one valid path in the Paths tab first.")
            }
            val r = installModule(ctx)
            if (!r.ok) return@withContext r
            writeService(ctx, paths, seconds, enabled)
        }

    /**
     * Test (seconds = null, no timer) or soft reboot (seconds = length). Uses a one-time script in
     * the app cache, so service.sh is not changed. Ends by restarting the framework (zygote).
     */
    suspend fun rebootWith(ctx: Context, zip: File, paths: List<String>, seconds: Int?): ShellResult =
        withContext(Dispatchers.IO) {
            val r = install(ctx, zip, paths)
            if (!r.ok) return@withContext r
            val script = File(ctx.cacheDir, "bootanim_once.sh")
            script.writeText(ModuleConfig.buildServiceScript(paths, seconds ?: 0, fixedModdir = ModuleConfig.MODDIR))
            val run = Shell.run("sh ${q(script.absolutePath)} >/dev/null 2>&1")
            script.delete()
            if (!run.ok) return@withContext run
            Shell.run("setprop ctl.restart zygote")
        }

    /** Unmounts our bind mounts (the factory files are untouched) and disables the module. */
    suspend fun restoreOriginal(ctx: Context, paths: List<String>): ShellResult = withContext(Dispatchers.IO) {
        val commands = paths.map { "umount ${q(it)} 2>/dev/null" } +
            listOf("rm -f ${q(ModuleConfig.CENTRAL)}", "[ -d ${q(ModuleConfig.MODDIR)} ] && touch ${q(ModuleConfig.DISABLE)}")
        Shell.run(commands.joinToString("; "))
        pushFile(ctx, "#!/system/bin/sh\n", ModuleConfig.SERVICE, "755")
    }

    /**
     * Scans the device and returns every known or found boot animation path that exists.
     * Also stores the scan results in [settings].
     */
    suspend fun detectPaths(settings: com.universalbootanimationchanger.Settings): List<String> =
        withContext(Dispatchers.IO) {
            val found = scanPaths()
            settings.scannedPaths = found.toSet()
            val status = pathStatus((ModuleConfig.KNOWN_PATHS + found).distinct())
            status.filterValues { it.exists }.keys.sorted()
        }

    suspend fun pathStatus(paths: List<String>): Map<String, PathStatus> = withContext(Dispatchers.IO) {
        if (paths.isEmpty()) return@withContext emptyMap()
        val cmd = paths.joinToString("; ") { p ->
            "if [ -f ${q(p)} ]; then echo ${q("E $p")}; fi; " +
                "if grep -q ${q(" $p ")} /proc/mounts; then echo ${q("M $p")}; fi"
        }
        val lines = Shell.run(cmd).out.lines().toSet()
        paths.associateWith { p -> PathStatus(exists = "E $p" in lines, mounted = "M $p" in lines) }
    }

    suspend fun scanPaths(): List<String> = withContext(Dispatchers.IO) {
        Shell.run(ModuleConfig.SCAN_CMD).out.lines()
            .map { it.trim() }
            .filter { ModuleConfig.isSafePath(it) && it.contains("bootanimation", ignoreCase = true) }
            .distinct()
            .sorted()
    }
}
