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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalbootanimationchanger.Settings
import com.universalbootanimationchanger.boot.BootAnimOps
import com.universalbootanimationchanger.boot.ModuleConfig
import com.universalbootanimationchanger.boot.PathStatus
import kotlinx.coroutines.launch

@Composable
fun PathsScreen(settings: Settings, notify: (String) -> Unit) {
    val scope = rememberCoroutineScope()

    // Both lists come from settings, so they survive leaving this screen or closing the app.
    var scanned by remember { mutableStateOf(settings.scannedPaths.toList().sorted()) }
    var chosen by remember { mutableStateOf(settings.selectedPaths) }
    var status by remember { mutableStateOf<Map<String, PathStatus>>(emptyMap()) }
    var scanning by remember { mutableStateOf(false) }

    val candidates = (ModuleConfig.KNOWN_PATHS + scanned).distinct()

    fun toggle(path: String) {
        chosen = if (path in chosen) chosen - path else chosen + path
        settings.selectedPaths = chosen
    }

    LaunchedEffect(Unit) {
        status = BootAnimOps.pathStatus(candidates)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Root is needed to scan and mount paths. Magisk 26 to 31.1, KernelSU, KSU Next, SukiSU and other managers are supported. " +
                "Each selected path is bind-mounted with the animation. Dark variants (bootanimation-dark.zip) are included when found. " +
                "Selections are saved automatically.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    scope.launch {
                        scanning = true
                        val found = BootAnimOps.scanPaths()
                        scanned = found
                        settings.scannedPaths = found.toSet()
                        status = BootAnimOps.pathStatus((ModuleConfig.KNOWN_PATHS + found).distinct())
                        scanning = false
                        notify("Scan finished: ${found.size} extra file(s) found.")
                    }
                },
                enabled = !scanning,
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                if (scanning) {
                    CircularProgressIndicator(Modifier.height(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                }
                Spacer(Modifier.width(8.dp))
                Text("Scan")
            }
            OutlinedButton(
                onClick = { scope.launch { status = BootAnimOps.pathStatus(candidates) } },
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Refresh")
            }
        }

        candidates.forEach { path ->
            val st = status[path]
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { toggle(path) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = path in chosen, onCheckedChange = null)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(path, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
                    Text(
                        when {
                            st == null -> "Checking…"
                            st.mounted -> "Mounted (active)"
                            st.exists -> "Exists, not mounted"
                            else -> "Not present on this device"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (st?.mounted == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
