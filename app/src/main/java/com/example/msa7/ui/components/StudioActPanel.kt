package com.example.msa7.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.msa7.actions.ActionLibrary
import com.example.msa7.core.ActionCategory
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.BonePose
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.ExpressionCategory
import com.example.msa7.core.SceneCharacterInstance
import com.example.msa7.core.SceneModel
import kotlinx.coroutines.delay

data class ActingCombo(
    val id: String,
    val title: String,
    val subtitle: String,
    val actionId: String,
    val expressionId: String,
    val durationMs: Long = 2200L,
    val speed: Float = 1.0f
)

private val BUILT_IN_ACTING_COMBOS = listOf(
    ActingCombo("cmb_laugh_jump", "Laugh & Jump", "Joyful burst", "act_emo_jump_joy", "exp_laughing_hard", 2200L, 1.1f),
    ActingCombo("cmb_shock_back", "Shocked Leap", "Big reaction", "act_cm_scared_leap", "exp_shocked", 1800L, 1.2f),
    ActingCombo("cmb_angry_point", "Angry Point", "Confrontation", "act_dr_dramatic_point", "exp_angry", 2000L, 1.0f),
    ActingCombo("cmb_shy_wave", "Shy Wave", "Warm greeting", "act_wave", "exp_blush_shy", 2200L, 0.9f),
    ActingCombo("cmb_victory", "Victory Dance", "Celebration", "act_dance_celebrate", "exp_excited", 2800L, 1.15f),
    ActingCombo("cmb_deep_think", "Deep Think", "Curious pause", "act_cross_arms", "exp_deep_thinking", 2600L, 0.8f),
    ActingCombo("cmb_welcome", "Warm Welcome", "Open arms", "act_cu_welcome_arms", "exp_warm_welcome", 2400L, 0.95f),
    ActingCombo("cmb_faint", "Dramatic Faint", "Comedy collapse", "act_cm_dramatic_faint", "exp_astonished", 2400L, 1.0f),
    ActingCombo("cmb_hero_land", "Hero Landing", "Epic entrance", "act_dr_hero_land", "exp_heroic_resolve", 2000L, 1.0f),
    ActingCombo("cmb_applause", "Excited Applause", "Cheers & claps", "act_clap_rhythm", "exp_big_smile", 2200L, 1.1f),
    ActingCombo("cmb_villain", "Villain Laugh", "Evil monologue", "act_dr_villain_laugh", "exp_arrogant", 2600L, 0.95f),
    ActingCombo("cmb_heart", "Heart Gesture", "Sweet affection", "act_cu_hand_heart", "exp_gentle_smile", 2200L, 0.95f)
)

/**
 * In-Studio "Act" Tab combining Actions, Expressions, and curated Acting Combos
 * with live preview, auto-face matching, and 1-tap apply/insert-on-timeline controls.
 */
