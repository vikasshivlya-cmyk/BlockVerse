package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GraphicsQuality
import com.example.game.SettingsState
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalVibeTheme

@Composable
fun SettingsScreen(
    settings: SettingsState,
    onUpdateSettings: ((SettingsState) -> SettingsState) -> Unit,
    onReplayTutorial: () -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val theme = LocalVibeTheme.current
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = theme.onSurface)
                }
                Spacer(Modifier.width(4.dp))
                Text("Settings", style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp), color = Color.White)
            }
        }

        // Audio
        item {
            GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Audio", style = MaterialTheme.typography.titleLarge, color = theme.onSurface)
                    ToggleRow("Mute All Audio", settings.isMuted) { v ->
                        onUpdateSettings { it.copy(isMuted = v) }
                    }
                    Text("SFX Volume (${(settings.sfxVolume * 100).toInt()}%)", fontSize = 13.sp, color = theme.onSurfaceMuted)
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
                    )
                    Text("Music Volume (${(settings.musicVolume * 100).toInt()}%)", fontSize = 13.sp, color = theme.onSurfaceMuted)
                    Slider(
                        value = settings.musicVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                    )
                }
            }
        }

        // Gameplay & Graphics
        item {
            GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gameplay & Graphics", style = MaterialTheme.typography.titleLarge, color = theme.onSurface)
                    ToggleRow("Haptic Vibration", settings.hapticsEnabled) { v ->
                        onUpdateSettings { it.copy(hapticsEnabled = v) }
                    }
                    Text("Particle Graphics Quality", fontSize = 13.sp, color = theme.onSurfaceMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = settings.graphicsQuality == q,
                                onClick = { onUpdateSettings { it.copy(graphicsQuality = q) } },
                                label = { Text(q.label) }
                            )
                        }
                    }
                }
            }
        }

        // Accessibility
        item {
            GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Accessibility", style = MaterialTheme.typography.titleLarge, color = theme.onSurface)
                    ToggleRow("Colorblind Patterns", settings.colorblindMode) { v ->
                        onUpdateSettings { it.copy(colorblindMode = v) }
                    }
                    ToggleRow("High Contrast Mode", settings.highContrastMode) { v ->
                        onUpdateSettings { it.copy(highContrastMode = v) }
                    }
                    ToggleRow("Reduced Motion", settings.reducedMotionMode) { v ->
                        onUpdateSettings { it.copy(reducedMotionMode = v) }
                    }
                    Text("Language: ${settings.languageLabel} (Device locale ready)", fontSize = 12.sp, color = theme.onSurfaceMuted)
                }
            }
        }

        // Help & Data
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onReplayTutorial,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Tutorial") }
                Button(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D6D), contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Reset Data", fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = theme.surfaceElevated,
            title = { Text("Reset Progress?", color = theme.onSurface) },
            text = { Text("This clears local scores, unlocked themes, and inventory on this device.", color = theme.onSurfaceMuted) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D6D)),
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val theme = LocalVibeTheme.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = theme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
