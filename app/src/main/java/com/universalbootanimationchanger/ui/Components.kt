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

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.universalbootanimationchanger.Settings
import com.universalbootanimationchanger.boot.BootAnimOps
import com.universalbootanimationchanger.boot.Library
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** A test (seconds = null, no timer) or soft reboot (seconds = length) of one library animation. */
data class RebootRequest(val file: File, val seconds: Int?)

@Composable
fun SectionCard(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

/** Starts the reboot in [scope], so it keeps running after the dialog that asked for it closes. */
fun launchReboot(scope: CoroutineScope, context: Context, settings: Settings, req: RebootRequest, notify: (String) -> Unit) {
    val paths = settings.selectedPaths.toList().sorted()
    if (paths.isEmpty()) {
        notify("Select paths in the Paths tab first.")
        return
    }
    settings.appliedFile = req.file.name
    req.seconds?.let { settings.setLengthFor(req.file.name, it) }
    scope.launch {
        val r = BootAnimOps.rebootWith(context, req.file, paths, req.seconds)
        if (!r.ok) notify("Failed: ${r.out.take(160)}")
    }
}

@Composable
fun RebootDialog(request: RebootRequest?, onDismiss: () -> Unit, onConfirm: (RebootRequest) -> Unit) {
    val req = request ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (req.seconds == null) "Test restart?" else "Soft reboot?") },
        text = {
            Text(
                if (req.seconds == null) {
                    "Restarts the Android framework now, without a timer. The app will close. service.sh is not changed."
                } else {
                    "Restarts the Android framework and plays ${Library.displayName(req.file)} for ${req.seconds} seconds. " +
                        "The app will close. service.sh is not changed."
                }
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(req) }) { Text("Continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Length of one animation, with Save, Test and Soft reboot. Used after import/create and from the
 * library. [scope] must belong to a screen that stays open (not to this dialog).
 */
@Composable
fun LengthDialog(file: File, settings: Settings, scope: CoroutineScope, notify: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(settings.lengthFor(file.name).toString()) }
    var pending by remember { mutableStateOf<RebootRequest?>(null) }
    val seconds = text.toIntOrNull()?.coerceIn(0, 600) ?: Settings.DEFAULT_SECONDS

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
        title = { Text("Animation length") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    Library.displayName(file),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) text = it },
                    label = { Text("Seconds (0 = no timer)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Save keeps this length for the animation. Test and soft reboot use it right away and do not change service.sh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pending = RebootRequest(file, null) }, modifier = Modifier.weight(1f)) {
                        Text("Test")
                    }
                    Button(onClick = { pending = RebootRequest(file, seconds) }, modifier = Modifier.weight(1f)) {
                        Text("Soft reboot")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                settings.setLengthFor(file.name, seconds)
                if (settings.serviceEnabled && settings.appliedFile == file.name) {
                    val paths = settings.selectedPaths.toList().sorted()
                    scope.launch {
                        val r = BootAnimOps.setServiceEnabled(context, true, paths, seconds)
                        notify(if (r.ok) "Length saved to service.sh." else "Saved, but service.sh failed: ${r.out.take(120)}")
                    }
                } else {
                    notify("Length saved.")
                }
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    RebootDialog(pending, onDismiss = { pending = null }) { req ->
        pending = null
        settings.setLengthFor(file.name, seconds)
        launchReboot(scope, context, settings, req, notify)
        onDismiss()
    }
}
