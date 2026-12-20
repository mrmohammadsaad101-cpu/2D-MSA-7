package com.example.msa7.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.msa7.core.AiDirectorMode
import com.example.msa7.storage.StudioSettings

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    projectCount: Int,
    sceneCount: Int,
    characterCount: Int,
    aiConnectivityStatus: String?,
    diagnosticLog: List<String>,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleArabic: (Boolean) -> Unit,
    onToggleAutosave: (Boolean) -> Unit,
    onToggleLowMemory: (Boolean) -> Unit,
    onSetDefaultFps: (Int) -> Unit,
    onSetAiModel: (String) -> Unit,
    onSetAiMode: (AiDirectorMode) -> Unit,
    onTestAiConnectivity: () -> Unit,
    onGetStorageBytes: () -> Triple<Long, Long, Long>,
    onClearCache: () -> Unit
) {
    var storage by remember { mutableStateOf(Triple(0L, 0L, 0L)) }
    LaunchedEffect(Unit) { storage = onGetStorageBytes() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Settings & AI Configuration", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Manage language, animation defaults, performance, storage diagnostics, and AI Director mode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // General
        item {
            SettingsCard("General & Language") {
                SettingSwitchRow("Dark Studio Theme", settings.darkMode, onToggleDarkMode)
                SettingSwitchRow("Arabic RTL Layout (العربية)", settings.arabicRtl, onToggleArabic)
            }
        }

        // Animation & Performance
        item {
            SettingsCard("Animation & Performance") {
                Text("Default Frame Rate", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(12, 24, 25, 30, 60)) { fps ->
                        FilterChip(selected = settings.defaultFps == fps, onClick = { onSetDefaultFps(fps) }, label = { Text("$fps FPS") })
                    }
                }
                SettingSwitchRow("Autosave Scene Changes", settings.autosaveEnabled, onToggleAutosave)
                SettingSwitchRow("Low-Memory Preview Mode", settings.lowMemoryPreview, onToggleLowMemory)
            }
        }

        // AI Configuration & Connectivity Test
        item {
            SettingsCard("AI Configuration (Firebase AI Logic)") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Managed Gemini Backend • No client API key required", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Text(
                    "Manual animation, rigging, character generation, audio recording, and MP4/PNG export work 100% offline. AI features route securely through Firebase AI Logic.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Preferred AI Model", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.5-flash-lite")) { model ->
                        FilterChip(selected = settings.aiModelName == model, onClick = { onSetAiModel(model) }, label = { Text(model) })
                    }
                }
                Text("AI Behavior Mode", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AiDirectorMode.entries) { mode ->
                        FilterChip(selected = settings.aiDirectorMode == mode, onClick = { onSetAiMode(mode) }, label = { Text(mode.label) })
                    }
                }
                Button(
                    onClick = onTestAiConnectivity,
                    modifier = Modifier.fillMaxWidth().testTag("test_ai_connectivity_button")
                ) {
                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Test AI Connectivity")
                }
                if (!aiConnectivityStatus.isNullOrBlank()) {
                    Text(
                        aiConnectivityStatus,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (aiConnectivityStatus.startsWith("OK")) Color(0xFF34D399) else if (aiConnectivityStatus.startsWith("Failed")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Storage & Cache
        item {
            SettingsCard("Storage & Diagnostics") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Projects: $projectCount • Scenes: $sceneCount • Cast: $characterCount", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "Imported Assets: ${storage.first / 1024} KB • Audio Clips: ${storage.second / 1024} KB • Temp Cache: ${storage.third / 1024} KB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        onClearCache()
                        storage = onGetStorageBytes()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("clear_cache_button")
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Temporary Cache")
                }
            }
        }

        // Diagnostic Log
        item {
            SettingsCard("Recent Diagnostic Log") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("${diagnosticLog.size} event(s)", style = MaterialTheme.typography.labelMedium)
                }
                if (diagnosticLog.isEmpty()) {
                    Text("No diagnostic events recorded in this session.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    diagnosticLog.take(12).forEach { line ->
                        Text(line, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            SettingsCard("About & Privacy") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("2D MSA 7 Cartoon Animation Studio", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    "Local-first Room database + disk-backed PNG/JPG/WebP assets + real H.264/AAC MP4 & alpha PNG sequence exporter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
