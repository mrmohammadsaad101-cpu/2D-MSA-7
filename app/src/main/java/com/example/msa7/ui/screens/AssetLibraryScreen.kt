package com.example.msa7.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.msa7.actions.ActionLibrary
import com.example.msa7.core.ActionCategory
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BonePose
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.ExpressionCategory
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.PropKind
import com.example.msa7.core.VisemeShape
import com.example.msa7.expressions.ExpressionLibrary
import com.example.msa7.storage.MultiFormatAssetImporter
import com.example.msa7.ui.AiTaskState
import com.example.msa7.ui.components.AiStatusBanner
import com.example.msa7.ui.components.CharacterPreviewSurface
import com.example.msa7.ui.components.LabeledSlider
import kotlinx.coroutines.delay

@Composable
fun AssetLibraryScreen(
    characters: List<CharacterModel>,
    expressions: List<FacialExpressionPreset>,
    actions: List<ActionPreset>,
    backgrounds: List<BackgroundAsset>,
    bgBitmaps: Map<String, Bitmap>,
    aiState: AiTaskState,
    onDismissAi: () -> Unit,
    onSaveCustomExpression: (FacialExpressionPreset) -> Unit,
    onSaveCustomAction: (ActionPreset) -> Unit,
    onAiGenerateExpression: (String, (FacialExpressionPreset) -> Unit) -> Unit,
    onApplyExpressionToScene: (String) -> Unit,
    onApplyActionToScene: (String, String) -> Unit,
    onSelectBackgroundForScene: (String) -> Unit,
    onAddBackground: (BackgroundAsset, Uri?) -> Unit,
    onAddPropToScene: (PropKind) -> Unit,
    favoriteExpressionIds: Set<String> = emptySet(),
    favoriteActionIds: Set<String> = emptySet(),
    onToggleExpressionFav: (String) -> Unit = {},
    onToggleActionFav: (String) -> Unit = {},
    onDeleteCustomExpression: (String) -> Unit = {},
    onDeleteCustomAction: (String) -> Unit = {},
    onDeleteBackground: (String) -> Unit = {},
    onImportMultiFormat: (Uri) -> Unit = {}
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val previewChar = characters.firstOrNull() ?: CharacterModel(name = "Demo")
    val anyFormatLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportMultiFormat(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(
                selected = tabIndex == 0, onClick = { tabIndex = 0 },
                text = { Text("Expressions (${expressions.size})") },
                icon = { Icon(Icons.Rounded.Face, contentDescription = null) },
                modifier = Modifier.testTag("tab_expressions")
            )
            Tab(
                selected = tabIndex == 1, onClick = { tabIndex = 1 },
                text = { Text("Actions (${actions.size})") },
                icon = { Icon(Icons.Rounded.DirectionsRun, contentDescription = null) },
                modifier = Modifier.testTag("tab_actions")
            )
            Tab(
                selected = tabIndex == 2, onClick = { tabIndex = 2 },
                text = { Text("BGs & Props") },
                icon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                modifier = Modifier.testTag("tab_backgrounds")
            )
        }

        // Universal Multi-Format Import Banner
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Import Any Format", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "PNG, JPG, WebP, BMP, GIF, SVG, JSON, WAV, MP3, M4A, OGG, FLAC, TXT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { anyFormatLauncher.launch(MultiFormatAssetImporter.SUPPORTED_MIME_TYPES) },
                    modifier = Modifier.testTag("asset_import_any_format_button")
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import")
                }
            }
        }

        AiStatusBanner(state = aiState, onDismiss = onDismissAi, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))

        when (tabIndex) {
            0 -> ExpressionsTab(
                previewChar = previewChar,
                expressions = expressions,
                favoriteIds = favoriteExpressionIds,
                onToggleFav = onToggleExpressionFav,
                onDeleteCustom = onDeleteCustomExpression,
                onSaveCustom = onSaveCustomExpression,
                onAiGenerate = onAiGenerateExpression,
                onApplyToScene = onApplyExpressionToScene
            )
            1 -> ActionsTab(
                previewChar = previewChar,
                actions = actions,
                favoriteIds = favoriteActionIds,
                onToggleFav = onToggleActionFav,
                onDeleteCustom = onDeleteCustomAction,
                onSaveCustom = onSaveCustomAction,
                onApplyToScene = onApplyActionToScene
            )
            2 -> BackgroundsAndPropsTab(
                backgrounds = backgrounds,
                bgBitmaps = bgBitmaps,
                onSelectBg = onSelectBackgroundForScene,
                onAddBackground = onAddBackground,
                onDeleteBackground = onDeleteBackground,
                onAddProp = onAddPropToScene,
                onImportMultiFormat = onImportMultiFormat
            )
        }
    }
}

