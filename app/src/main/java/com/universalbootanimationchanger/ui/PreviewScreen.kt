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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.universalbootanimationchanger.boot.Library
import com.universalbootanimationchanger.media.BootAnimReader
import com.universalbootanimationchanger.media.BootPreview
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PreviewScreen() {
    val context = LocalContext.current
    val files = remember { Library.list(context) }

    var selected by remember { mutableStateOf<File?>(files.firstOrNull()) }
    var preview by remember { mutableStateOf<BootPreview?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var frameIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(selected) {
        val file = selected ?: return@LaunchedEffect
        loading = true
        error = null
        preview = null
        val result = withContext(Dispatchers.IO) {
            BootAnimReader.readDesc(file)?.let { BootAnimReader.loadPreview(file, it) }
        }
        preview = result
        if (result == null) error = "This animation could not be decoded."
        loading = false
    }

    // Plays the sequence at the animation's fps. This is a preview; the device uses desc.txt timing.
    LaunchedEffect(preview) {
        val p = preview ?: return@LaunchedEffect
        var i = 0
        while (true) {
            frameIndex = p.sequence[i]
            i = (i + 1) % p.sequence.size
            delay(1000L / p.fps)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (files.isEmpty()) {
            SectionCard("Preview", Icons.Rounded.PlayCircle) {
                Text("Nothing to preview yet. Create or import a boot animation first.")
            }
            return@Column
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(files) { file ->
                FilterChip(
                    selected = selected == file,
                    onClick = { selected = file },
                    label = { Text(Library.displayName(file)) }
                )
            }
        }

        val p = preview
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (p != null) {
                Image(
                    bitmap = p.frames[frameIndex.coerceIn(0, p.frames.lastIndex)],
                    contentDescription = "Boot animation preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().aspectRatio(p.aspect)
                )
            } else {
                Text(
                    when {
                        loading -> "Decoding frames…"
                        error != null -> error!!
                        else -> "Select an animation"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(32.dp)
                )
            }
        }

        if (p != null) {
            Text(
                "${p.frames.size} frames · ${p.fps} fps. Preview timing is approximate; the device uses desc.txt and service.sh.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
