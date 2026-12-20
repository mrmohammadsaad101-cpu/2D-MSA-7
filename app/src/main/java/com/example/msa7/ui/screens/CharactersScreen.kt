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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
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
import com.example.msa7.core.AgeStage
import com.example.msa7.core.BodyBuild
import com.example.msa7.core.BodyType
import com.example.msa7.core.BonePose
import com.example.msa7.core.BrowStyle
import com.example.msa7.core.CastKitLibrary
import com.example.msa7.core.CharacterKit
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterTraits
import com.example.msa7.core.CharacterViewAngle
import com.example.msa7.core.EarStyle
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.EyeShape
import com.example.msa7.core.FacialHairStyle
import com.example.msa7.core.GenderPresentation
import com.example.msa7.core.GeneratedCharacterCandidate
import com.example.msa7.core.HairStyle
import com.example.msa7.core.HeadAccessory
import com.example.msa7.core.HeadShape
import com.example.msa7.core.MouthBaseStyle
import com.example.msa7.core.NeckAccessory
import com.example.msa7.core.NoseStyle
import com.example.msa7.core.OutfitStyle
import com.example.msa7.core.PantsStyle
import com.example.msa7.core.RandomCharacterGenerator
import com.example.msa7.core.RandomTraitLocks
import com.example.msa7.core.ShirtPattern
import com.example.msa7.core.ShoeStyle
import com.example.msa7.core.StudioStyle
import com.example.msa7.storage.CharacterTraitsStore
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
    onSpawnFromKit: (CharacterKit) -> CharacterModel = { CharacterModel(name = "Character") },
    characterTraitsMap: Map<String, CharacterTraits> = emptyMap(),
    onUpdateTraits: (String, CharacterTraits) -> Unit = { _, _ -> },
    onSaveCharacterWithTraits: (CharacterModel, CharacterTraits) -> Unit = { c, _ -> onSaveCharacter(c) },
    autoOpenRandom: Boolean = false,
    onConsumeAutoOpenRandom: () -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CharacterModel?>(characters.firstOrNull()) }
    var viewAngle by remember { mutableStateOf(CharacterViewAngle.FRONT) }
    var showRig by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var showSaveKitDialog by remember { mutableStateOf(false) }
    var showRandomDialog by remember { mutableStateOf(autoOpenRandom) }
    if (autoOpenRandom && showRandomDialog) {
        onConsumeAutoOpenRandom()
    }
    val editingTraits = editing?.let { characterTraitsMap[it.id] ?: CharacterTraitsStore.get(it.id) } ?: CharacterTraits()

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
                        onClick = { showRandomDialog = true },
                        modifier = Modifier.weight(1.3f).testTag("random_character_button")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("RANDOM")
                    }
                    OutlinedButton(
                        onClick = { showAiDialog = true },
                        modifier = Modifier.weight(1f).testTag("ai_character_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("import_character_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Import Character Image", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            val newC = CharacterModel(name = "Character ${characters.size + 1}")
                            onSaveCharacter(newC)
                            editing = newC
                        },
                        modifier = Modifier.testTag("new_character_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Manual Character", modifier = Modifier.size(18.dp))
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

                        var editorSection by remember { mutableStateOf(0) }
                        val sectionLabels = listOf("Identity", "Face & Parts", "Hair & Acc", "Clothes", "Colors & Voice")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(sectionLabels.size) { idx ->
                                FilterChip(
                                    selected = editorSection == idx,
                                    onClick = { editorSection = idx },
                                    label = { Text(sectionLabels[idx]) },
                                    modifier = Modifier.testTag("char_section_${idx}")
                                )
                            }
                        }

                        when (editorSection) {
                            0 -> {
                                Text("Gender Presentation", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(GenderPresentation.entries) { g ->
                                        FilterChip(selected = editingTraits.gender == g, onClick = { onUpdateTraits(char.id, editingTraits.copy(gender = g)) }, label = { Text(g.label) })
                                    }
                                }
                                Text("Age Stage (${AgeStage.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(AgeStage.entries) { age ->
                                        FilterChip(selected = editingTraits.ageStage == age, onClick = { onUpdateTraits(char.id, editingTraits.copy(ageStage = age, hasWrinkles = age.defaultWrinkles)) }, label = { Text(age.label) })
                                    }
                                }
                                Text("Body Type (${BodyType.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(BodyType.entries) { bt ->
                                        FilterChip(selected = char.bodyType == bt, onClick = { editing = char.copy(bodyType = bt) }, label = { Text(bt.label) })
                                    }
                                }
                                Text("Body Build / Proportions (${BodyBuild.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(BodyBuild.entries) { bb ->
                                        FilterChip(selected = editingTraits.bodyBuild == bb, onClick = { onUpdateTraits(char.id, editingTraits.copy(bodyBuild = bb)) }, label = { Text(bb.label) })
                                    }
                                }
                                Text("Head Shape (${HeadShape.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(HeadShape.entries) { hs ->
                                        FilterChip(selected = editingTraits.headShape == hs, onClick = { onUpdateTraits(char.id, editingTraits.copy(headShape = hs)) }, label = { Text(hs.label) })
                                    }
                                }
                            }
                            1 -> {
                                Text("Eye Shape (${EyeShape.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(EyeShape.entries) { es ->
                                        FilterChip(selected = editingTraits.eyeShape == es, onClick = { onUpdateTraits(char.id, editingTraits.copy(eyeShape = es)) }, label = { Text(es.label) })
                                    }
                                }
                                Text("Eyebrow Style (${BrowStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(BrowStyle.entries) { bs ->
                                        FilterChip(selected = editingTraits.browStyle == bs, onClick = { onUpdateTraits(char.id, editingTraits.copy(browStyle = bs)) }, label = { Text(bs.label) })
                                    }
                                }
                                Text("Nose Style (${NoseStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(NoseStyle.entries) { ns ->
                                        FilterChip(selected = editingTraits.noseStyle == ns, onClick = { onUpdateTraits(char.id, editingTraits.copy(noseStyle = ns)) }, label = { Text(ns.label) })
                                    }
                                }
                                Text("Mouth Base Style (${MouthBaseStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(MouthBaseStyle.entries) { mb ->
                                        FilterChip(selected = editingTraits.mouthBaseStyle == mb, onClick = { onUpdateTraits(char.id, editingTraits.copy(mouthBaseStyle = mb)) }, label = { Text(mb.label) })
                                    }
                                }
                                Text("Ear Style (${EarStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(EarStyle.entries) { er ->
                                        FilterChip(selected = editingTraits.earStyle == er, onClick = { onUpdateTraits(char.id, editingTraits.copy(earStyle = er)) }, label = { Text(er.label) })
                                    }
                                }
                                Text("Facial Details & Aging", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item { FilterChip(selected = editingTraits.hasEyelashes, onClick = { onUpdateTraits(char.id, editingTraits.copy(hasEyelashes = !editingTraits.hasEyelashes)) }, label = { Text("Eyelashes") }) }
                                    item { FilterChip(selected = editingTraits.hasFreckles, onClick = { onUpdateTraits(char.id, editingTraits.copy(hasFreckles = !editingTraits.hasFreckles)) }, label = { Text("Freckles") }) }
                                    item { FilterChip(selected = editingTraits.hasWrinkles, onClick = { onUpdateTraits(char.id, editingTraits.copy(hasWrinkles = !editingTraits.hasWrinkles)) }, label = { Text("Wrinkles") }) }
                                    item { FilterChip(selected = editingTraits.hasScar, onClick = { onUpdateTraits(char.id, editingTraits.copy(hasScar = !editingTraits.hasScar)) }, label = { Text("Scar") }) }
                                    item { FilterChip(selected = editingTraits.hasSilverHairTint, onClick = { onUpdateTraits(char.id, editingTraits.copy(hasSilverHairTint = !editingTraits.hasSilverHairTint)) }, label = { Text("Silver Hair") }) }
                                }
                                LabeledSlider("Nose Scale", char.noseScale, 0.7f..1.5f, { editing = char.copy(noseScale = it) })
                                LabeledSlider("Eye Scale", char.eyeScale, 0.75f..1.4f, { editing = char.copy(eyeScale = it) })
                            }
                            2 -> {
                                Text("Hair Style (${HairStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(HairStyle.entries) { hs ->
                                        FilterChip(selected = char.hairStyle == hs, onClick = { editing = char.copy(hairStyle = hs) }, label = { Text(hs.label) })
                                    }
                                }
                                Text("Facial Hair (${FacialHairStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(FacialHairStyle.entries) { fh ->
                                        FilterChip(selected = char.facialHair == fh, onClick = { editing = char.copy(facialHair = fh) }, label = { Text(fh.label) })
                                    }
                                }
                                Text("Head Accessory / Eyewear (${HeadAccessory.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(HeadAccessory.entries) { ha ->
                                        FilterChip(
                                            selected = editingTraits.headAccessory == ha,
                                            onClick = {
                                                onUpdateTraits(char.id, editingTraits.copy(headAccessory = ha))
                                                if (ha in listOf(HeadAccessory.GLASSES_ROUND, HeadAccessory.GLASSES_SQUARE, HeadAccessory.SUNGLASSES)) {
                                                    editing = char.copy(hasGlasses = true)
                                                } else if (ha == HeadAccessory.NONE) {
                                                    editing = char.copy(hasGlasses = false)
                                                }
                                            },
                                            label = { Text(ha.label) }
                                        )
                                    }
                                }
                                Text("Neck & Back Accessory (${NeckAccessory.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(NeckAccessory.entries) { na ->
                                        FilterChip(selected = editingTraits.neckAccessory == na, onClick = { onUpdateTraits(char.id, editingTraits.copy(neckAccessory = na)) }, label = { Text(na.label) })
                                    }
                                }
                            }
                            3 -> {
                                Text("Outfit / Top Style (${OutfitStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(OutfitStyle.entries) { os ->
                                        FilterChip(selected = editingTraits.outfitStyle == os, onClick = { onUpdateTraits(char.id, editingTraits.copy(outfitStyle = os)) }, label = { Text(os.label) })
                                    }
                                }
                                Text("Fabric Pattern (${ShirtPattern.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(ShirtPattern.entries) { sp ->
                                        FilterChip(selected = editingTraits.shirtPattern == sp, onClick = { onUpdateTraits(char.id, editingTraits.copy(shirtPattern = sp)) }, label = { Text(sp.label) })
                                    }
                                }
                                Text("Pants / Skirt / Bottoms (${PantsStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(PantsStyle.entries) { ps ->
                                        FilterChip(selected = editingTraits.pantsStyle == ps, onClick = { onUpdateTraits(char.id, editingTraits.copy(pantsStyle = ps)) }, label = { Text(ps.label) })
                                    }
                                }
                                Text("Footwear (${ShoeStyle.entries.size})", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(ShoeStyle.entries) { sh ->
                                        FilterChip(selected = editingTraits.shoeStyle == sh, onClick = { onUpdateTraits(char.id, editingTraits.copy(shoeStyle = sh)) }, label = { Text(sh.label) })
                                    }
                                }
                            }
                            4 -> {
                                ColorSwatchRow("Skin Tone", SKIN_PALETTE, char.skinColorHex) { editing = char.copy(skinColorHex = it) }
                                ColorSwatchRow("Hair Color", HAIR_PALETTE, char.hairColorHex) { editing = char.copy(hairColorHex = it) }
                                ColorSwatchRow("Shirt / Top", OUTFIT_PALETTE, char.shirtColorHex) { editing = char.copy(shirtColorHex = it) }
                                ColorSwatchRow("Pants / Bottom", OUTFIT_PALETTE, char.pantsColorHex) { editing = char.copy(pantsColorHex = it) }
                                ColorSwatchRow("Shoes", SHOE_PALETTE, char.shoesColorHex) { editing = char.copy(shoesColorHex = it) }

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

    if (showRandomDialog) {
        var locks by remember { mutableStateOf(RandomTraitLocks()) }
        var seedInput by remember { mutableStateOf((System.currentTimeMillis() % 99999L).toString()) }
        var candidates by remember {
            val s = seedInput.toLongOrNull() ?: 42L
            mutableStateOf(
                RandomCharacterGenerator.generateCandidates(
                    count = 4,
                    baseSeed = s,
                    baseCharacter = editing,
                    baseTraits = editingTraits,
                    locks = locks
                ).onEach { CharacterTraitsStore.putInMemory(it.character.id, it.traits) }
            )
        }
        var selectedIdx by remember { mutableStateOf(0) }

        fun reroll(newSeed: Long) {
            seedInput = newSeed.toString()
            val list = RandomCharacterGenerator.generateCandidates(
                count = 4,
                baseSeed = newSeed,
                baseCharacter = editing,
                baseTraits = editingTraits,
                locks = locks
            )
            list.forEach { CharacterTraitsStore.putInMemory(it.character.id, it.traits) }
            candidates = list
            selectedIdx = 0
        }

        AlertDialog(
            onDismissRequest = { showRandomDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Random Character Generator")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lock categories to keep current traits while randomizing:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        item { FilterChip(selected = locks.lockGenderAge, onClick = { locks = locks.copy(lockGenderAge = !locks.lockGenderAge) }, label = { Text("Age/Sex") }, leadingIcon = if (locks.lockGenderAge) ({ Icon(Icons.Rounded.Lock, null, Modifier.size(14.dp)) }) else null) }
                        item { FilterChip(selected = locks.lockHead, onClick = { locks = locks.copy(lockHead = !locks.lockHead) }, label = { Text("Head") }, leadingIcon = if (locks.lockHead) ({ Icon(Icons.Rounded.Lock, null, Modifier.size(14.dp)) }) else null) }
                        item { FilterChip(selected = locks.lockHair, onClick = { locks = locks.copy(lockHair = !locks.lockHair) }, label = { Text("Hair") }, leadingIcon = if (locks.lockHair) ({ Icon(Icons.Rounded.Lock, null, Modifier.size(14.dp)) }) else null) }
                        item { FilterChip(selected = locks.lockOutfit, onClick = { locks = locks.copy(lockOutfit = !locks.lockOutfit) }, label = { Text("Outfit") }, leadingIcon = if (locks.lockOutfit) ({ Icon(Icons.Rounded.Lock, null, Modifier.size(14.dp)) }) else null) }
                        item { FilterChip(selected = locks.lockColors, onClick = { locks = locks.copy(lockColors = !locks.lockColors) }, label = { Text("Colors") }, leadingIcon = if (locks.lockColors) ({ Icon(Icons.Rounded.Lock, null, Modifier.size(14.dp)) }) else null) }
                        item { FilterChip(selected = locks.lockVoice, onClick = { locks = locks.copy(lockVoice = !locks.lockVoice) }, label = { Text("Voice") }, leadingIcon = if (locks.lockVoice) ({ Icon(Icons.Rounded.Lock, null, Modifier.size(14.dp)) }) else null) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = seedInput,
                            onValueChange = { seedInput = it.filter { ch -> ch.isDigit() }.take(9) },
                            label = { Text("Seed") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { reroll(kotlin.random.Random.nextLong(1000L, 9999999L)) }) {
                            Text("Roll")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(candidates.indices.toList()) { idx ->
                            val cand: GeneratedCharacterCandidate = candidates[idx]
                            val sel = idx == selectedIdx
                            Surface(
                                color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(114.dp)
                                    .border(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    .clickable { selectedIdx = idx }
                            ) {
                                Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    CharacterPreviewSurface(
                                        character = cand.character,
                                        expression = ExpressionParams(mouthCurve = 0.5f),
                                        pose = BonePose(),
                                        modifier = Modifier.size(72.dp)
                                    )
                                    Text(cand.character.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    Text("${cand.traits.ageStage.label}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    Text("${cand.traits.outfitStyle.label}", style = MaterialTheme.typography.labelSmall, maxLines = 1, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val chosen = candidates[selectedIdx]
                    val freshId = "char_${System.currentTimeMillis() % 1000000}"
                    val savedModel = chosen.character.copy(id = freshId)
                    onSaveCharacterWithTraits(savedModel, chosen.traits)
                    editing = savedModel
                    showRandomDialog = false
                }) { Text("Save New Cast") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    editing?.let { cur ->
                        TextButton(onClick = {
                            val chosen = candidates[selectedIdx]
                            val updated = chosen.character.copy(id = cur.id, name = cur.name)
                            onSaveCharacterWithTraits(updated, chosen.traits)
                            editing = updated
                            showRandomDialog = false
                        }) { Text("Apply") }
                    }
                    TextButton(onClick = { showRandomDialog = false }) { Text("Close") }
                }
            }
        )
    }
}
