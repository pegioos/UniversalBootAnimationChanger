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

import android.net.Uri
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.universalbootanimationchanger.Settings
import com.universalbootanimationchanger.media.Mp4Converter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CreateScreen(settings: Settings, notify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("My animation") }
    var width by remember { mutableStateOf("1080") }
    var height by remember { mutableStateOf("2400") }
    var fps by remember { mutableStateOf("30") }
    var working by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var lengthFile by remember { mutableStateOf<java.io.File?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> videoUri = uri }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionCard("Source video", Icons.Rounded.Movie) {
            Text(
                videoUri?.lastPathSegment ?: "No video selected",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FilledTonalButton(onClick = { picker.launch("video/*") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.FileOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Choose MP4")
            }
        }

        SectionCard("Output", Icons.Rounded.Tune) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = width,
                    onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) width = it },
                    label = { Text("Width") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = height,
                    onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) height = it },
                    label = { Text("Height") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fps,
                    onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) fps = it },
                    label = { Text("FPS") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "Use your phone's resolution for width and height. The FPS sets the frame rate in desc.txt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = {
                val uri = videoUri
                val w = width.toIntOrNull()?.coerceIn(16, 4096)
                val h = height.toIntOrNull()?.coerceIn(16, 4096)
                val f = fps.toIntOrNull()?.coerceIn(1, 60)
                if (uri == null) {
                    notify("Choose an MP4 first.")
                } else if (w == null || h == null || f == null) {
                    notify("Check width, height and FPS.")
                } else {
                    working = true
                    status = "Extracting frames and packing the zip…"
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            Mp4Converter.convert(context, uri, name, w, h, f)
                        }
                        working = false
                        status = result.fold(
                            onSuccess = { "Saved ${it.name} to the library. Apply it from the Main menu." },
                            onFailure = { "Failed: ${it.message}" }
                        )
                        notify(if (result.isSuccess) "Boot animation created." else "Creation failed.")
                        result.getOrNull()?.let { lengthFile = it }
                    }
                }
            },
            enabled = videoUri != null && !working,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(20.dp)
        ) {
            if (working) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            }
            Spacer(Modifier.width(10.dp))
            Text(if (working) "Converting…" else "Create boot animation")
        }

        if (status.isNotEmpty()) {
            Text(status, style = MaterialTheme.typography.bodyMedium)
        }
    }

    lengthFile?.let { file ->
        LengthDialog(file, settings, scope, notify) { lengthFile = null }
    }
}