@Composable
private fun ExpressionsTab(
    previewChar: CharacterModel,
    expressions: List<FacialExpressionPreset>,
    favoriteIds: Set<String>,
    onToggleFav: (String) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onSaveCustom: (FacialExpressionPreset) -> Unit,
    onAiGenerate: (String, (FacialExpressionPreset) -> Unit) -> Unit,
    onApplyToScene: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var favOnly by remember { mutableStateOf(false) }
    var selectedCat by remember { mutableStateOf<ExpressionCategory?>(null) }
    var activePreset by remember { mutableStateOf(expressions.firstOrNull() ?: ExpressionLibrary.builtIn.first()) }
    var editableParams by remember(activePreset.id) { mutableStateOf(activePreset.params) }
    var showEditor by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }

    val filtered = remember(expressions, search, selectedCat, favOnly, favoriteIds) {
        expressions.filter {
            (!favOnly || it.isFavorite || it.id in favoriteIds) &&
                (selectedCat == null || it.category == selectedCat) &&
                (search.isBlank() || it.name.contains(search, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live Close-Up Expression Preview
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF1F2A40), Color(0xFF111622))))
                    ) {
                        CharacterPreviewSurface(
                            character = previewChar,
                            expression = editableParams,
                            pose = BonePose(),
                            closeUpFace = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(activePreset.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(onClick = { onToggleFav(activePreset.id) }) {
                                    val isFav = activePreset.isFavorite || activePreset.id in favoriteIds
                                    Icon(Icons.Rounded.Star, contentDescription = "Favorite Expression", tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (activePreset.isCustom) {
                                    IconButton(onClick = {
                                        onDeleteCustom(activePreset.id)
                                        activePreset = ExpressionLibrary.builtIn.first()
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Expression", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        Text(
                            "${activePreset.category.label} • ${editableParams.mouthShape.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { onApplyToScene(activePreset.id) }, modifier = Modifier.weight(1f)) {
                                Text("Apply")
                            }
                            OutlinedButton(onClick = { showEditor = !showEditor }) {
                                Text(if (showEditor) "Hide" else "Tweak")
                            }
                        }
                        OutlinedButton(onClick = { showAiDialog = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI Expression")
                        }
                    }
                }
            }
        }

        // Full Asymmetrical Facial Rig Editor
        if (showEditor) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Asymmetrical Facial Rig Controls", style = MaterialTheme.typography.titleMedium)
                        LabeledSlider("Left Brow Height", editableParams.leftBrowHeight, -1f..1f, { editableParams = editableParams.copy(leftBrowHeight = it) })
                        LabeledSlider("Right Brow Height", editableParams.rightBrowHeight, -1f..1f, { editableParams = editableParams.copy(rightBrowHeight = it) })
                        LabeledSlider("Left Brow Tilt", editableParams.leftBrowAngle, -1f..1f, { editableParams = editableParams.copy(leftBrowAngle = it) })
                        LabeledSlider("Right Brow Tilt", editableParams.rightBrowAngle, -1f..1f, { editableParams = editableParams.copy(rightBrowAngle = it) })
                        LabeledSlider("Left Eye Open", editableParams.leftEyeOpen, 0f..1.4f, { editableParams = editableParams.copy(leftEyeOpen = it) })
                        LabeledSlider("Right Eye Open", editableParams.rightEyeOpen, 0f..1.4f, { editableParams = editableParams.copy(rightEyeOpen = it) })
                        LabeledSlider("Pupil Gaze X", editableParams.pupilX, -0.7f..0.7f, { editableParams = editableParams.copy(pupilX = it) })
                        LabeledSlider("Pupil Gaze Y", editableParams.pupilY, -0.6f..0.6f, { editableParams = editableParams.copy(pupilY = it) })
                        LabeledSlider("Mouth Curve", editableParams.mouthCurve, -1f..1f, { editableParams = editableParams.copy(mouthCurve = it) })
                        LabeledSlider("Mouth Open", editableParams.mouthOpen, 0f..1f, { editableParams = editableParams.copy(mouthOpen = it) })
                        LabeledSlider("Cheek Blush", editableParams.cheekBlush, 0f..1f, { editableParams = editableParams.copy(cheekBlush = it) })

                        Text("Mouth / Viseme Shape", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VisemeShape.entries) { v ->
                                FilterChip(
                                    selected = editableParams.mouthShape == v,
                                    onClick = { editableParams = editableParams.copy(mouthShape = v) },
                                    label = { Text(v.label) }
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Tears", style = MaterialTheme.typography.labelMedium)
                                Switch(checked = editableParams.showTears, onCheckedChange = { editableParams = editableParams.copy(showTears = it) })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Sweat", style = MaterialTheme.typography.labelMedium)
                                Switch(checked = editableParams.showSweatDrop, onCheckedChange = { editableParams = editableParams.copy(showSweatDrop = it) })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Anger", style = MaterialTheme.typography.labelMedium)
                                Switch(checked = editableParams.showAngerVein, onCheckedChange = { editableParams = editableParams.copy(showAngerVein = it) })
                            }
                        }

                        OutlinedTextField(
                            value = customName, onValueChange = { customName = it },
                            label = { Text("Custom Expression Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val saved = FacialExpressionPreset(
                                    id = "exp_custom_${System.currentTimeMillis() % 100000}",
                                    name = customName.ifBlank { "${activePreset.name} Custom" },
                                    category = activePreset.category,
                                    params = editableParams,
                                    isCustom = true
                                )
                                onSaveCustom(saved)
                                activePreset = saved
                                customName = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save to Expression Library")
                        }
                    }
                }
            }
        }

        // Search & 10 Categories
        item {
            OutlinedTextField(
                value = search, onValueChange = { search = it },
                placeholder = { Text("Search ${expressions.size} expressions…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(selected = favOnly, onClick = { favOnly = !favOnly }, label = { Text("Favs") }, leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(14.dp)) })
                }
                item {
                    FilterChip(selected = selectedCat == null, onClick = { selectedCat = null }, label = { Text("All (${expressions.size})") })
                }
                items(ExpressionCategory.entries) { cat ->
                    FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat.label) })
                }
            }
        }

        // Expression Grid
        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(440.dp)
            ) {
                items(filtered, key = { it.id }) { exp ->
                    val isSel = exp.id == activePreset.id
                    Surface(
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                activePreset = exp
                                editableParams = exp.params
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CharacterPreviewSurface(
                                character = previewChar,
                                expression = exp.params,
                                pose = BonePose(),
                                closeUpFace = true,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = exp.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAiDialog) {
        var prompt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAiDialog = false },
            title = { Text("AI Expression Generator") },
            text = {
                OutlinedTextField(
                    value = prompt, onValueChange = { prompt = it },
                    placeholder = { Text("e.g., Suspicious while pretending to be happy") },
                    minLines = 3, modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(enabled = prompt.isNotBlank(), onClick = {
                    val p = prompt; showAiDialog = false
                    onAiGenerate(p) { created -> activePreset = created; editableParams = created.params }
                }) { Text("Create Expression") }
            },
            dismissButton = { TextButton(onClick = { showAiDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ActionsTab(
    previewChar: CharacterModel,
    actions: List<ActionPreset>,
    favoriteIds: Set<String>,
    onToggleFav: (String) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onSaveCustom: (ActionPreset) -> Unit,
    onApplyToScene: (String, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var favOnly by remember { mutableStateOf(false) }
    var selectedCat by remember { mutableStateOf<ActionCategory?>(null) }
    var activeAction by remember { mutableStateOf(actions.firstOrNull() ?: ActionLibrary.builtIn.first()) }
    var speedOverride by remember { mutableStateOf(1.0f) }
    var intensityOverride by remember { mutableStateOf(1.0f) }
    var reversed by remember { mutableStateOf(false) }
    var showRig by remember { mutableStateOf(true) }
    var animTimeMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(activeAction.id, speedOverride, reversed) {
        val start = System.currentTimeMillis()
        while (true) {
            animTimeMs = System.currentTimeMillis() - start
            delay(24L)
        }
    }

    val filtered = remember(actions, search, selectedCat, favOnly, favoriteIds) {
        actions.filter {
            (!favOnly || it.isFavorite || it.id in favoriteIds) &&
                (selectedCat == null || it.category == selectedCat) &&
                (search.isBlank() || it.name.contains(search, true))
        }
    }
    val livePose = ActionLibrary.evaluatePose(activeAction, animTimeMs, reversed, speedOverride, intensityOverride)
    val suggestedExpr = ExpressionLibrary.findById(activeAction.suggestedExpressionId).params

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF1A2538), Color(0xFF0E121B))))
                        ) {
                            CharacterPreviewSurface(
                                character = previewChar,
                                expression = suggestedExpr,
                                pose = livePose,
                                showRig = showRig,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(activeAction.name, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                            Text(
                                "${activeAction.category.label} • ${activeAction.defaultDurationMs}ms",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Button(
                                onClick = { onApplyToScene(activeAction.id, activeAction.suggestedExpressionId) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Insert on Timeline")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Rig", style = MaterialTheme.typography.labelSmall)
                                    Switch(checked = showRig, onCheckedChange = { showRig = it })
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Rev", style = MaterialTheme.typography.labelSmall)
                                    Switch(checked = reversed, onCheckedChange = { reversed = it })
                                }
                            }
                        }
                    }
                    LabeledSlider("Speed", speedOverride, 0.3f..2.2f, { speedOverride = it }, "%.1fx".format(speedOverride))
                    LabeledSlider("Intensity", intensityOverride, 0.3f..1.8f, { intensityOverride = it }, "%.1fx".format(intensityOverride))
                    OutlinedButton(
                        onClick = {
                            onSaveCustom(
                                activeAction.copy(
                                    id = "act_custom_${System.currentTimeMillis() % 100000}",
                                    name = "${activeAction.name} (${ "%.1fx".format(speedOverride) })",
                                    speed = activeAction.speed * speedOverride,
                                    intensity = activeAction.intensity * intensityOverride,
                                    isCustom = true
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Variation to Action Library")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search, onValueChange = { search = it },
                placeholder = { Text("Search ${actions.size} skeletal actions…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(selected = favOnly, onClick = { favOnly = !favOnly }, label = { Text("Favs") }, leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(14.dp)) })
                }
                item {
                    FilterChip(selected = selectedCat == null, onClick = { selectedCat = null }, label = { Text("All (${actions.size})") })
                }
                items(ActionCategory.entries) { cat ->
                    FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat.label) })
                }
            }
        }

        items(filtered, key = { it.id }) { act ->
            val isSel = act.id == activeAction.id
            val isFav = act.isFavorite || act.id in favoriteIds
            Surface(
                color = if (isSel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isSel) 1.5.dp else 1.dp,
                        color = if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { activeAction = act }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(act.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${act.category.label} • ${if (act.looping) "Loop" else "One-Shot"} • ${act.defaultDurationMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleFav(act.id) }) {
                            Icon(Icons.Rounded.Star, contentDescription = "Favorite Action", tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (act.isCustom) {
                            IconButton(onClick = { onDeleteCustom(act.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Action", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        OutlinedButton(onClick = { onApplyToScene(act.id, act.suggestedExpressionId) }) {
                            Text("Use")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundsAndPropsTab(
    backgrounds: List<BackgroundAsset>,
    bgBitmaps: Map<String, Bitmap>,
    onSelectBg: (String) -> Unit,
    onAddBackground: (BackgroundAsset, Uri?) -> Unit,
    onDeleteBackground: (String) -> Unit,
    onAddProp: (PropKind) -> Unit,
    onImportMultiFormat: (Uri) -> Unit
) {
    var selectedBgCat by remember { mutableStateOf("All") }
    val bgCats = remember(backgrounds) { listOf("All") + backgrounds.map { it.category }.distinct() }
    val filteredBgs = remember(backgrounds, selectedBgCat) {
        backgrounds.filter { selectedBgCat == "All" || it.category == selectedBgCat }
    }
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val id = "bg_imp_${System.currentTimeMillis() % 100000}"
            onAddBackground(BackgroundAsset(id = id, name = "Imported BG", importedUri = uri.toString(), category = "Imported"), uri)
        }
    }
    val anyFormatPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportMultiFormat(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Background Library (${filteredBgs.size})", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        anyFormatPicker.launch(MultiFormatAssetImporter.SUPPORTED_MIME_TYPES)
                    }) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SVG/Any")
                    }
                    OutlinedButton(onClick = {
                        bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Photo")
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(bgCats) { cat ->
                    FilterChip(
                        selected = selectedBgCat == cat,
                        onClick = { selectedBgCat = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(340.dp)
            ) {
                items(filteredBgs, key = { it.id }) { bg ->
                    val bmp = bgBitmaps[bg.id]
                    val isChroma = bg.category.equals("Chroma", ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(110.dp)
                            .border(
                                width = if (isChroma) 2.dp else 1.dp,
                                color = if (isChroma) Color(0xFF00E676) else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectBg(bg.id) }
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            if (bmp != null) {
                                Image(bitmap = bmp.asImageBitmap(), contentDescription = bg.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.verticalGradient(listOf(Color(bg.topColorHex), Color(bg.bottomColorHex)))
                                    )
                                )
                            }
                            if (isChroma) {
                                Surface(
                                    color = Color(0xCC000000),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                ) {
                                    Text("CHROMA KEY", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4ADE80), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            if (bg.category == "Imported") {
                                IconButton(
                                    onClick = { onDeleteBackground(bg.id) },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Background", tint = Color.White)
                                }
                            }
                            Box(
                                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                    .background(Color(0xAA0E1117)).padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(bg.name, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Props & Objects (${PropKind.entries.size})", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(260.dp)
            ) {
                items(PropKind.entries) { prop ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .clickable { onAddProp(prop) }
                            .padding(10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(prop.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            Text("+ Add", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
