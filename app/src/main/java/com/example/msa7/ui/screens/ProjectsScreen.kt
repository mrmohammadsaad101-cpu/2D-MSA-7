package com.example.msa7.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.msa7.core.ProjectModel
import com.example.msa7.core.SceneModel
import com.example.msa7.core.ScriptProcessMode
import com.example.msa7.core.StudioStyle
import com.example.msa7.ui.AiTaskState
import com.example.msa7.ui.components.AiStatusBanner

@Composable
fun ProjectsScreen(
    projects: List<ProjectModel>,
    scenes: List<SceneModel>,
    aiState: AiTaskState,
    onDismissAi: () -> Unit,
    onCreateProject: (String, String, StudioStyle, String, String) -> Unit,
    onRenameProject: (ProjectModel, String) -> Unit,
    onDuplicateProject: (ProjectModel) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenScene: (SceneModel) -> Unit,
    onAddScene: (String, String) -> Unit,
    onSaveScreenplay: (ProjectModel, String) -> Unit,
    onAssembleScriptScene: (String, String, String) -> Unit,
    onAiAnalyzeScript: (String, ScriptProcessMode, (String) -> Unit) -> Unit,
    onExportArchiveJson: (ProjectModel) -> String,
    onImportArchiveJson: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("All") }
    var sortMode by remember { mutableStateOf("Recent") }
    var showNewDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<ProjectModel?>(null) }
    var scriptProject by remember { mutableStateOf<ProjectModel?>(null) }
    var archiveJson by remember { mutableStateOf<String?>(null) }

    val folders = remember(projects) { listOf("All") + projects.map { it.folder }.distinct().sorted() }
    val filtered = remember(projects, search, folder, sortMode) {
        val base = projects.filter { p ->
            (folder == "All" || p.folder == folder) &&
                (search.isBlank() || p.title.contains(search, true) || p.description.contains(search, true))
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Projects & Screenplays", style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showNewDialog = true },
                        modifier = Modifier.weight(1f).testTag("projects_new_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Series")
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.weight(1f).testTag("projects_import_json_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import JSON")
                    }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search projects, folders, descriptions…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(folders) { f ->
                        FilterChip(
                            selected = folder == f,
                            onClick = { folder = f },
                            label = { Text(f) },
                            leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Recent", "Title", "FPS")) { sm ->
                        FilterChip(
                            selected = sortMode == sm,
                            onClick = { sortMode = sm },
                            label = { Text("Sort: $sm") }
                        )
                    }
                }
                AiStatusBanner(state = aiState, onDismiss = onDismissAi)
            }
        }

        items(filtered, key = { it.id }) { proj ->
            val projScenes = remember(scenes, proj.id) { scenes.filter { it.projectId == proj.id }.sortedBy { it.sceneNumber } }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${proj.folder} • ${proj.style.label} • ${proj.fps} FPS • ${projScenes.size} scene(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = { renaming = proj }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename Project")
                        }
                        IconButton(onClick = { onDuplicateProject(proj) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate Project")
                        }
                        IconButton(onClick = { onDeleteProject(proj.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Project", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (proj.description.isNotBlank()) {
                        Text(proj.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(projScenes, key = { it.id }) { sc ->
                            FilterChip(
                                selected = false,
                                onClick = { onOpenScene(sc) },
                                label = { Text("#${sc.sceneNumber} ${sc.title}") },
                                leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onAddScene(proj.id, "Scene ${projScenes.size + 1}") },
                                label = { Text("+ Scene") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { scriptProject = proj }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Script")
                        }
                        OutlinedButton(onClick = { archiveJson = onExportArchiveJson(proj) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export JSON")
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        var title by remember { mutableStateOf("") }
        var folderName by remember { mutableStateOf("Series") }
        var desc by remember { mutableStateOf("") }
        var style by remember { mutableStateOf(StudioStyle.CARTOON_2D) }
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("New Animation Series") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Synopsis") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StudioStyle.entries) { st ->
                            FilterChip(selected = style == st, onClick = { style = st }, label = { Text(st.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateProject(title.ifBlank { "Untitled Series" }, desc, style, folderName, "bg_living_room")
                    showNewDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewDialog = false }) { Text("Cancel") } }
        )
    }

    renaming?.let { proj ->
        var txt by remember(proj.id) { mutableStateOf(proj.title) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename Project") },
            text = { OutlinedTextField(value = txt, onValueChange = { txt = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(enabled = txt.isNotBlank(), onClick = { onRenameProject(proj, txt); renaming = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }

    if (showImportDialog) {
        var json by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Project Archive JSON") },
            text = {
                OutlinedTextField(value = json, onValueChange = { json = it }, placeholder = { Text("Paste exported MSA 7 JSON…") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(enabled = json.isNotBlank(), onClick = { onImportArchiveJson(json); showImportDialog = false }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } }
        )
    }

    archiveJson?.let { raw ->
        val cb = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { archiveJson = null },
            title = { Text("Project Archive JSON") },
            text = { OutlinedTextField(value = raw, onValueChange = {}, readOnly = true, minLines = 6, maxLines = 10, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = { cb.setText(AnnotatedString(raw)); archiveJson = null }) { Text("Copy & Close") }
            },
            dismissButton = { TextButton(onClick = { archiveJson = null }) { Text("Close") } }
        )
    }

    scriptProject?.let { proj ->
        val context = LocalContext.current
        var scriptText by remember(proj.id) { mutableStateOf(proj.screenplay) }
        var mode by remember { mutableStateOf(ScriptProcessMode.PRESERVE) }
        val txtImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()?.let { scriptText = it }
            }
        }
        AlertDialog(
            onDismissRequest = { scriptProject = null },
            title = { Text("Screenplay • ${proj.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { txtImporter.launch(arrayOf("text/plain")) }) {
                            Text("Import .TXT")
                        }
                        OutlinedButton(
                            enabled = scriptText.isNotBlank(),
                            onClick = {
                                onAssembleScriptScene(proj.id, "Script Scene", scriptText)
                                scriptProject = null
                            }
                        ) { Text("Assemble Scene") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ScriptProcessMode.entries) { m ->
                            FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                        }
                    }
                    OutlinedTextField(value = scriptText, onValueChange = { scriptText = it }, minLines = 6, maxLines = 10, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(enabled = scriptText.isNotBlank(), onClick = { onAiAnalyzeScript(scriptText, mode) { res -> scriptText = res } }) {
                        Text("AI Process (${mode.label})")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onSaveScreenplay(proj, scriptText); scriptProject = null }) { Text("Save Script") }
            },
            dismissButton = { TextButton(onClick = { scriptProject = null }) { Text("Close") } }
        )
    }
}
