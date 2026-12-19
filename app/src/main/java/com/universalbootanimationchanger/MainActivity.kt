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

package com.universalbootanimationchanger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.universalbootanimationchanger.ui.CreateScreen
import com.universalbootanimationchanger.ui.HomeScreen
import com.universalbootanimationchanger.ui.ImportScreen
import com.universalbootanimationchanger.ui.PathsScreen
import com.universalbootanimationchanger.ui.PreviewScreen
import com.universalbootanimationchanger.ui.SettingsScreen
import com.universalbootanimationchanger.ui.UbacTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = Settings(this)
        setContent {
            var mode by remember { mutableStateOf(settings.themeMode) }
            UbacTheme(mode) {
                AppRoot(
                    settings = settings,
                    themeMode = mode,
                    onThemeChange = {
                        settings.themeMode = it
                        mode = it
                    }
                )
            }
        }
    }
}

/** One destination per option, in the order of the navigation bar. */
enum class Dest(val label: String, val icon: ImageVector) {
    MAIN("Main menu", Icons.Rounded.Home),
    CREATE("Create from MP4", Icons.Rounded.Movie),
    PREVIEW("Preview", Icons.Rounded.PlayCircle),
    PATHS("Paths", Icons.Rounded.FolderOpen),
    IMPORT("Import zip", Icons.Rounded.FileUpload)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(settings: Settings, themeMode: String, onThemeChange: (String) -> Unit) {
    var dest by rememberSaveable { mutableStateOf(Dest.MAIN) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notify: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }

    // Back closes Settings first, like a normal screen.
    BackHandler(enabled = showSettings) { showSettings = false }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (showSettings) "Settings" else dest.label, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (showSettings) {
                        IconButton(onClick = { showSettings = false }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (!showSettings) {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!showSettings) {
                NavigationBar {
                    Dest.entries.forEach { d ->
                        NavigationBarItem(
                            selected = dest == d,
                            onClick = { dest = d },
                            icon = { Icon(d.icon, contentDescription = d.label) },
                            label = { Text(d.label, maxLines = 1) }
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (showSettings) {
                SettingsScreen(themeMode = themeMode, onThemeChange = onThemeChange)
            } else {
                // Slides and fades between options. Moving right to left goes forward, the reverse goes back.
                AnimatedContent(
                    targetState = dest,
                    transitionSpec = {
                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (slideInHorizontally(tween(320)) { it * direction / 5 } + fadeIn(tween(320)))
                            .togetherWith(slideOutHorizontally(tween(320)) { -it * direction / 5 } + fadeOut(tween(160)))
                    },
                    label = "tab_switch"
                ) { target ->
                    when (target) {
                        Dest.MAIN -> HomeScreen(settings, notify) { dest = Dest.PATHS }
                        Dest.CREATE -> CreateScreen(settings, notify)
                        Dest.PREVIEW -> PreviewScreen()
                        Dest.PATHS -> PathsScreen(settings, notify)
                        Dest.IMPORT -> ImportScreen(settings, notify)
                    }
                }
            }
        }
    }
}