@Composable
fun StudioActPanel(
    scene: SceneModel,
    allCharacters: List<CharacterModel>,
    selectedInst: SceneCharacterInstance?,
    allActions: List<ActionPreset>,
    allExpressions: List<FacialExpressionPreset>,
    favoriteActionIds: Set<String>,
    favoriteExpressionIds: Set<String>,
    onSelectChar: (String) -> Unit,
    onApplyNow: (characterId: String, actionId: String, expressionId: String) -> Unit,
    onInsertClip: (characterId: String, actionId: String, expressionId: String, durMs: Long, speed: Float) -> Unit,
    onToggleActionFav: (String) -> Unit,
    onToggleExpressionFav: (String) -> Unit
) {
    val activeChar = allCharacters.firstOrNull { it.id == selectedInst?.characterId }
        ?: allCharacters.firstOrNull()
        ?: CharacterModel(name = "Actor")

    var modeIdx by remember { mutableIntStateOf(0) } // 0 = Actions, 1 = Expressions, 2 = Combos
    var search by remember { mutableStateOf("") }
    var favOnly by remember { mutableStateOf(false) }
    var autoMatchFace by remember { mutableStateOf(true) }
    var selectedActCat by remember { mutableStateOf<ActionCategory?>(null) }
    var selectedExpCat by remember { mutableStateOf<ExpressionCategory?>(null) }

    var pickedActionId by remember(selectedInst?.characterId) {
        mutableStateOf(selectedInst?.activeActionId ?: allActions.firstOrNull()?.id ?: "act_idle")
    }
    var pickedExpressionId by remember(selectedInst?.characterId) {
        mutableStateOf(selectedInst?.activeExpressionId ?: allExpressions.firstOrNull()?.id ?: "exp_happy")
    }
    var clipDurationSec by remember { mutableFloatStateOf(2.2f) }
    var clipSpeed by remember { mutableFloatStateOf(1.0f) }
    var animTimeMs by remember { mutableLongStateOf(0L) }

    val pickedAction = remember(pickedActionId, allActions) {
        allActions.firstOrNull { it.id == pickedActionId } ?: ActionLibrary.findById(pickedActionId)
    }
    val pickedExpr = remember(pickedExpressionId, allExpressions) {
        allExpressions.firstOrNull { it.id == pickedExpressionId } ?: allExpressions.firstOrNull()
    }

    LaunchedEffect(pickedAction.id, clipSpeed) {
        val start = System.currentTimeMillis()
        while (true) {
            animTimeMs = System.currentTimeMillis() - start
            delay(32L)
        }
    }

    val livePose = remember(pickedAction, animTimeMs, clipSpeed) {
        ActionLibrary.evaluatePose(pickedAction, animTimeMs, reversed = false, speedOverride = clipSpeed)
    }

    val filteredActions = remember(allActions, search, selectedActCat, favOnly, favoriteActionIds) {
        allActions.filter {
            (!favOnly || it.isFavorite || it.id in favoriteActionIds) &&
                (selectedActCat == null || it.category == selectedActCat) &&
                (search.isBlank() || it.name.contains(search, true) || it.category.label.contains(search, true))
        }
    }

    val filteredExprs = remember(allExpressions, search, selectedExpCat, favOnly, favoriteExpressionIds) {
        allExpressions.filter {
            (!favOnly || it.isFavorite || it.id in favoriteExpressionIds) &&
                (selectedExpCat == null || it.category == selectedExpCat) &&
                (search.isBlank() || it.name.contains(search, true) || it.category.label.contains(search, true))
        }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Target Character Selector
        if (scene.characters.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                item { Text("Actor:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 2.dp)) }
                items(scene.characters, key = { it.characterId }) { inst ->
                    val name = allCharacters.firstOrNull { it.id == inst.characterId }?.name ?: "Actor"
                    FilterChip(
                        selected = selectedInst?.characterId == inst.characterId,
                        onClick = { onSelectChar(inst.characterId) },
                        label = { Text(name) },
                        modifier = Modifier.testTag("act_actor_${inst.characterId}")
                    )
                }
            }
        }

        // Live Mini-Stage Acting Preview + Apply/Insert CTA
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A))))
                    ) {
                        CharacterPreviewSurface(
                            character = activeChar,
                            expression = pickedExpr?.params ?: com.example.msa7.core.ExpressionParams(),
                            pose = if (modeIdx == 1) BonePose() else livePose,
                            closeUpFace = modeIdx == 1,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(pickedAction.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "Face: ${pickedExpr?.name ?: "Neutral"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Auto-Match Face", style = MaterialTheme.typography.labelSmall)
                            Switch(checked = autoMatchFace, onCheckedChange = { autoMatchFace = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                enabled = selectedInst != null,
                                onClick = {
                                    val cid = selectedInst?.characterId ?: return@OutlinedButton
                                    onApplyNow(cid, pickedAction.id, pickedExpr?.id ?: "exp_happy")
                                },
                                modifier = Modifier.weight(1f).testTag("act_apply_now_button")
                            ) {
                                Text("Apply", maxLines = 1)
                            }
                            Button(
                                enabled = selectedInst != null,
                                onClick = {
                                    val cid = selectedInst?.characterId ?: return@Button
                                    onInsertClip(cid, pickedAction.id, pickedExpr?.id ?: "exp_happy", (clipDurationSec * 1000L).toLong(), clipSpeed)
                                },
                                modifier = Modifier.weight(1.3f).testTag("act_insert_clip_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("Add Clip", maxLines = 1)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        LabeledSlider("Duration", clipDurationSec, 0.5f..6.0f, { clipDurationSec = it }, "${"%.1f".format(clipDurationSec)}s")
                    }
                    Box(Modifier.weight(1f)) {
                        LabeledSlider("Speed", clipSpeed, 0.4f..2.2f, { clipSpeed = it }, "${"%.1f".format(clipSpeed)}x")
                    }
                }
            }
        }

        // Mode Pills: Actions / Expressions / Combos
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = modeIdx == 0,
                    onClick = { modeIdx = 0; search = "" },
                    leadingIcon = { Icon(Icons.Rounded.DirectionsRun, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Actions (${allActions.size})") },
                    modifier = Modifier.testTag("act_mode_actions")
                )
            }
            item {
                FilterChip(
                    selected = modeIdx == 1,
                    onClick = { modeIdx = 1; search = "" },
                    leadingIcon = { Icon(Icons.Rounded.Face, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Expressions (${allExpressions.size})") },
                    modifier = Modifier.testTag("act_mode_expressions")
                )
            }
            item {
                FilterChip(
                    selected = modeIdx == 2,
                    onClick = { modeIdx = 2; search = "" },
                    leadingIcon = { Icon(Icons.Rounded.TheaterComedy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Combos (${BUILT_IN_ACTING_COMBOS.size})") },
                    modifier = Modifier.testTag("act_mode_combos")
                )
            }
        }

        if (modeIdx != 2) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(if (modeIdx == 0) "Search ${allActions.size} actions…" else "Search ${allExpressions.size} expressions…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("act_search_input")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = favOnly,
                        onClick = { favOnly = !favOnly },
                        leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        label = { Text("Favs") }
                    )
                }
                if (modeIdx == 0) {
                    item { FilterChip(selected = selectedActCat == null, onClick = { selectedActCat = null }, label = { Text("All") }) }
                    items(ActionCategory.entries) { cat ->
                        FilterChip(selected = selectedActCat == cat, onClick = { selectedActCat = cat }, label = { Text(cat.label) })
                    }
                } else {
                    item { FilterChip(selected = selectedExpCat == null, onClick = { selectedExpCat = null }, label = { Text("All") }) }
                    items(ExpressionCategory.entries) { cat ->
                        FilterChip(selected = selectedExpCat == cat, onClick = { selectedExpCat = cat }, label = { Text(cat.label) })
                    }
                }
            }
        }

        // Content List
        when (modeIdx) {
            0 -> {
                Text("Showing ${filteredActions.size} actions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                filteredActions.forEach { act ->
                    val isSel = act.id == pickedAction.id
                    val isFav = act.isFavorite || act.id in favoriteActionIds
                    Surface(
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable {
                                pickedActionId = act.id
                                clipDurationSec = (act.defaultDurationMs / 1000f).coerceIn(0.5f, 6.0f)
                                if (autoMatchFace && act.suggestedExpressionId.isNotBlank()) {
                                    pickedExpressionId = act.suggestedExpressionId
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(act.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${act.category.label} • ${"%.1f".format(act.defaultDurationMs / 1000f)}s • ${if (act.looping) "Loop" else "Once"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.IconButton(onClick = { onToggleActionFav(act.id) }) {
                                    Icon(Icons.Rounded.Star, contentDescription = "Favorite Action", tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    enabled = selectedInst != null,
                                    onClick = {
                                        val cid = selectedInst?.characterId ?: return@OutlinedButton
                                        val ex = if (autoMatchFace && act.suggestedExpressionId.isNotBlank()) act.suggestedExpressionId else pickedExpressionId
                                        pickedActionId = act.id
                                        pickedExpressionId = ex
                                        onInsertClip(cid, act.id, ex, act.defaultDurationMs.coerceIn(500L, 6000L), clipSpeed)
                                    }
                                ) { Text("+Clip") }
                            }
                        }
                    }
                }
            }
            1 -> {
                Text("Showing ${filteredExprs.size} expressions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                filteredExprs.forEach { exp ->
                    val isSel = exp.id == pickedExpr?.id
                    val isFav = exp.isFavorite || exp.id in favoriteExpressionIds
                    Surface(
                        color = if (isSel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { pickedExpressionId = exp.id }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                CharacterPreviewSurface(
                                    character = activeChar,
                                    expression = exp.params,
                                    pose = BonePose(),
                                    closeUpFace = true,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF141B29))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(exp.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${exp.category.label} • ${exp.params.mouthShape.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.IconButton(onClick = { onToggleExpressionFav(exp.id) }) {
                                    Icon(Icons.Rounded.Star, contentDescription = "Favorite Expression", tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    enabled = selectedInst != null,
                                    onClick = {
                                        val cid = selectedInst?.characterId ?: return@OutlinedButton
                                        pickedExpressionId = exp.id
                                        onApplyNow(cid, pickedAction.id, exp.id)
                                    }
                                ) { Text("Set") }
                            }
                        }
                    }
                }
            }
            2 -> {
                Text("1-tap Action + Expression performance combos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BUILT_IN_ACTING_COMBOS.forEach { combo ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .clickable {
                                pickedActionId = combo.actionId
                                pickedExpressionId = combo.expressionId
                                clipDurationSec = combo.durationMs / 1000f
                                clipSpeed = combo.speed
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(combo.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${combo.subtitle} • ${"%.1f".format(combo.durationMs / 1000f)}s • ${"%.1f".format(combo.speed)}x", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    enabled = selectedInst != null,
                                    onClick = {
                                        val cid = selectedInst?.characterId ?: return@OutlinedButton
                                        pickedActionId = combo.actionId
                                        pickedExpressionId = combo.expressionId
                                        onApplyNow(cid, combo.actionId, combo.expressionId)
                                    }
                                ) { Text("Act") }
                                Button(
                                    enabled = selectedInst != null,
                                    onClick = {
                                        val cid = selectedInst?.characterId ?: return@Button
                                        pickedActionId = combo.actionId
                                        pickedExpressionId = combo.expressionId
                                        onInsertClip(cid, combo.actionId, combo.expressionId, combo.durationMs, combo.speed)
                                    }
                                ) { Text("+Clip") }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
