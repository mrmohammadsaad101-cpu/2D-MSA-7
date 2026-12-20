package com.example.msa7.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RecordVoiceOver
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.msa7.core.BodyType
import com.example.msa7.core.BonePose
import com.example.msa7.core.CastKitLibrary
import com.example.msa7.core.CharacterKit
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterViewAngle
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.FacialHairStyle
import com.example.msa7.core.HairStyle
import com.example.msa7.core.StudioStyle
import com.example.msa7.ui.AiTaskState
import com.example.msa7.ui.components.AiStatusBanner
import com.example.msa7.ui.components.CharacterPreviewSurface
import com.example.msa7.ui.components.ColorSwatchRow
import com.example.msa7.ui.components.LabeledSlider

private val SKIN_PALETTE = listOf(0xFFF6D5BE, 0xFFE8B896, 0xFFD9A077, 0xFFC08159, 0xFF9C613D, 0xFF6B3E26)
private val HAIR_PALETTE = listOf(0xFF1C1B22, 0xFF4A2E1B, 0xFF78350F, 0xFFB45309, 0xFFDC2626, 0xFF2563EB, 0xFF94A3B8)
private val OUTFIT_PALETTE = listOf(0xFF2563EB, 0xFF0D9488, 0xFFF59E0B, 0xFFDC2626, 0xFF7C3AED, 0xFF10B981, 0xFF1E293B, 0xFFF472B6)
private val SHOE_PALETTE = listOf(0xFF4B2E1E, 0xFF1E293B, 0xFF7C2D12, 0xFFDC2626, 0xFF2563EB, 0xFFF8FAFC)
private val VOICE_PRESETS = listOf(
    "Warm Baritone (EN)",
    "Bright Alto (EN)",
    "Energetic Youth (EN)",
    "Arabic Classic (AR)",
    "Egyptian Comedy (AR-EG)"
)

