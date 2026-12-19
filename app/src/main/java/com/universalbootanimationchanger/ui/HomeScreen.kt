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

package com.universalbootanimationchanger.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.universalbootanimationchanger.BuildConfig
import com.universalbootanimationchanger.Settings
import com.universalbootanimationchanger.boot.BootAnimOps
import com.universalbootanimationchanger.boot.Library
import com.universalbootanimationchanger.root.RootStatus
import com.universalbootanimationchanger.root.RootStatusChecker
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(settings: Settings, notify: (String) -> Unit, onOpenPaths: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var root by remember { mutableStateOf<RootStatus?>(null) }
    var rootBusy by remember { mutableStateOf(false) }
    var applied by remember { mutableStateOf(settings.appliedFile) }
    var serviceOn by remember { mutableStateOf(settings.serviceEnabled) }
    var library by remember { mutableStateOf(Library.list(context)) }
    var busy by remember { mutableStateOf(false) }
    var lengthFile by remember { mutableStateOf<File?>(null) }
    var pending by remember { mutableStateOf<RebootRequest?>(null) }

    fun refreshRoot() {
        scope.launch {
            rootBusy = true
            val status = withContext(Dispatchers.IO) { RootStatusChecker.check() }
            root = status
            // First time root is granted and nothing is selected yet: pick the paths automatically.
            if (status.working && settings.selectedPaths.isEmpty()) {
                val found = BootAnimOps.detectPaths(settings)
                if (found.isNotEmpty()) {
                    settings.selectedPaths = found.toSet()
                    notify("Root granted. Selected ${found.size} boot animation path(s) automatically.")
                }
            }
            rootBusy = false
        }
    }
    LaunchedEffect(Unit) { refreshRoot() }

    val paths = settings.selectedPaths.toList().sorted()
    val activeFile = applied?.let { File(Library.dir(context), it) }?.takeIf { it.exists() }
    val activeSeconds = activeFile?.let { settings.lengthFor(it.name) } ?: Settings.DEFAULT_SECONDS

    fun switchTo(file: File) {
        if (paths.isEmpty()) {
            notify("Select paths in the Paths tab first.")
            return
        }
        scope.launch {
            busy = true
            val r = BootAnimOps.switchTo(context, file, paths, settings.lengthFor(file.name), serviceOn)
            busy = false
            if (r.ok) {
                settings.appliedFile = file.name
                applied = file.name
                notify("Switched to ${Library.displayName(file)}.")
            } else {
                notify("Failed: ${r.out.take(160)}")
            }
        }
    }

    fun setService(on: Boolean) {
        if (paths.isEmpty()) {
            notify("Select paths in the Paths tab first.")
            return
        }
        scope.launch {
            busy = true
            val r = BootAnimOps.setServiceEnabled(context, on, paths, activeSeconds)
            busy = false
            if (r.ok) {
                settings.serviceEnabled = on
                serviceOn = on
                notify(if (on) "service.sh is on. It runs at every boot." else "service.sh is off. Nothing runs at boot.")
            } else {
                notify("Failed: ${r.out.take(160)}")
            }
        }
    }

    fun restore() {
        if (paths.isEmpty()) {
            notify("Select paths in the Paths tab first.")
            return
        }
        scope.launch {
            busy = true
            val r = BootAnimOps.restoreOriginal(context, paths)
            busy = false
            if (r.ok) {
                settings.appliedFile = null
                applied = null
                notify("Restored the system animation after the next reboot.")
            } else {
                notify("Failed: ${r.out.take(160)}")
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        RootCard(root, rootBusy, onRefresh = { refreshRoot() })

        if (paths.isEmpty()) {
            SectionCard("Select paths first", Icons.Rounded.FolderOpen) {
                Text(
                    "Switching, Test, Soft reboot and service.sh need at least one boot animation path. Scan and pick them first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onOpenPaths, modifier = Modifier.fillMaxWidth()) { Text("Open Paths") }
            }
        }

        SectionCard("Active animation", Icons.Rounded.PlayCircle) {
            Text(
                activeFile?.let { Library.displayName(it) } ?: "None switched yet",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                if (activeFile != null) "Length: $activeSeconds s" else "Pick one in the Library below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Paths: ${if (paths.isEmpty()) "none selected" else "${paths.size} selected"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionCard("service.sh", Icons.Rounded.Code) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Run at boot", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Writes the active animation and its length into service.sh and applies it at every boot. " +
                            "Stays on or off until you change it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = serviceOn, onCheckedChange = { setService(it) }, enabled = !busy)
            }
        }

        SectionCard("Test & soft reboot", Icons.Rounded.RestartAlt) {
            Text(
                "Use the active animation and its length. They do not change service.sh. The app closes during the restart.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        val f = activeFile
                        if (f == null) notify("Switch to an animation first.") else pending = RebootRequest(f, null)
                    },
                    enabled = !busy && paths.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(Icons.Rounded.Science, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Test")
                }
                Button(
                    onClick = {
                        val f = activeFile
                        if (f == null) notify("Switch to an animation first.") else pending = RebootRequest(f, activeSeconds)
                    },
                    enabled = !busy && paths.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Soft reboot")
                }
            }
            OutlinedButton(
                onClick = {
                    val f = activeFile
                    if (f == null) notify("Switch to an animation first.") else lengthFile = f
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Change length")
            }
        }

        SectionCard("Library", Icons.Rounded.VideoLibrary) {
            if (library.isEmpty()) {
                Text(
                    "No animations yet. Create one from an MP4 or import a boot animation zip.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            library.forEach { file ->
                val isActive = file.name == applied
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            Library.displayName(file),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            (if (isActive) "Active · " else "") + "${settings.lengthFor(file.name)} s · ${file.length() / 1024} KB",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    FilledTonalButton(onClick = { switchTo(file) }, enabled = !busy && !isActive && paths.isNotEmpty()) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isActive) "Active" else "Switch")
                    }
                    TextButton(onClick = { lengthFile = file }) { Text("Length") }
                    IconButton(onClick = {
                        file.delete()
                        library = Library.list(context)
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                    }
                }
            }
        }

        OutlinedButton(onClick = { restore() }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Restore system animation")
        }

        Text(
            "UniversalBootAnimationChanger ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    lengthFile?.let { file ->
        LengthDialog(file, settings, scope, notify) { lengthFile = null }
    }

    RebootDialog(pending, onDismiss = { pending = null }) { req ->
        pending = null
        launchReboot(scope, context, settings, req, notify)
    }
}

@Composable
private fun RootCard(status: RootStatus?, busy: Boolean, onRefresh: () -> Unit) {
    val ok = status?.working == true
    val container = if (ok) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
    val content = if (ok) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        busy -> "Checking root…"
                        ok -> "Root working"
                        status == null -> "Root not checked"
                        else -> "Root not working"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = content
                )
                Text(
                    status?.let { "${it.manager} ${it.version}. ${it.note}" } ?: "Checking…",
                    style = MaterialTheme.typography.bodySmall,
                    color = content
                )
            }
            IconButton(onClick = onRefresh, enabled = !busy) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Check root", tint = content)
            }
        }
    }
}
