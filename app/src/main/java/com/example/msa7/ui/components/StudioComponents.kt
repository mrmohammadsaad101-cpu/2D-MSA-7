package com.example.msa7.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.msa7.animation.AnimationRenderer
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BonePose
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterViewAngle
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.SceneModel
import com.example.msa7.core.SceneProp
import com.example.msa7.ui.AiTaskState

@Composable
fun SceneStageSurface(
    scene: SceneModel,
    timeMs: Long,
    allCharacters: List<CharacterModel>,
    background: BackgroundAsset?,
    backgroundBitmap: Bitmap?,
    customExpressions: List<FacialExpressionPreset>,
    customActions: List<ActionPreset>,
    characterBitmaps: Map<String, Bitmap>,
    modifier: Modifier = Modifier,
    showRigOverlay: Boolean = false,
    selectedCharacterId: String? = null,
    showOnionSkin: Boolean = false,
    activeCelIndex: Int = 0,
    showSafeZoneGuide: Boolean = false
) {
    Canvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            AnimationRenderer.renderScene(
                canvas = canvas.nativeCanvas,
                width = size.width.toInt().coerceAtLeast(1),
                height = size.height.toInt().coerceAtLeast(1),
                scene = scene,
                timeMs = timeMs,
                allCharacters = allCharacters,
                background = background,
                backgroundBitmap = backgroundBitmap,
                customExpressions = customExpressions,
                customActions = customActions,
                characterBitmaps = characterBitmaps,
                showRigOverlay = showRigOverlay,
                selectedCharacterId = selectedCharacterId,
                showOnionSkin = showOnionSkin,
                activeCelIndex = activeCelIndex,
                showSafeZoneGuide = showSafeZoneGuide
            )
        }
    }
}

@Composable
fun CharacterPreviewSurface(
    character: CharacterModel,
    expression: ExpressionParams,
    pose: BonePose,
    modifier: Modifier = Modifier,
    viewAngle: CharacterViewAngle = CharacterViewAngle.FRONT,
    closeUpFace: Boolean = false,
    showRig: Boolean = false,
    prop: SceneProp? = null
) {
    Canvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            AnimationRenderer.renderCharacterPreview(
                canvas = canvas.nativeCanvas,
                width = size.width.toInt().coerceAtLeast(1),
                height = size.height.toInt().coerceAtLeast(1),
                character = character,
                expression = expression,
                pose = pose,
                viewAngle = viewAngle,
                closeUpFace = closeUpFace,
                showRig = showRig,
                prop = prop
            )
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayText: String = "%.2f".format(value)
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
fun ColorSwatchRow(
    label: String,
    colors: List<Long>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(colors) { hex ->
                val isSelected = hex == selectedHex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
fun AiStatusBanner(
    state: AiTaskState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = state !is AiTaskState.Idle, modifier = modifier) {
        val bg = when (state) {
            is AiTaskState.Loading -> MaterialTheme.colorScheme.secondaryContainer
            is AiTaskState.Success -> Color(0xFF0E3A2B)
            is AiTaskState.Error -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
            is AiTaskState.Idle -> MaterialTheme.colorScheme.surface
        }
        val fg = when (state) {
            is AiTaskState.Loading -> MaterialTheme.colorScheme.secondary
            is AiTaskState.Success -> Color(0xFF34D399)
            is AiTaskState.Error -> MaterialTheme.colorScheme.error
            is AiTaskState.Idle -> MaterialTheme.colorScheme.onSurface
        }
        Surface(
            color = bg,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (state) {
                    is AiTaskState.Loading -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = fg
                    )
                    is AiTaskState.Success -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                    is AiTaskState.Error -> Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                    is AiTaskState.Idle -> Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                val msg = when (state) {
                    is AiTaskState.Loading -> state.label
                    is AiTaskState.Success -> state.message
                    is AiTaskState.Error -> state.message
                    is AiTaskState.Idle -> ""
                }
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                if (state !is AiTaskState.Loading) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