@Composable
fun CharactersScreen(
    characters: List<CharacterModel>,
    aiState: AiTaskState,
    onDismissAi: () -> Unit,
    onSaveCharacter: (CharacterModel) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onImportArtwork: (String, Uri) -> Unit,
    onAiGenerateCharacter: (String, (CharacterModel) -> Unit) -> Unit,
    onAddToStage: (String) -> Unit,
    onDuplicateCharacter: (CharacterModel) -> Unit = {},
    onTestCharacterVoice: (CharacterModel) -> Unit = {},
    castKits: List<CharacterKit> = CastKitLibrary.builtIn,
    onSaveAsKit: (CharacterModel, String) -> Unit = { _, _ -> },
    onDeleteCustomKit: (String) -> Unit = {},
    onApplyKit: (CharacterModel, CharacterKit) -> CharacterModel = { c, _ -> c },
    onSpawnFromKit: (CharacterKit) -> CharacterModel = { CharacterModel(name = "Character") }
) {
    var search by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CharacterModel?>(characters.firstOrNull()) }
    var viewAngle by remember { mutableStateOf(CharacterViewAngle.FRONT) }
    var showRig by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var showSaveKitDialog by remember { mutableStateOf(false) }

    val filtered = remember(characters, search, favoritesOnly) {
        characters.filter {
            (!favoritesOnly || it.isFavorite) &&
                (search.isBlank() || it.name.contains(search, true) || it.description.contains(search, true))
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val imported = CharacterModel(
                name = "Imported Hero ${characters.size + 1}",
                description = "Custom imported character artwork.",
                importedArtworkUri = uri.toString()
            )
            onSaveCharacter(imported)
            onImportArtwork(imported.id, uri)
            editing = imported
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Character Factory", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Create unlimited characters with permanent identity: AI blueprint, manual rig builder, or imported artwork.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showAiDialog = true },
                        modifier = Modifier.weight(1f).testTag("ai_character_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI Create")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).testTag("import_character_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import")
                    }
                    OutlinedButton(
                        onClick = {
                            val newC = CharacterModel(name = "Character ${characters.size + 1}")
                            onSaveCharacter(newC)
                            editing = newC
                        },
                        modifier = Modifier.testTag("new_character_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Manual Character")
                    }
                }
                AiStatusBanner(state = aiState, onDismiss = onDismissAi)
            }
        }

        // Cast Strip
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search, onValueChange = { search = it },
                    placeholder = { Text("Search cast…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("Favs") },
                    leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { ch ->
                    val isSel = editing?.id == ch.id
                    Surface(
                        color = if (isSel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(106.dp)
                            .border(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { editing = ch }
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CharacterPreviewSurface(
                                character = ch,
                                expression = ExpressionParams(mouthCurve = 0.5f),
                                pose = BonePose(),
                                modifier = Modifier.size(72.dp)
                            )
                            Text(ch.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(ch.bodyType.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Reusable Cast Kits (Series Rig Templates)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reusable Cast Kits (${castKits.size})", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "One-tap series outfits, body rigs, accessories & voices.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    editing?.let { current ->
                        OutlinedButton(
                            onClick = { showSaveKitDialog = true },
                            modifier = Modifier.testTag("save_as_kit_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save as Kit")
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(castKits, key = { it.id }) { kit ->
                        val previewChar = remember(kit) { CastKitLibrary.spawnCharacterFromKit(kit, 0) }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(156.dp)
                                .border(
                                    1.dp,
                                    if (kit.isBuiltIn) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (kit.isBuiltIn) "PRESET" else "CUSTOM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (kit.isBuiltIn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                    )
                                    if (!kit.isBuiltIn) {
                                        IconButton(onClick = { onDeleteCustomKit(kit.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Kit", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                CharacterPreviewSurface(
                                    character = previewChar,
                                    expression = ExpressionParams(mouthCurve = 0.55f),
                                    pose = BonePose(),
                                    modifier = Modifier.size(64.dp)
                                )
                                Text(kit.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text("${kit.bodyType.label} • ${kit.hairStyle.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { editing?.let { cur -> editing = onApplyKit(cur, kit) } },
                                        enabled = editing != null,
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                    ) { Text("Apply") }
                                    Button(
                                        onClick = { editing = onSpawnFromKit(kit) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                    ) { Text("+ Spawn") }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Reference Sheet & Manual Rig Editor
        editing?.let { char ->
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Reference Sheet • ${char.name}", style = MaterialTheme.typography.titleLarge)
                            Row {
                                IconButton(onClick = {
                                    val toggled = char.copy(isFavorite = !char.isFavorite)
                                    editing = toggled; onSaveCharacter(toggled)
                                }) {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = "Favorite",
                                        tint = if (char.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDuplicateCharacter(char) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate Character")
                                }
                                IconButton(onClick = {
                                    onDeleteCharacter(char.id)
                                    editing = characters.firstOrNull { it.id != char.id }
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        // Character Live Turnaround Preview Stage
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF1E2638), Color(0xFF10141F))
                                    )
                                )
                        ) {
                            CharacterPreviewSurface(
                                character = char,
                                expression = ExpressionParams(mouthCurve = 0.55f),
                                pose = BonePose(),
                                viewAngle = viewAngle,
                                showRig = showRig,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = viewAngle.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                            )
                        }

                        // Reference Angles + Rig Overlay Toggle
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                items(CharacterViewAngle.entries) { ang ->
                                    FilterChip(selected = viewAngle == ang, onClick = { viewAngle = ang }, label = { Text(ang.label) })
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Rig", style = MaterialTheme.typography.labelMedium)
                                Switch(checked = showRig, onCheckedChange = { showRig = it })
                            }
                        }

                        OutlinedTextField(
                            value = char.name,
                            onValueChange = { editing = char.copy(name = it) },
                            label = { Text("Character Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = char.description,
                            onValueChange = { editing = char.copy(description = it) },
                            label = { Text("Visual Identity & Notes") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Body Type", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BodyType.entries) { bt ->
                                FilterChip(selected = char.bodyType == bt, onClick = { editing = char.copy(bodyType = bt) }, label = { Text(bt.label) })
                            }
                        }

                        Text("Hair Style", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(HairStyle.entries) { hs ->
                                FilterChip(selected = char.hairStyle == hs, onClick = { editing = char.copy(hairStyle = hs) }, label = { Text(hs.label) })
                            }
                        }

                        Text("Facial Hair", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(FacialHairStyle.entries) { fh ->
                                FilterChip(selected = char.facialHair == fh, onClick = { editing = char.copy(facialHair = fh) }, label = { Text(fh.label) })
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Glasses", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Switch(checked = char.hasGlasses, onCheckedChange = { editing = char.copy(hasGlasses = it) })
                        }

                        LabeledSlider("Nose Scale", char.noseScale, 0.7f..1.5f, { editing = char.copy(noseScale = it) })
                        LabeledSlider("Eye Scale", char.eyeScale, 0.75f..1.4f, { editing = char.copy(eyeScale = it) })

                        ColorSwatchRow("Skin Tone", SKIN_PALETTE, char.skinColorHex) { editing = char.copy(skinColorHex = it) }
                        ColorSwatchRow("Hair Color", HAIR_PALETTE, char.hairColorHex) { editing = char.copy(hairColorHex = it) }
                        ColorSwatchRow("Shirt / Top", OUTFIT_PALETTE, char.shirtColorHex) { editing = char.copy(shirtColorHex = it) }
                        ColorSwatchRow("Pants / Bottom", OUTFIT_PALETTE, char.pantsColorHex) { editing = char.copy(pantsColorHex = it) }
                        ColorSwatchRow("Shoes", SHOE_PALETTE, char.shoesColorHex) { editing = char.copy(shoesColorHex = it) }

                        // Voice Profile Studio (TTS Voice, Pitch, Speed & Live Test)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Voice Profile (TTS)", style = MaterialTheme.typography.titleMedium)
                                    OutlinedButton(
                                        onClick = { onTestCharacterVoice(char) },
                                        modifier = Modifier.testTag("test_voice_button")
                                    ) {
                                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Test Voice")
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(VOICE_PRESETS) { vp ->
                                        FilterChip(
                                            selected = char.voiceProfileName == vp,
                                            onClick = { editing = char.copy(voiceProfileName = vp) },
                                            label = { Text(vp) }
                                        )
                                    }
                                }
                                LabeledSlider("Voice Pitch", char.voicePitch, 0.55f..1.85f, { editing = char.copy(voicePitch = it) }, "%.2fx".format(char.voicePitch))
                                LabeledSlider("Voice Speed", char.voiceSpeed, 0.6f..1.8f, { editing = char.copy(voiceSpeed = it) }, "%.2fx".format(char.voiceSpeed))
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onSaveCharacter(char) },
                                modifier = Modifier.weight(1f).testTag("save_character_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Identity")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveCharacter(char)
                                    onAddToStage(char.id)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Send to Stage")
                            }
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
            title = { Text("AI Character Designer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Describe the character in natural language. Gemini designs an editable, rigged cartoon blueprint.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text("e.g., Friendly middle-aged Egyptian cartoon man with moustache, glasses, and blue shirt") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = prompt.isNotBlank(),
                    onClick = {
                        val p = prompt
                        showAiDialog = false
                        onAiGenerateCharacter(p) { created -> editing = created }
                    }
                ) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showAiDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSaveKitDialog && editing != null) {
        var kitName by remember { mutableStateOf("${editing!!.name} Kit") }
        AlertDialog(
            onDismissRequest = { showSaveKitDialog = false },
            title = { Text("Save as Cast Kit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Bundles this character's outfit, body rig, hair, accessories, and voice preset into a reusable series kit.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = kitName,
                        onValueChange = { kitName = it },
                        label = { Text("Kit Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = kitName.isNotBlank(),
                    onClick = {
                        editing?.let { onSaveAsKit(it, kitName.trim()) }
                        showSaveKitDialog = false
                    }
                ) { Text("Save Kit") }
            },
            dismissButton = { TextButton(onClick = { showSaveKitDialog = false }) { Text("Cancel") } }
        )
    }
}
