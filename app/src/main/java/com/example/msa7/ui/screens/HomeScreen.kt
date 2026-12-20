package com.example.msa7.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.msa7.core.ProjectModel
import com.example.msa7.core.SceneModel
import com.example.msa7.core.ScriptProcessMode
import com.example.msa7.core.StudioStyle
import com.example.msa7.storage.StudioSettings
import com.example.msa7.ui.AiTaskState
import com.example.msa7.ui.StudioDestination
import com.example.msa7.ui.components.AiStatusBanner

@Composable
fun HomeScreen(
    projects: List<ProjectModel>,
    scenes: List<SceneModel>,
    characterCount: Int,
    expressionCount: Int,
    actionCount: Int,
    backgroundCount: Int,
    exportCount: Int,
    settings: StudioSettings,
    aiState: AiTaskState,
    onDismissAi: () -> Unit,
    onCreateProject: (title: String, desc: String, style: StudioStyle, folder: String, bgId: String) -> Unit,
    onDuplicateProject: (ProjectModel) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenScene: (SceneModel) -> Unit,
    onAddScene: (String, String) -> Unit,
    onSaveScreenplay: (ProjectModel, String) -> Unit,
    onAssembleScriptScene: (String, String, String) -> Unit = { _, _, _ -> },
    onAiAnalyzeScript: (String, ScriptProcessMode, (String) -> Unit) -> Unit,
    onExportArchiveJson: (ProjectModel) -> String,
    onRenameProject: (ProjectModel, String) -> Unit = { _, _ -> },
    onImportArchiveJson: (String) -> Unit = {},
    onNavigate: (StudioDestination) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleArabic: (Boolean) -> Unit,
    onToggleAutosave: (Boolean) -> Unit,
    onSetAiModel: (String) -> Unit,
    onSetDefaultFps: (Int) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var sortMode by remember { mutableStateOf("Recent") }
    var showNewDialog by remember { mutableStateOf(false) }
    var showImportArchiveDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var scriptProject by remember { mutableStateOf<ProjectModel?>(null) }
    var renamingProject by remember { mutableStateOf<ProjectModel?>(null) }
    var archivePreview by remember { mutableStateOf<String?>(null) }

    val folders = remember(projects) { listOf("All") + projects.map { it.folder }.distinct().sorted() }
    val filtered = remember(projects, searchQuery, selectedFolder, sortMode) {
        val base = projects.filter { p ->
            (selectedFolder == "All" || p.folder == selectedFolder) &&
                (searchQuery.isBlank() || p.title.contains(searchQuery, true) || p.description.contains(searchQuery, true))
        }
        when (sortMode) {
            "Title" -> base.sortedBy { it.title.lowercase() }
            "FPS" -> base.sortedByDescending { it.fps }
            else -> base.sortedByDescending { it.updatedAt }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (settings.arabicRtl) "2D MSA 7 • استوديو التحريك" else "2D MSA 7",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (settings.arabicRtl) "تحريك كرتون ثنائي الأبعاد بالهيكل والإطارات" else "2D Cartoon Animation Studio • Local-First",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = { showHelpDialog = true }, modifier = Modifier.testTag("help_button")) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = "Studio Guide")
                    }
                    IconButton(onClick = { showSettingsDialog = true }, modifier = Modifier.testTag("settings_button")) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            }
        }

        // Studio Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero_banner_1797783827192),
                    contentDescription = "2D MSA 7 animation studio stage",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC0E1117), Color(0xEE0E1117))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = if (settings.arabicRtl) "حرّك مسلسلك الكرتوني بنفسك أو بمساعدة المخرج الذكي" else "Direct real 2D rigs, keyframes & hand-drawn cels",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showNewDialog = true },
                            modifier = Modifier.testTag("create_project_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (settings.arabicRtl) "مشروع جديد" else "New Series")
                        }
                        OutlinedButton(
                            onClick = { onNavigate(StudioDestination.STUDIO) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.testTag("open_studio_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (settings.arabicRtl) "فتح الاستوديو" else "Open Stage")
                        }
                    }
                }
            }
        }

        // Real Library Metrics Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    StudioMetricTile(Icons.Rounded.Group, "$characterCount", "Characters", MaterialTheme.colorScheme.secondary) {
                        onNavigate(StudioDestination.CHARACTERS)
                    }
                }
                item {
                    StudioMetricTile(Icons.Rounded.Face, "$expressionCount", "Expressions", MaterialTheme.colorScheme.primary) {
                        onNavigate(StudioDestination.ASSETS)
                    }
                }
                item {
                    StudioMetricTile(Icons.Rounded.DirectionsRun, "$actionCount", "Actions", Color(0xFF10B981)) {
                        onNavigate(StudioDestination.ASSETS)
                    }
                }
                item {
                    StudioMetricTile(Icons.Rounded.Movie, "$backgroundCount", "Backgrounds", MaterialTheme.colorScheme.tertiary) {
                        onNavigate(StudioDestination.ASSETS)
                    }
                }
                item {
                    StudioMetricTile(Icons.Rounded.VideoLibrary, "$exportCount", "Exports", Color(0xFFF43F5E)) {
                        onNavigate(StudioDestination.EXPORT)
                    }
                }
            }
        }

        // Search & Folders
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search projects, series, descriptions…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("project_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(folders) { folder ->
                        FilterChip(
                            selected = folder == selectedFolder,
                            onClick = { selectedFolder = folder },
                            label = { Text(folder) },
                            leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Sort:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf("Recent", "Title", "FPS").forEach { sm ->
                        FilterChip(selected = sortMode == sm, onClick = { sortMode = sm }, label = { Text(sm) })
                    }
                }
            }
        }

        // Projects List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Projects (${filtered.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = { showImportArchiveDialog = true }) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import JSON")
                }
            }
        }

        items(filtered, key = { it.id }) { proj ->
            val projScenes = scenes.filter { it.projectId == proj.id }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .testTag("project_card_${proj.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${proj.style.label} • ${proj.fps} FPS • ${proj.aspectRatio.label} • ${proj.folder}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (proj.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(proj.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                        Row {
                            IconButton(onClick = { renamingProject = proj }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename Project")
                            }
                            IconButton(onClick = { scriptProject = proj }) {
                                Icon(Icons.Rounded.Description, contentDescription = "Script Studio")
                            }
                            IconButton(onClick = { archivePreview = onExportArchiveJson(proj) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Export JSON Archive")
                            }
                            IconButton(onClick = { onDuplicateProject(proj) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate Project")
                            }
                            IconButton(onClick = { onDeleteProject(proj.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Project", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    // Scene pills inside series
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(projScenes, key = { it.id }) { sc ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                    .clickable { onOpenScene(sc) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("E${sc.episodeNumber}S${sc.sceneNumber}: ${sc.title}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        item {
                            OutlinedButton(onClick = { onAddScene(proj.id, "Scene ${projScenes.size + 1}") }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Scene")
                            }
                        }
                    }
                }
            }
        }
    }

    // Create Project Dialog
    if (showNewDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var folder by remember { mutableStateOf("Main Series") }
        var style by remember { mutableStateOf(StudioStyle.CARTOON_2D) }
        var bgId by remember { mutableStateOf("bg_living_room") }
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("Create New Animated Series") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Series Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Premise / Notes") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = folder, onValueChange = { folder = it }, label = { Text("Folder") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StudioStyle.entries) { st ->
                            FilterChip(selected = style == st, onClick = { style = st }, label = { Text(st.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateProject(title, desc, style, folder, bgId)
                    showNewDialog = false
                }) { Text("Create & Open") }
            },
            dismissButton = { TextButton(onClick = { showNewDialog = false }) { Text("Cancel") } }
        )
    }

    // Rename Project Dialog
    renamingProject?.let { proj ->
        var newTitle by remember(proj.id) { mutableStateOf(proj.title) }
        AlertDialog(
            onDismissRequest = { renamingProject = null },
            title = { Text("Rename Series") },
            text = {
                OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(enabled = newTitle.isNotBlank(), onClick = {
                    onRenameProject(proj, newTitle)
                    renamingProject = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renamingProject = null }) { Text("Cancel") } }
        )
    }

    // Import Editable JSON Archive Dialog
    if (showImportArchiveDialog) {
        var jsonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportArchiveDialog = false },
            title = { Text("Import Project Archive (JSON)") },
            text = {
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    placeholder = { Text("Paste 2D_MSA_7_ARCHIVE JSON here…") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(enabled = jsonText.isNotBlank(), onClick = {
                    onImportArchiveJson(jsonText)
                    showImportArchiveDialog = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImportArchiveDialog = false }) { Text("Cancel") } }
        )
    }

    // Script Studio Dialog (Modes A / B / C with real Gemini AI + TXT File Import!)
    scriptProject?.let { proj ->
        val ctx = LocalContext.current
        var text by remember(proj.id) { mutableStateOf(proj.screenplay) }
        var mode by remember { mutableStateOf(ScriptProcessMode.IMPROVE) }
        val txtPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()?.let { content ->
                    if (content.isNotBlank()) text = content.take(8000)
                }
            }
        }
        AlertDialog(
            onDismissRequest = { scriptProject = null },
            title = { Text("Script Studio — ${proj.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AiStatusBanner(state = aiState, onDismiss = onDismissAi)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ScriptProcessMode.entries) { m ->
                            FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                        }
                    }
                    OutlinedButton(onClick = { txtPicker.launch(arrayOf("text/plain")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Script (.TXT)")
                    }
                    Text(mode.description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onAiAnalyzeScript(text, mode) { result -> text = result } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analyze with AI (${mode.label})")
                    }
                    OutlinedButton(
                        enabled = text.isNotBlank(),
                        onClick = {
                            onSaveScreenplay(proj, text)
                            onAssembleScriptScene(proj.id, "Script Scene", text)
                            scriptProject = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Assemble Into New Scene (Offline)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onSaveScreenplay(proj, text); scriptProject = null }) { Text("Save Script") }
            },
            dismissButton = { TextButton(onClick = { scriptProject = null }) { Text("Close") } }
        )
    }

    // Project JSON Archive Preview Dialog
    archivePreview?.let { json ->
        val clipboard = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { archivePreview = null },
            title = { Text("Editable Project Archive (JSON)") },
            text = {
                OutlinedTextField(value = json, onValueChange = {}, readOnly = true, minLines = 6, maxLines = 10, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(json))
                    archivePreview = null
                }) { Text("Copy Archive") }
            },
            dismissButton = { TextButton(onClick = { archivePreview = null }) { Text("Close") } }
        )
    }

    // Settings Dialog (Dark/Light, Arabic RTL, AI Model, FPS, Autosave)
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Studio Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dark Studio Theme")
                        Switch(checked = settings.darkMode, onCheckedChange = onToggleDarkMode)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Arabic Language (RTL)")
                        Switch(checked = settings.arabicRtl, onCheckedChange = onToggleArabic)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Local Autosave")
                        Switch(checked = settings.autosaveEnabled, onCheckedChange = onToggleAutosave)
                    }
                    Text("Default Frame Rate", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(12, 24, 25, 30, 60)) { fps ->
                            FilterChip(selected = settings.defaultFps == fps, onClick = { onSetDefaultFps(fps) }, label = { Text("$fps FPS") })
                        }
                    }
                    Text("Configurable Gemini Model", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.5-flash-lite")) { model ->
                            FilterChip(selected = settings.aiModelName == model, onClick = { onSetAiModel(model) }, label = { Text(model) })
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showSettingsDialog = false }) { Text("Done") } }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("2D MSA 7 Quick Guide") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Cast: Design unlimited original cartoon characters manually, import PNG/JPEG via Photo Picker, or describe them to AI.")
                    Text("2. Library: Explore $expressionCount asymmetrical facial expressions and $actionCount procedural skeletal actions — customize and save your own.")
                    Text("3. Studio: Combine skeletal motion, FK/IK bone handles, hybrid frame-by-frame drawings with onion skinning, voice lip-sync, camera framing, and VFX.")
                    Text("4. AI Director: Generates structured, fully editable timeline clips referencing your existing characters & library — zero AI video generation.")
                    Text("5. Export: Renders genuine H.264 MP4 videos locally via Android MediaCodec + MediaMuxer.")
                }
            },
            confirmButton = { Button(onClick = { showHelpDialog = false }) { Text("Got It") } }
        )
    }
}

@Composable
private fun StudioMetricTile(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .width(114.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
