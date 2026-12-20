package com.example.msa7.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.StudioStyle
import com.example.msa7.storage.MultiFormatAssetImporter
import com.example.msa7.ui.StudioDestination

@Composable
fun CreateHubScreen(
    arabicRtl: Boolean,
    projectCount: Int,
    onCreateProject: (String, String, StudioStyle, String, String) -> Unit,
    onOpenRandomCharacter: () -> Unit,
    onNavigate: (StudioDestination) -> Unit,
    onAddBackgroundAndImport: (BackgroundAsset, Uri) -> Unit,
    onImportAudio: (Uri) -> Unit,
    onCreateSceneQuick: () -> Unit,
    onImportMultiFormat: (Uri) -> Unit = {}
) {
    var showNewProjDialog by remember { mutableStateOf(false) }

    val imageImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val id = "bg_imp_${System.currentTimeMillis()}"
            onAddBackgroundAndImport(
                BackgroundAsset(id = id, name = "Imported Art ${System.currentTimeMillis() % 1000}", category = "Imported"),
                uri
            )
            onNavigate(StudioDestination.ASSETS)
        }
    }

    val audioImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportAudio(uri)
            onNavigate(StudioDestination.AUDIO)
        }
    }

    val multiFormatImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportMultiFormat(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (arabicRtl) "مركز الإنشاء" else "Create Hub",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    if (arabicRtl) "ابدأ شخصية عشوائية أو مشهداً أو خلفية أو صوتاً جديداً مباشرة."
                    else "Jump directly into any real creation workflow — zero placeholder actions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Featured Random Character Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                    .clickable { onOpenRandomCharacter() }
                    .testTag("create_random_char_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        Icons.Rounded.Casino,
                        contentDescription = "Random Character Generator",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (arabicRtl) "مولّد الشخصيات العشوائي" else "Random Character Generator",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Seedable generator with age stages, gender, head shapes, outfits, patterns & feature locks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CreateShortcutCard(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "New Project",
                    subtitle = "$projectCount saved",
                    accent = Color(0xFF22D3EE),
                    modifier = Modifier.weight(1f).testTag("create_project_card")
                ) { showNewProjDialog = true }
                CreateShortcutCard(
                    icon = Icons.Rounded.MovieCreation,
                    title = "New Scene",
                    subtitle = "Add to stage",
                    accent = Color(0xFFFF9F43),
                    modifier = Modifier.weight(1f).testTag("create_scene_card")
                ) { onCreateSceneQuick() }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CreateShortcutCard(
                    icon = Icons.Rounded.PersonAdd,
                    title = "Character",
                    subtitle = "Manual rig builder",
                    accent = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(StudioDestination.CHARACTERS) }
                CreateShortcutCard(
                    icon = Icons.Rounded.Wallpaper,
                    title = "Background",
                    subtitle = "Incl. Green Screen",
                    accent = Color(0xFF00B140),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(StudioDestination.ASSETS) }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CreateShortcutCard(
                    icon = Icons.Rounded.Face,
                    title = "Expression",
                    subtitle = "Asymmetric rig",
                    accent = Color(0xFFF43F5E),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(StudioDestination.ASSETS) }
                CreateShortcutCard(
                    icon = Icons.Rounded.DirectionsRun,
                    title = "Action",
                    subtitle = "Custom motion",
                    accent = Color(0xFFA855F7),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(StudioDestination.ASSETS) }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CreateShortcutCard(
                    icon = Icons.Rounded.Inventory2,
                    title = "Props",
                    subtitle = "Stage objects",
                    accent = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(StudioDestination.ASSETS) }
                CreateShortcutCard(
                    icon = Icons.Rounded.Layers,
                    title = "Export Lab",
                    subtitle = "MP4, WAV, PNG",
                    accent = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(StudioDestination.EXPORT) }
            }
        }

        item {
            Text("Persistent Imports", style = MaterialTheme.typography.titleMedium)
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CreateShortcutCard(
                    icon = Icons.Rounded.Image,
                    title = "Import Image",
                    subtitle = "PNG/JPG/WebP saved",
                    accent = Color(0xFF14B8A6),
                    modifier = Modifier.weight(1f).testTag("create_import_image_card")
                ) {
                    imageImporter.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                CreateShortcutCard(
                    icon = Icons.Rounded.AudioFile,
                    title = "Import Audio",
                    subtitle = "MP3/WAV/M4A/OGG",
                    accent = Color(0xFFEC4899),
                    modifier = Modifier.weight(1f).testTag("create_import_audio_card")
                ) {
                    audioImporter.launch(arrayOf("audio/*"))
                }
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(16.dp))
                    .clickable { multiFormatImporter.launch(MultiFormatAssetImporter.SUPPORTED_MIME_TYPES) }
                    .testTag("create_import_any_format_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.FileUpload,
                        contentDescription = "Import Any Format",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (arabicRtl) "استيراد أي صيغة ملف" else "Import Any Format (All-in-One)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "PNG • JPG • WebP • BMP • GIF • SVG • JSON • WAV • MP3 • M4A • OGG • FLAC • TXT/Fountain",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }

    if (showNewProjDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewProjDialog = false },
            title = { Text("Create Animation Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Project Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Short Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateProject(title.ifBlank { "New Series" }, desc, StudioStyle.CARTOON_2D, "Series", "bg_living_room")
                    showNewProjDialog = false
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Create")
                }
            },
            dismissButton = { TextButton(onClick = { showNewProjDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CreateShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(106.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
