package com.example.msa7.animation

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Shader
import com.example.msa7.actions.ActionLibrary
import com.example.msa7.audio.LipSyncEngine
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BonePose
import com.example.msa7.core.CameraState
import com.example.msa7.core.CaptionConfig
import com.example.msa7.core.CaptionPosition
import com.example.msa7.core.CaptionStyle
import com.example.msa7.core.CelFrame
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterViewAngle
import com.example.msa7.core.DrawingTool
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.FacialHairStyle
import com.example.msa7.core.HairStyle
import com.example.msa7.core.PropKind
import com.example.msa7.core.SafeZoneGuide
import com.example.msa7.core.SceneCharacterInstance
import com.example.msa7.core.SceneModel
import com.example.msa7.core.SceneProp
import com.example.msa7.core.SceneTransition
import com.example.msa7.core.VisemeShape
import com.example.msa7.core.WeatherFx
import com.example.msa7.expressions.ExpressionLibrary
import com.example.msa7.rigging.SkeletalRigEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Core 2D Cartoon Animation & Rendering Engine.
 * Renders directly onto any [android.graphics.Canvas] — powers both the real-time
 * interactive studio preview AND the MediaCodec MP4 video exporter identically.
 */
object AnimationRenderer {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    fun renderScene(
        canvas: Canvas,
        width: Int,
        height: Int,
        scene: SceneModel,
        timeMs: Long,
        allCharacters: List<CharacterModel>,
        background: BackgroundAsset?,
        backgroundBitmap: Bitmap?,
        customExpressions: List<FacialExpressionPreset> = emptyList(),
        customActions: List<ActionPreset> = emptyList(),
        characterBitmaps: Map<String, Bitmap> = emptyMap(),
        showRigOverlay: Boolean = false,
        selectedCharacterId: String? = null,
        showOnionSkin: Boolean = false,
        activeCelIndex: Int = 0,
        showSubtitle: Boolean = true,
        renderTitleCard: String? = null,
        renderOutroCard: String? = null,
        sceneTransitionInProgress: Float? = null,
        sceneTransitionOutProgress: Float? = null,
        showSafeZoneGuide: Boolean = false
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.save()

        // Multi-keyframe interpolated camera rig + screen shake impulse
        val cam = AnimationMath.evaluateCamera(scene.camera, scene.cameraKeyframes, timeMs)
        val isChromaBg = background?.category?.equals("Chroma", ignoreCase = true) == true ||
            (background != null && background.topColorHex == background.bottomColorHex && backgroundBitmap == null)
        val effectiveParallax = if (isChromaBg) 0f else scene.parallaxDepth.coerceIn(0f, 1f)

        canvas.translate(w / 2f, h / 2f)
        canvas.rotate(cam.rotation)
        canvas.scale(cam.zoom, cam.zoom)
        canvas.translate(-w / 2f - cam.panX * w, -h / 2f - cam.panY * h)

        // 1. Multiplane Parallax Background layer (pure uniform flat fill for chroma green/blue screens)
        drawBackground(canvas, w, h, background, backgroundBitmap, cam, effectiveParallax)

        // 2. Unattached background/stage props
        scene.props.filter { it.attachedCharacterId == null }.forEach { prop ->
            drawProp(canvas, prop.x * w, prop.y * h, prop, minOf(w, h) * 0.0019f)
        }

        // 3. Sorted Characters + attached props
        val stageScale = (minOf(w, h) / 400f).coerceAtLeast(0.45f)
        val orderedChars = scene.characters.sortedBy { it.zOrder }
        val activeDialogue = scene.dialogue.firstOrNull { timeMs in it.startMs..(it.startMs + it.durationMs) }

        // Precompute character screen X positions for partner eye-line look-at tracking
        val charScreenX = orderedChars.associate { inst ->
            val ac = scene.clips
                .filter { it.characterId == inst.characterId && timeMs in it.startMs..it.endMs }
                .maxByOrNull { it.startMs }
            val normX = if (ac != null) {
                val clipDur = (ac.endMs - ac.startMs).coerceAtLeast(1L).toFloat()
                val rawFrac = ((timeMs - ac.startMs).toFloat() / clipDur).coerceIn(0f, 1f)
                val eased = AnimationMath.applyEasing(rawFrac, ac.easing)
                ac.startX + (ac.endX - ac.startX) * eased
            } else inst.x
            inst.characterId to normX
        }

        for (inst in orderedChars) {
            val charModel = allCharacters.firstOrNull { it.id == inst.characterId } ?: continue

            // Resolve active timeline clip at timeMs
            val activeClip = scene.clips
                .filter { it.characterId == inst.characterId && timeMs in it.startMs..it.endMs }
                .maxByOrNull { it.startMs }

            val normX = charScreenX[inst.characterId] ?: inst.x
            val posX = normX * w
            val posY = inst.y * h

            val facingRight = activeClip?.facingRight ?: inst.facingRight
            val actionPreset = ActionLibrary.findById(activeClip?.actionId ?: inst.activeActionId, customActions)
            val exprPreset = ExpressionLibrary.findById(activeClip?.expressionId ?: inst.activeExpressionId, customExpressions)

            val rawPose = ActionLibrary.evaluatePose(
                preset = actionPreset,
                timeMs = timeMs - (activeClip?.startMs ?: 0L),
                reversed = activeClip?.reversed ?: false,
                speedOverride = activeClip?.speed ?: 1.0f,
                intensityOverride = activeClip?.intensity ?: 1.0f
            )

            // Cross-clip pose & expression blending for zero-pop transitions!
            val prevClip = if (activeClip != null && activeClip.blendInMs > 0L && (timeMs - activeClip.startMs) < activeClip.blendInMs) {
                scene.clips
                    .filter { it.characterId == inst.characterId && it.id != activeClip.id && it.endMs <= activeClip.startMs }
                    .maxByOrNull { it.endMs }
            } else null

            val blendedPose = if (inst.manualPoseOverride != null) {
                inst.manualPoseOverride
            } else if (prevClip != null && activeClip != null) {
                val blendT = AnimationMath.applyEasing(
                    ((timeMs - activeClip.startMs).toFloat() / activeClip.blendInMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                    com.example.msa7.core.EasingCurve.EASE_OUT
                )
                val prevAction = ActionLibrary.findById(prevClip.actionId, customActions)
                val prevEndPose = ActionLibrary.evaluatePose(
                    preset = prevAction,
                    timeMs = (prevClip.endMs - prevClip.startMs).coerceAtLeast(0L),
                    reversed = prevClip.reversed,
                    speedOverride = prevClip.speed,
                    intensityOverride = prevClip.intensity
                )
                ActionLibrary.lerpPose(prevEndPose, rawPose, blendT)
            } else rawPose

            var expr = inst.customExpressionOverride ?: if (prevClip != null && activeClip != null) {
                val blendT = AnimationMath.applyEasing(
                    ((timeMs - activeClip.startMs).toFloat() / activeClip.blendInMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                    com.example.msa7.core.EasingCurve.EASE_OUT
                )
                val prevExpr = ExpressionLibrary.findById(prevClip.expressionId, customExpressions)
                AnimationMath.lerpExpression(prevExpr.params, exprPreset.params, blendT)
            } else exprPreset.params

            // Subtle organic partner eye-line look-at tracking
            if (inst.customExpressionOverride == null && orderedChars.size > 1 && abs(expr.pupilX) < 0.08f) {
                val partner = orderedChars
                    .filter { it.characterId != inst.characterId }
                    .minByOrNull { abs((charScreenX[it.characterId] ?: it.x) - normX) }
                if (partner != null) {
                    val dx = (charScreenX[partner.characterId] ?: partner.x) - normX
                    val targetPupil = (dx * 1.4f).coerceIn(-0.42f, 0.42f)
                    expr = expr.copy(pupilX = if (facingRight) targetPupil else -targetPupil)
                }
            }

            // Organic procedural auto-blink (never blinks when eyes already squeezed shut or dizzy)
            if (expr.leftEyeOpen > 0.35f && expr.rightEyeOpen > 0.35f && !expr.showDizzySpirals) {
                val blink = AnimationMath.autoBlinkFactor(charModel.id.hashCode(), timeMs)
                if (blink < 0.99f) {
                    expr = expr.copy(
                        leftEyeOpen = (expr.leftEyeOpen * blink).coerceAtLeast(0.06f),
                        rightEyeOpen = (expr.rightEyeOpen * blink).coerceAtLeast(0.06f)
                    )
                }
            }

            val pose = if (activeClip != null && inst.manualPoseOverride == null) {
                val clipDur = (activeClip.endMs - activeClip.startMs).coerceAtLeast(1L).toFloat()
                val rawFrac = ((timeMs - activeClip.startMs).toFloat() / clipDur).coerceIn(0f, 1f)
                AnimationMath.applyCartoonMotionModifiers(
                    pose = blendedPose,
                    rawT = rawFrac,
                    anticipation = activeClip.anticipation,
                    overshoot = activeClip.overshoot,
                    squashStretch = activeClip.squashStretch
                )
            } else {
                blendedPose
            }

            // Apply automatic lip-sync mouth modulation: recorded waveform priority, then bilingual phoneme-to-viseme engine
            val isSpeakingDialogue = activeDialogue?.characterId == inst.characterId
            val activeAudio = scene.audioClips.firstOrNull {
                it.characterId == inst.characterId && timeMs in it.startMs..(it.startMs + it.durationMs)
            }
            if (activeAudio != null && activeAudio.waveform.isNotEmpty()) {
                val frac = ((timeMs - activeAudio.startMs).toFloat() / activeAudio.durationMs.coerceAtLeast(1L)).coerceIn(0f, 0.99f)
                val idx = (frac * activeAudio.waveform.size).toInt().coerceIn(0, activeAudio.waveform.lastIndex)
                val amp = activeAudio.waveform[idx]
                val viseme = when {
                    amp < 0.12f -> VisemeShape.CLOSED
                    amp < 0.3f -> VisemeShape.SLIGHTLY_OPEN
                    amp < 0.55f -> VisemeShape.TALKING
                    amp < 0.78f -> VisemeShape.ROUNDED
                    else -> VisemeShape.WIDE_OPEN
                }
                expr = expr.copy(mouthShape = viseme, mouthOpen = amp.coerceIn(0f, 1f))
            } else if (isSpeakingDialogue && activeDialogue != null) {
                val (viseme, open) = LipSyncEngine.visemeForDialogue(activeDialogue, timeMs)
                expr = expr.copy(mouthShape = viseme, mouthOpen = open)
            }

            // Ground shadow
            fillPaint.color = Color.argb(65, 0, 0, 0)
            canvas.drawOval(
                RectF(
                    posX - 38f * stageScale * inst.scale,
                    posY - 9f * stageScale * inst.scale,
                    posX + 38f * stageScale * inst.scale,
                    posY + 9f * stageScale * inst.scale
                ),
                fillPaint
            )

            // Draw imported character bitmap OR full articulated 2D cartoon rig
            val importedBmp = characterBitmaps[charModel.id]
            val joints = SkeletalRigEngine.solveForwardKinematics(
                anchorX = posX,
                anchorY = posY,
                scale = stageScale * inst.scale,
                facingRight = facingRight,
                bodyType = charModel.bodyType,
                pose = pose
            )

            if (importedBmp != null) {
                val bmpH = 220f * stageScale * inst.scale
                val aspect = importedBmp.width.toFloat() / importedBmp.height.coerceAtLeast(1)
                val bmpW = bmpH * aspect
                canvas.save()
                canvas.translate(posX + pose.rootX * stageScale, posY + pose.rootY * stageScale)
                if (!facingRight) canvas.scale(-1f, 1f)
                canvas.rotate(pose.spineAngle * 0.4f)
                canvas.drawBitmap(
                    importedBmp,
                    null,
                    RectF(-bmpW / 2f, -bmpH, bmpW / 2f, 0f),
                    null
                )
                canvas.restore()
            } else {
                drawCharacter(canvas, charModel, joints, expr, pose, facingRight, CharacterViewAngle.FRONT)
            }

            // Attached hand props
            scene.props.filter { it.attachedCharacterId == charModel.id }.forEach { prop ->
                val anchor = if (prop.attachedHand == "L") joints.handL else joints.handR
                drawProp(canvas, anchor.x, anchor.y, prop, stageScale * inst.scale * 0.72f)
            }

            // Selection ring & Rig FK/IK bone overlay
            if (showRigOverlay && (selectedCharacterId == null || selectedCharacterId == charModel.id)) {
                drawRigOverlay(canvas, joints, isSelected = selectedCharacterId == charModel.id)
            }
        }

        // 4. Hybrid Frame-by-Frame Cel Drawing Overlay
        val celFrames = scene.celFrames
        if (celFrames.isNotEmpty()) {
            val frameIndex = if (showOnionSkin) {
                activeCelIndex.coerceIn(0, celFrames.lastIndex)
            } else {
                val fps = scene.fps.coerceAtLeast(1)
                val totalExp = celFrames.sumOf { it.exposure.coerceAtLeast(1) }.coerceAtLeast(1)
                var targetUnit = ((timeMs * fps / 1000L).toInt()) % totalExp
                var found = 0
                for (i in celFrames.indices) {
                    val exp = celFrames[i].exposure.coerceAtLeast(1)
                    if (targetUnit < exp) { found = i; break }
                    targetUnit -= exp
                }
                found
            }

            if (showOnionSkin) {
                if (frameIndex > 0) drawCelFrame(canvas, celFrames[frameIndex - 1], w, h, 0.25f, Color.rgb(244, 63, 94))
                if (frameIndex < celFrames.lastIndex) drawCelFrame(canvas, celFrames[frameIndex + 1], w, h, 0.25f, Color.rgb(34, 211, 238))
            }
            drawCelFrame(canvas, celFrames[frameIndex], w, h, 1.0f, null)
        }

        // 5. Weather / Cartoon VFX
        drawWeatherFx(canvas, w, h, scene.weatherFx, timeMs)

        // 5b. Subtle Foreground Parallax Framing Vignette (moves faster than camera pan; skipped on chroma screens)
        if (!isChromaBg && effectiveParallax > 0.08f && (abs(cam.panX) > 0.01f || cam.zoom > 1.05f)) {
            drawParallaxForegroundSilhouettes(canvas, w, h, cam, effectiveParallax)
        }

        canvas.restore()

        // 6. Lighting Atmosphere Overlay (screen space)
        val light = scene.lighting
        if (light.darkness > 0f || light.tintArgb != 0x00FFFFFFL) {
            fillPaint.color = light.tintArgb.toInt()
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            if (light.darkness > 0.05f) {
                fillPaint.color = Color.argb((light.darkness * 110).toInt(), 8, 10, 20)
                canvas.drawRect(0f, 0f, w, h, fillPaint)
            }
        }

        // 7. Styled Auto-Captions / Kinetic Karaoke Subtitles (rendered identically in preview & MP4 export)
        if (showSubtitle && activeDialogue != null && activeDialogue.text.isNotBlank() && scene.captionConfig.style != CaptionStyle.NONE) {
            val speakerName = allCharacters.firstOrNull { it.id == activeDialogue.characterId }?.name ?: ""
            drawStyledCaption(canvas, w, h, activeDialogue, speakerName, timeMs, scene.captionConfig)
        }

        // 8. Optional Export Title Card
        if (!renderTitleCard.isNullOrBlank() && timeMs < 1500L) {
            val alpha = ((1f - timeMs / 1500f).coerceIn(0f, 1f) * 235).toInt()
            fillPaint.color = Color.argb(alpha, 14, 17, 23)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            textPaint.color = Color.argb(alpha, 255, 159, 67)
            textPaint.textSize = (h * 0.09f).coerceIn(28f, 96f)
            canvas.drawText(renderTitleCard, w / 2f, h / 2f + textPaint.textSize * 0.3f, textPaint)
        }

        // 9. Optional Ending Credits Card
        val outroStart = (scene.durationMs - 1600L).coerceAtLeast(0L)
        if (!renderOutroCard.isNullOrBlank() && timeMs >= outroStart) {
            val p = ((timeMs - outroStart).toFloat() / 1600f).coerceIn(0f, 1f)
            val alpha = (AnimationMath.applyEasing(p, com.example.msa7.core.EasingCurve.EASE_OUT) * 245).toInt()
            fillPaint.color = Color.argb(alpha, 10, 13, 20)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            textPaint.color = Color.argb(alpha, 255, 255, 255)
            textPaint.textSize = (h * 0.068f).coerceIn(22f, 68f)
            canvas.drawText(renderOutroCard, w / 2f, h * 0.46f, textPaint)
            textPaint.color = Color.argb(alpha, 34, 211, 238)
            textPaint.textSize = (h * 0.036f).coerceIn(14f, 34f)
            canvas.drawText("Created with 2D MSA 7 Studio", w / 2f, h * 0.56f, textPaint)
        }

        // 10. Scene Transition Overlays
        sceneTransitionInProgress?.let { p ->
            renderTransitionOverlay(canvas, w, h, scene.transition, 1f - p.coerceIn(0f, 1f))
        }
        sceneTransitionOutProgress?.let { p ->
            renderTransitionOverlay(canvas, w, h, scene.transition, p.coerceIn(0f, 1f))
        }

        // 11. Preview-only Vertical / Broadcast Safe-Zone Guides (never burned into exported videos)
        if (showSafeZoneGuide && scene.safeZoneGuide != SafeZoneGuide.NONE) {
            drawSafeZoneGuide(canvas, w, h, scene.safeZoneGuide)
        }
    }

    /**
     * Renders deterministic cinematic transitions for both live preview and MP4 exporter.
     */
    fun renderTransitionOverlay(
        canvas: Canvas,
        w: Float,
        h: Float,
        transition: SceneTransition,
        progress: Float
    ) {
        val p = progress.coerceIn(0f, 1f)
        if (p <= 0.01f || transition == SceneTransition.CUT) return
        when (transition) {
            SceneTransition.CUT -> {}
            SceneTransition.FADE_BLACK -> {
                fillPaint.color = Color.argb((p * 255).toInt(), 8, 10, 16)
                canvas.drawRect(0f, 0f, w, h, fillPaint)
            }
            SceneTransition.CROSS_DISSOLVE -> {
                fillPaint.color = Color.argb((p * 195).toInt(), 20, 26, 40)
                canvas.drawRect(0f, 0f, w, h, fillPaint)
            }
            SceneTransition.SLIDE_LEFT -> {
                val barW = w * p
                fillPaint.color = Color.rgb(12, 16, 26)
                canvas.drawRect(w - barW, 0f, w, h, fillPaint)
                fillPaint.color = Color.rgb(255, 159, 67)
                canvas.drawRect(w - barW, 0f, (w - barW + 6f).coerceAtMost(w), h, fillPaint)
            }
            SceneTransition.ZOOM_IN -> {
                fillPaint.color = Color.argb((p * 220).toInt(), 248, 250, 252)
                canvas.drawRect(0f, 0f, w, h, fillPaint)
            }
        }
    }

    /**
     * Render a standalone character preview (used in Character Factory, Expression Studio, and Action Library).
     */
    fun renderCharacterPreview(
        canvas: Canvas,
        width: Int,
        height: Int,
        character: CharacterModel,
        expression: ExpressionParams,
        pose: BonePose,
        viewAngle: CharacterViewAngle = CharacterViewAngle.FRONT,
        closeUpFace: Boolean = false,
        showRig: Boolean = false,
        prop: SceneProp? = null
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val scale = if (closeUpFace) {
            minOf(w, h) / 115f
        } else {
            minOf(w, h) / 255f
        }
        val anchorX = w / 2f
        val anchorY = if (closeUpFace) h * 1.65f else h * 0.87f

        val joints = SkeletalRigEngine.solveForwardKinematics(
            anchorX = anchorX,
            anchorY = anchorY,
            scale = scale,
            facingRight = viewAngle != CharacterViewAngle.SIDE,
            bodyType = character.bodyType,
            pose = pose
        )

        if (!closeUpFace) {
            fillPaint.color = Color.argb(55, 0, 0, 0)
            canvas.drawOval(
                RectF(anchorX - 42f * scale, anchorY - 8f * scale, anchorX + 42f * scale, anchorY + 8f * scale),
                fillPaint
            )
        }

        drawCharacter(canvas, character, joints, expression, pose, facingRight = true, viewAngle = viewAngle)
        prop?.let {
            drawProp(canvas, joints.handR.x, joints.handR.y, it, scale * 0.72f)
        }
        if (showRig) drawRigOverlay(canvas, joints, isSelected = true)
    }

    private fun drawBackground(
        canvas: Canvas,
        w: Float,
        h: Float,
        bg: BackgroundAsset?,
        bmp: Bitmap?,
        cam: CameraState,
        parallaxDepth: Float
    ) {
        val top = (bg?.topColorHex ?: 0xFF1E293BL).toInt()
        val bot = (bg?.bottomColorHex ?: 0xFF334155L).toInt()
        val isFlatSolid = bmp == null && (top == bot || bg?.category?.equals("Chroma", ignoreCase = true) == true)
        if (isFlatSolid) {
            // Pure flat chroma key screen: 100% uniform, zero gradients/horizon/parallax
            fillPaint.shader = null
            fillPaint.color = top
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            return
        }

        if (bmp != null) {
            val overscale = 1f + parallaxDepth * 0.16f
            val shiftX = -cam.panX * w * (0.28f * parallaxDepth)
            val shiftY = -cam.panY * h * (0.14f * parallaxDepth)
            val srcRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
            val dstRatio = w / h.coerceAtLeast(1f)
            val baseW = if (srcRatio > dstRatio) h * srcRatio else w
            val baseH = if (srcRatio > dstRatio) h else w / srcRatio
            val drawW = baseW * overscale
            val drawH = baseH * overscale
            val dst = RectF(
                (w - drawW) / 2f + shiftX,
                (h - drawH) / 2f + shiftY,
                (w + drawW) / 2f + shiftX,
                (h + drawH) / 2f + shiftY
            )
            canvas.drawBitmap(bmp, null, dst, null)
            return
        }

        // Far Sky / Gradient plane (moves gently against camera pan)
        fillPaint.shader = LinearGradient(0f, 0f, 0f, h, top, bot, Shader.TileMode.CLAMP)
        canvas.drawRect(-w * 0.2f, -h * 0.2f, w * 1.2f, h * 1.2f, fillPaint)
        fillPaint.shader = null

        if (parallaxDepth > 0.05f) {
            // Far plane: drifting soft sky glow / clouds (0.22x speed)
            val farShift = -cam.panX * w * 0.22f * parallaxDepth
            fillPaint.color = Color.argb(34, 255, 255, 255)
            for (i in -1..4) {
                val cx = i * w * 0.34f + farShift
                val cy = h * (0.22f + (i and 1) * 0.09f)
                canvas.drawOval(RectF(cx - w * 0.12f, cy - h * 0.05f, cx + w * 0.12f, cy + h * 0.05f), fillPaint)
            }

            // Mid plane: rolling stylized hills / skyline silhouette (0.52x speed)
            val midShift = -cam.panX * w * 0.52f * parallaxDepth
            val hillColor = darken(bot, 0.72f)
            fillPaint.color = Color.argb(120, Color.red(hillColor), Color.green(hillColor), Color.blue(hillColor))
            val hillPath = Path().apply {
                moveTo(-w * 0.5f, h * 0.85f)
                val step = w * 0.26f
                for (k in -2..8) {
                    val x0 = k * step + midShift
                    val peakH = h * (0.50f + ((k * 37) and 3) * 0.045f)
                    quadTo(x0 + step * 0.5f, peakH, x0 + step, h * 0.74f)
                }
                lineTo(w * 1.6f, h * 1.2f)
                lineTo(-w * 0.5f, h * 1.2f)
                close()
            }
            canvas.drawPath(hillPath, fillPaint)
        }

        // Studio floor plane
        fillPaint.color = Color.argb(46, 0, 0, 0)
        canvas.drawRect(-w * 0.25f, h * 0.74f, w * 1.25f, h * 1.2f, fillPaint)
        strokePaint.color = Color.argb(72, 255, 255, 255)
        strokePaint.strokeWidth = 2f
        canvas.drawLine(-w * 0.25f, h * 0.74f, w * 1.25f, h * 0.74f, strokePaint)
    }

    private fun drawParallaxForegroundSilhouettes(
        canvas: Canvas,
        w: Float,
        h: Float,
        cam: CameraState,
        parallaxDepth: Float
    ) {
        val fgShift = -cam.panX * w * 1.25f * parallaxDepth
        fillPaint.color = Color.argb(58, 10, 14, 22)
        // Left & right soft framing pillars/foliage silhouettes moving fastest
        canvas.drawOval(RectF(-w * 0.14f + fgShift, h * 0.66f, w * 0.10f + fgShift, h * 1.15f), fillPaint)
        canvas.drawOval(RectF(w * 0.90f + fgShift, h * 0.68f, w * 1.14f + fgShift, h * 1.16f), fillPaint)
    }

    private fun drawStyledCaption(
        canvas: Canvas,
        w: Float,
        h: Float,
        dialogue: com.example.msa7.core.DialogueLine,
        speakerName: String,
        timeMs: Long,
        config: CaptionConfig
    ) {
        val rawText = if (speakerName.isNotBlank()) {
            "$speakerName: ${dialogue.text}"
        } else {
            dialogue.text
        }
        val baseSize = (h * 0.046f * config.fontScale.coerceIn(0.7f, 1.6f)).coerceIn(16f, 64f)
        val elapsedFrac = ((timeMs - dialogue.startMs).toFloat() / dialogue.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val popScale = if (config.style == CaptionStyle.CARTOON_POP && elapsedFrac < 0.12f) {
            AnimationMath.applyEasing(elapsedFrac / 0.12f, com.example.msa7.core.EasingCurve.OVERSHOOT).coerceIn(0.75f, 1.15f)
        } else 1f
        val accent = config.accentColorHex.toInt()
        val cy = when (config.position) {
            CaptionPosition.UPPER_THIRD -> h * 0.22f
            CaptionPosition.CENTER -> h * 0.52f
            CaptionPosition.BOTTOM -> h * 0.87f
        }

        textPaint.textSize = baseSize * popScale
        val padX = baseSize * 0.72f
        val boxH = baseSize * 1.55f
        val boxTop = cy - boxH / 2f

        when (config.style) {
            CaptionStyle.NONE -> return
            CaptionStyle.CLASSIC_BOX -> {
                val textW = textPaint.measureText(rawText).coerceAtMost(w * 0.88f)
                fillPaint.color = Color.argb(205, 14, 17, 23)
                canvas.drawRoundRect(
                    RectF(w / 2f - textW / 2f - padX, boxTop, w / 2f + textW / 2f + padX, boxTop + boxH),
                    boxH * 0.25f, boxH * 0.25f, fillPaint
                )
                textPaint.color = Color.WHITE
                canvas.drawText(rawText, w / 2f, boxTop + boxH * 0.66f, textPaint)
            }
            CaptionStyle.CARTOON_POP -> {
                val outline = Paint(textPaint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (baseSize * 0.20f).coerceAtLeast(4f)
                    strokeJoin = Paint.Join.ROUND
                    color = Color.rgb(12, 14, 22)
                }
                val display = rawText.uppercase()
                canvas.drawText(display, w / 2f, cy + baseSize * 0.32f, outline)
                textPaint.color = accent
                canvas.drawText(display, w / 2f, cy + baseSize * 0.32f, textPaint)
            }
            CaptionStyle.KINETIC_KARAOKE -> {
                val words = dialogue.text.split(Regex("\\s+")).filter { it.isNotBlank() }
                if (words.isEmpty()) return
                val activeIdx = (elapsedFrac * words.size).toInt().coerceIn(0, words.lastIndex)
                val fullLine = words.joinToString(" ")
                val totalW = textPaint.measureText(fullLine).coerceAtMost(w * 0.9f)
                fillPaint.color = Color.argb(185, 10, 14, 24)
                canvas.drawRoundRect(
                    RectF(w / 2f - totalW / 2f - padX, boxTop, w / 2f + totalW / 2f + padX, boxTop + boxH),
                    boxH * 0.32f, boxH * 0.32f, fillPaint
                )
                val savedAlign = textPaint.textAlign
                textPaint.textAlign = Paint.Align.LEFT
                var cursorX = w / 2f - totalW / 2f
                val spaceW = textPaint.measureText(" ")
                words.forEachIndexed { idx, word ->
                    val ww = textPaint.measureText(word)
                    if (idx == activeIdx) {
                        fillPaint.color = Color.argb(175, Color.red(accent), Color.green(accent), Color.blue(accent))
                        canvas.drawRoundRect(
                            RectF(cursorX - 6f, boxTop + 6f, cursorX + ww + 6f, boxTop + boxH - 6f),
                            10f, 10f, fillPaint
                        )
                        textPaint.color = Color.rgb(12, 16, 24)
                    } else {
                        textPaint.color = Color.argb(230, 241, 245, 249)
                    }
                    canvas.drawText(word, cursorX, boxTop + boxH * 0.66f, textPaint)
                    cursorX += ww + spaceW
                }
                textPaint.textAlign = savedAlign
            }
            CaptionStyle.MINIMAL_CLEAN -> {
                val shadow = Paint(textPaint).apply {
                    color = Color.argb(185, 0, 0, 0)
                }
                canvas.drawText(rawText, w / 2f + 2f, cy + baseSize * 0.32f + 2f, shadow)
                textPaint.color = Color.WHITE
                canvas.drawText(rawText, w / 2f, cy + baseSize * 0.32f, textPaint)
            }
        }
    }

    private fun drawSafeZoneGuide(canvas: Canvas, w: Float, h: Float, guide: SafeZoneGuide) {
        val dash = android.graphics.DashPathEffect(floatArrayOf(12f, 8f), 0f)
        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            pathEffect = dash
            color = Color.argb(215, 34, 211, 238)
        }
        val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(115, 0, 0, 0)
        }
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 34, 211, 238)
            textSize = (h * 0.032f).coerceIn(13f, 22f)
            isFakeBoldText = true
        }

        when (guide) {
            SafeZoneGuide.NONE -> {}
            SafeZoneGuide.VERTICAL_9_16 -> {
                val cropW = (h * 9f / 16f).coerceAtMost(w)
                val left = (w - cropW) / 2f
                val right = left + cropW
                canvas.drawRect(0f, 0f, left, h, shadePaint)
                canvas.drawRect(right, 0f, w, h, shadePaint)
                canvas.drawRect(left, 0f, right, h, guidePaint)
                // Right-side Reels/TikTok button bar & bottom caption dead-zone
                guidePaint.color = Color.argb(175, 250, 204, 21)
                canvas.drawRect(right - cropW * 0.22f, h * 0.38f, right, h * 0.80f, guidePaint)
                canvas.drawRect(left, h * 0.78f, right, h, guidePaint)
                canvas.drawText("9:16 REELS SAFE", left + 8f, h * 0.06f, lblPaint)
            }
            SafeZoneGuide.TV_16_9 -> {
                // 90% Action-safe & 80% Title-safe
                val ax = w * 0.05f; val ay = h * 0.05f
                val tx = w * 0.10f; val ty = h * 0.10f
                canvas.drawRect(ax, ay, w - ax, h - ay, guidePaint)
                guidePaint.color = Color.argb(195, 250, 204, 21)
                canvas.drawRect(tx, ty, w - tx, h - ty, guidePaint)
                canvas.drawText("TITLE SAFE 80%", tx + 8f, ty + lblPaint.textSize + 4f, lblPaint)
            }
            SafeZoneGuide.SQUARE_1_1 -> {
                val sq = minOf(w, h)
                val left = (w - sq) / 2f
                val right = left + sq
                canvas.drawRect(0f, 0f, left, h, shadePaint)
                canvas.drawRect(right, 0f, w, h, shadePaint)
                canvas.drawRect(left, 0f, right, h, guidePaint)
                canvas.drawText("1:1 SQUARE", left + 8f, h * 0.06f, lblPaint)
            }
        }
    }

    private fun drawCharacter(
        canvas: Canvas,
        c: CharacterModel,
        j: SkeletalRigEngine.RigJoints,
        expr: ExpressionParams,
        pose: BonePose,
        facingRight: Boolean,
        viewAngle: CharacterViewAngle
    ) {
        val skin = c.skinColorHex.toInt()
        val hair = c.hairColorHex.toInt()
        val shirt = c.shirtColorHex.toInt()
        val pants = c.pantsColorHex.toInt()
        val shoes = c.shoesColorHex.toInt()
        val outlineColor = Color.rgb(22, 24, 34)
        val outW = (j.limbThickness * 0.16f).coerceAtLeast(2.2f)
        val dir = if (facingRight) 1f else -1f

        // Back arm
        drawCapsuleLimb(canvas, j.shoulderL, j.elbowL, j.limbThickness * 0.9f, shirt, outlineColor, outW)
        drawCapsuleLimb(canvas, j.elbowL, j.handL, j.limbThickness * 0.78f, skin, outlineColor, outW)
        drawHand(canvas, j.handL, j.limbThickness * 0.56f, skin, outlineColor, outW)

        // Back leg
        drawCapsuleLimb(canvas, j.hipL, j.kneeL, j.limbThickness * 1.1f, pants, outlineColor, outW)
        drawCapsuleLimb(canvas, j.kneeL, j.footL, j.limbThickness * 0.98f, pants, outlineColor, outW)
        drawShoe(canvas, j.footL, j.limbThickness, shoes, outlineColor, outW, dir)

        // Front leg
        drawCapsuleLimb(canvas, j.hipR, j.kneeR, j.limbThickness * 1.12f, pants, outlineColor, outW)
        drawCapsuleLimb(canvas, j.kneeR, j.footR, j.limbThickness * 1.0f, pants, outlineColor, outW)
        drawShoe(canvas, j.footR, j.limbThickness, shoes, outlineColor, outW, dir)

        // Torso
        canvas.save()
        canvas.translate(j.hip.x, j.hip.y)
        canvas.rotate(pose.hipAngle + pose.spineAngle)
        canvas.scale(pose.squashX, pose.squashY)
        val torsoH = kotlin.math.hypot((j.chest.x - j.hip.x).toDouble(), (j.chest.y - j.hip.y).toDouble()).toFloat()
        val torsoRect = RectF(-j.torsoWidth / 2f, -torsoH, j.torsoWidth / 2f, 8f)
        fillPaint.color = shirt
        canvas.drawRoundRect(torsoRect, j.torsoWidth * 0.34f, j.torsoWidth * 0.34f, fillPaint)
        strokePaint.color = outlineColor
        strokePaint.strokeWidth = outW
        canvas.drawRoundRect(torsoRect, j.torsoWidth * 0.34f, j.torsoWidth * 0.34f, strokePaint)
        // Collar / shirt detail
        if (viewAngle != CharacterViewAngle.BACK) {
            fillPaint.color = Color.argb(40, 0, 0, 0)
            val collar = Path().apply {
                moveTo(-j.torsoWidth * 0.22f, -torsoH)
                lineTo(0f, -torsoH + j.torsoWidth * 0.28f)
                lineTo(j.torsoWidth * 0.22f, -torsoH)
                close()
            }
            canvas.drawPath(collar, fillPaint)
        }
        canvas.restore()

        // Neck
        drawCapsuleLimb(canvas, j.chest, j.neck, j.limbThickness * 0.92f, skin, outlineColor, outW)

        // Front arm
        drawCapsuleLimb(canvas, j.shoulderR, j.elbowR, j.limbThickness * 0.94f, shirt, outlineColor, outW)
        drawCapsuleLimb(canvas, j.elbowR, j.handR, j.limbThickness * 0.8f, skin, outlineColor, outW)
        drawHand(canvas, j.handR, j.limbThickness * 0.58f, skin, outlineColor, outW)

        // Head + Hair + Full Facial Rig
        canvas.save()
        canvas.translate(j.headCenter.x, j.headCenter.y)
        canvas.rotate((pose.hipAngle + pose.spineAngle + pose.headAngle) * dir)
        val r = j.headRadius

        // Back hair for long/ponytail
        if (c.hairStyle == HairStyle.LONG || c.hairStyle == HairStyle.PONYTAIL || c.hairStyle == HairStyle.HIJAB) {
            fillPaint.color = hair
            if (c.hairStyle == HairStyle.PONYTAIL) {
                canvas.drawOval(RectF(-r * 1.38f * dir, -r * 0.45f, -r * 0.52f * dir, r * 0.85f), fillPaint)
            } else {
                canvas.drawRoundRect(RectF(-r * 1.08f, -r * 0.95f, r * 1.08f, r * 1.25f), r * 0.45f, r * 0.45f, fillPaint)
            }
        }

        // Ears
        fillPaint.color = skin
        strokePaint.color = outlineColor
        strokePaint.strokeWidth = outW
        canvas.drawCircle(-r * 0.98f, r * 0.08f, r * 0.2f, fillPaint)
        canvas.drawCircle(-r * 0.98f, r * 0.08f, r * 0.2f, strokePaint)
        canvas.drawCircle(r * 0.98f, r * 0.08f, r * 0.2f, fillPaint)
        canvas.drawCircle(r * 0.98f, r * 0.08f, r * 0.2f, strokePaint)

        // Head silhouette
        fillPaint.color = skin
        val headRect = RectF(-r, -r * 1.04f, r, r * 1.04f)
        canvas.drawOval(headRect, fillPaint)
        strokePaint.color = outlineColor
        strokePaint.strokeWidth = outW
        canvas.drawOval(headRect, strokePaint)

        // Forehead shadow for dramatic/angry/sad expressions
        if (expr.showShadowForehead) {
            fillPaint.color = Color.argb(95, 20, 18, 45)
            canvas.drawArc(headRect, 180f, 180f, true, fillPaint)
        }

        // Face features (skip if BACK view)
        if (viewAngle != CharacterViewAngle.BACK) {
            val viewShiftX = when (viewAngle) {
                CharacterViewAngle.THREE_QUARTER -> r * 0.14f * dir
                CharacterViewAngle.SIDE -> r * 0.28f * dir
                else -> 0f
            }
            canvas.save()
            canvas.translate(viewShiftX, 0f)
            drawFace(canvas, r, c, expr, outlineColor, outW)
            canvas.restore()
        }

        // Top Hair
        drawHair(canvas, r, c.hairStyle, hair, outlineColor, outW)

        // Anger Vein / Sweat Drop / Sparkle VFX on head
        if (expr.showAngerVein) {
            strokePaint.color = Color.rgb(239, 68, 68)
            strokePaint.strokeWidth = outW * 1.3f
            val vx = r * 0.56f; val vy = -r * 0.52f; val vr = r * 0.16f
            canvas.drawArc(RectF(vx - vr, vy - vr, vx, vy), 0f, 90f, false, strokePaint)
            canvas.drawArc(RectF(vx, vy - vr, vx + vr, vy), 90f, 90f, false, strokePaint)
            canvas.drawArc(RectF(vx - vr, vy, vx, vy + vr), 270f, 90f, false, strokePaint)
            canvas.drawArc(RectF(vx, vy, vx + vr, vy + vr), 180f, 90f, false, strokePaint)
        }
        if (expr.showSweatDrop) {
            val sx = -r * 0.72f; val sy = -r * 0.42f
            val drop = Path().apply {
                moveTo(sx, sy - r * 0.22f)
                quadTo(sx + r * 0.16f, sy + r * 0.08f, sx, sy + r * 0.14f)
                quadTo(sx - r * 0.16f, sy + r * 0.08f, sx, sy - r * 0.22f)
                close()
            }
            fillPaint.color = Color.rgb(56, 189, 248)
            canvas.drawPath(drop, fillPaint)
            strokePaint.color = outlineColor
            strokePaint.strokeWidth = outW * 0.65f
            canvas.drawPath(drop, strokePaint)
        }
        if (expr.showSparkle) {
            fillPaint.color = Color.rgb(250, 204, 21)
            drawStarSparkle(canvas, r * 0.85f, -r * 0.7f, r * 0.2f)
            drawStarSparkle(canvas, -r * 0.88f, -r * 0.55f, r * 0.13f)
        }

        canvas.restore()
    }

    private fun drawFace(
        canvas: Canvas,
        r: Float,
        c: CharacterModel,
        expr: ExpressionParams,
        outlineColor: Int,
        outW: Float
    ) {
        val eyeY = -r * 0.08f
        val eyeSep = r * 0.36f
        val eyeR = r * 0.17f * c.eyeScale

        // Blush cheeks
        if (expr.cheekBlush > 0.05f) {
            fillPaint.color = Color.argb((expr.cheekBlush.coerceIn(0f, 1f) * 165).toInt(), 244, 63, 94)
            canvas.drawOval(RectF(-r * 0.68f, r * 0.12f, -r * 0.26f, r * 0.36f), fillPaint)
            canvas.drawOval(RectF(r * 0.26f, r * 0.12f, r * 0.68f, r * 0.36f), fillPaint)
        }

        // Tears
        if (expr.showTears) {
            fillPaint.color = Color.argb(215, 56, 189, 248)
            val tearH = if (expr.heavyTears) r * 0.72f else r * 0.26f
            canvas.drawRoundRect(RectF(-eyeSep - eyeR * 0.35f, eyeY + eyeR * 0.6f, -eyeSep + eyeR * 0.35f, eyeY + eyeR * 0.6f + tearH), 8f, 8f, fillPaint)
            canvas.drawRoundRect(RectF(eyeSep - eyeR * 0.35f, eyeY + eyeR * 0.6f, eyeSep + eyeR * 0.35f, eyeY + eyeR * 0.6f + tearH), 8f, 8f, fillPaint)
        }

        // Eyes (left & right independently for asymmetry!)
        drawSingleEye(canvas, -eyeSep, eyeY, eyeR, expr.leftEyeOpen, expr.pupilX, expr.pupilY, expr.pupilSize, c.eyeColorHex.toInt(), outlineColor, outW, expr.showDizzySpirals)
        drawSingleEye(canvas, eyeSep, eyeY, eyeR, expr.rightEyeOpen, expr.pupilX, expr.pupilY, expr.pupilSize, c.eyeColorHex.toInt(), outlineColor, outW, expr.showDizzySpirals)

        // Eyebrows (independent left/right height and tilt!)
        strokePaint.color = c.hairColorHex.toInt()
        strokePaint.strokeWidth = (r * 0.11f).coerceAtLeast(3f)
        val browY = eyeY - eyeR * 1.45f
        val lbY = browY - expr.leftBrowHeight * r * 0.24f
        val rbY = browY - expr.rightBrowHeight * r * 0.24f
        val lbTilt = expr.leftBrowAngle * r * 0.18f
        val rbTilt = expr.rightBrowAngle * r * 0.18f
        canvas.drawLine(-eyeSep - eyeR * 1.05f, lbY - lbTilt, -eyeSep + eyeR * 1.05f, lbY + lbTilt, strokePaint)
        canvas.drawLine(eyeSep - eyeR * 1.05f, rbY + rbTilt, eyeSep + eyeR * 1.05f, rbY - rbTilt, strokePaint)

        // Nose
        val noseR = r * 0.13f * c.noseScale
        fillPaint.color = darken(c.skinColorHex.toInt(), 0.9f)
        strokePaint.color = outlineColor
        strokePaint.strokeWidth = outW * 0.85f
        val noseRect = RectF(-noseR, r * 0.04f, noseR, r * 0.04f + noseR * 1.65f)
        canvas.drawOval(noseRect, fillPaint)
        canvas.drawArc(noseRect, -30f, 240f, false, strokePaint)

        // Glasses
        if (c.hasGlasses) {
            strokePaint.color = Color.rgb(30, 35, 50)
            strokePaint.strokeWidth = outW * 1.25f
            val gR = eyeR * 1.45f
            canvas.drawCircle(-eyeSep, eyeY, gR, strokePaint)
            canvas.drawCircle(eyeSep, eyeY, gR, strokePaint)
            canvas.drawLine(-eyeSep + gR, eyeY, eyeSep - gR, eyeY, strokePaint)
        }

        // Facial Hair (moustache / beard / goatee)
        val fhColor = c.hairColorHex.toInt()
        when (c.facialHair) {
            FacialHairStyle.MOUSTACHE -> {
                fillPaint.color = fhColor
                val mPath = Path().apply {
                    moveTo(-r * 0.42f, r * 0.46f)
                    quadTo(-r * 0.18f, r * 0.28f, 0f, r * 0.36f)
                    quadTo(r * 0.18f, r * 0.28f, r * 0.42f, r * 0.46f)
                    quadTo(r * 0.22f, r * 0.56f, 0f, r * 0.44f)
                    quadTo(-r * 0.22f, r * 0.56f, -r * 0.42f, r * 0.46f)
                    close()
                }
                canvas.drawPath(mPath, fillPaint)
            }
            FacialHairStyle.FULL_BEARD -> {
                fillPaint.color = fhColor
                canvas.drawArc(RectF(-r * 0.85f, r * 0.18f, r * 0.85f, r * 1.08f), 0f, 180f, true, fillPaint)
            }
            FacialHairStyle.GOATEE -> {
                fillPaint.color = fhColor
                canvas.drawOval(RectF(-r * 0.26f, r * 0.62f, r * 0.26f, r * 0.98f), fillPaint)
            }
            FacialHairStyle.STUBBLE -> {
                fillPaint.color = Color.argb(65, Color.red(fhColor), Color.green(fhColor), Color.blue(fhColor))
                canvas.drawArc(RectF(-r * 0.78f, r * 0.28f, r * 0.78f, r * 1.0f), 10f, 160f, true, fillPaint)
            }
            FacialHairStyle.NONE -> {}
        }

        // Mouth & Viseme
        drawMouth(canvas, 0f, r * 0.52f + expr.jawDrop * r * 0.12f, r * 0.38f, expr, outlineColor, outW)
    }

    private fun drawSingleEye(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        openness: Float,
        px: Float,
        py: Float,
        pupilScale: Float,
        irisColor: Int,
        outlineColor: Int,
        outW: Float,
        dizzy: Boolean
    ) {
        if (dizzy) {
            strokePaint.color = outlineColor
            strokePaint.strokeWidth = outW
            canvas.drawCircle(cx, cy, r * 0.85f, strokePaint)
            canvas.drawCircle(cx, cy, r * 0.45f, strokePaint)
            canvas.drawPoint(cx, cy, strokePaint)
            return
        }
        if (openness <= 0.16f) {
            strokePaint.color = outlineColor
            strokePaint.strokeWidth = outW * 1.25f
            canvas.drawArc(RectF(cx - r, cy - r * 0.55f, cx + r, cy + r * 0.55f), 10f, 160f, false, strokePaint)
            return
        }
        val rh = r * openness.coerceIn(0.25f, 1.38f)
        val eyeRect = RectF(cx - r, cy - rh, cx + r, cy + rh)
        fillPaint.color = Color.WHITE
        canvas.drawOval(eyeRect, fillPaint)
        strokePaint.color = outlineColor
        strokePaint.strokeWidth = outW * 0.9f
        canvas.drawOval(eyeRect, strokePaint)

        // Pupil clipped inside sclera
        canvas.save()
        val clip = Path().apply { addOval(eyeRect, Path.Direction.CW) }
        canvas.clipPath(clip)
        val pr = (r * 0.46f * pupilScale).coerceIn(r * 0.18f, r * 0.72f)
        val pCx = cx + px * r * 0.38f
        val pCy = cy + py * r * 0.32f
        fillPaint.color = irisColor
        canvas.drawCircle(pCx, pCy, pr, fillPaint)
        fillPaint.color = Color.BLACK
        canvas.drawCircle(pCx, pCy, pr * 0.58f, fillPaint)
        // Specular catchlight
        fillPaint.color = Color.WHITE
        canvas.drawCircle(pCx - pr * 0.28f, pCy - pr * 0.28f, pr * 0.24f, fillPaint)
        canvas.restore()
    }

    private fun drawMouth(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        halfW: Float,
        expr: ExpressionParams,
        outlineColor: Int,
        outW: Float
    ) {
        val w = halfW * expr.mouthShape.width
        val open = maxOf(expr.mouthOpen, expr.mouthShape.openness * 0.85f).coerceIn(0f, 1f)
        val curve = expr.mouthCurve * halfW * 0.65f

        if (open < 0.12f) {
            val path = Path().apply {
                moveTo(cx - w, cy)
                quadTo(cx, cy + curve, cx + w, cy)
            }
            strokePaint.color = outlineColor
            strokePaint.strokeWidth = outW * 1.25f
            canvas.drawPath(path, strokePaint)
            return
        }

        val h = halfW * (0.32f + open * 0.82f)
        val mRect = RectF(cx - w, cy - h * 0.35f, cx + w, cy + h * 0.88f)
        fillPaint.color = Color.rgb(122, 26, 40)
        if (expr.mouthShape == VisemeShape.ROUNDED) {
            canvas.drawOval(mRect, fillPaint)
            strokePaint.color = outlineColor; strokePaint.strokeWidth = outW
            canvas.drawOval(mRect, strokePaint)
        } else {
            val path = Path().apply {
                moveTo(cx - w, cy - curve * 0.22f)
                quadTo(cx, cy + curve * 0.3f, cx + w, cy - curve * 0.22f)
                quadTo(cx, cy + h + curve * 0.45f, cx - w, cy - curve * 0.22f)
                close()
            }
            canvas.drawPath(path, fillPaint)
            // Upper teeth bar for grinning / shouting / talking
            if (expr.mouthShape == VisemeShape.TEETH_VISIBLE || expr.mouthShape == VisemeShape.SHOUTING || expr.mouthShape == VisemeShape.LAUGHING || expr.mouthShape == VisemeShape.UPPER_TEETH) {
                fillPaint.color = Color.WHITE
                canvas.save()
                canvas.clipPath(path)
                canvas.drawRect(cx - w, cy - h * 0.25f, cx + w, cy + h * 0.22f, fillPaint)
                canvas.restore()
            }
            // Tongue
            if (expr.mouthShape == VisemeShape.TONGUE_VISIBLE || expr.mouthShape == VisemeShape.LAUGHING || expr.mouthShape == VisemeShape.WIDE_OPEN) {
                fillPaint.color = Color.rgb(244, 114, 148)
                canvas.save()
                canvas.clipPath(path)
                canvas.drawOval(RectF(cx - w * 0.55f, cy + h * 0.42f, cx + w * 0.55f, cy + h * 1.15f), fillPaint)
                canvas.restore()
            }
            strokePaint.color = outlineColor
            strokePaint.strokeWidth = outW
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun drawHair(canvas: Canvas, r: Float, style: HairStyle, color: Int, outline: Int, outW: Float) {
        if (style == HairStyle.BALD) return
        fillPaint.color = color
        strokePaint.color = outline
        strokePaint.strokeWidth = outW
        when (style) {
            HairStyle.SHORT -> {
                val p = Path().apply {
                    moveTo(-r * 1.02f, -r * 0.1f)
                    arcTo(RectF(-r * 1.04f, -r * 1.14f, r * 1.04f, r * 0.55f), 180f, 180f, false)
                    quadTo(r * 0.5f, -r * 0.55f, 0f, -r * 0.48f)
                    quadTo(-r * 0.55f, -r * 0.6f, -r * 1.02f, -r * 0.1f)
                    close()
                }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            HairStyle.SPIKY -> {
                val p = Path().apply {
                    moveTo(-r * 1.05f, -r * 0.15f)
                    lineTo(-r * 1.2f, -r * 0.72f); lineTo(-r * 0.65f, -r * 0.85f)
                    lineTo(-r * 0.5f, -r * 1.38f); lineTo(0f, -r * 1.02f)
                    lineTo(r * 0.45f, -r * 1.35f); lineTo(r * 0.7f, -r * 0.82f)
                    lineTo(r * 1.22f, -r * 0.68f); lineTo(r * 1.02f, -r * 0.15f)
                    quadTo(0f, -r * 0.65f, -r * 1.05f, -r * 0.15f)
                    close()
                }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            HairStyle.CURLY -> {
                for (i in 0..6) {
                    val ang = Math.toRadians((185 + i * 28).toDouble())
                    val cx = cos(ang).toFloat() * r * 0.92f
                    val cy = sin(ang).toFloat() * r * 0.88f - r * 0.15f
                    canvas.drawCircle(cx, cy, r * 0.34f, fillPaint)
                    canvas.drawCircle(cx, cy, r * 0.34f, strokePaint)
                }
            }
            HairStyle.BOB, HairStyle.LONG, HairStyle.PONYTAIL -> {
                canvas.drawArc(RectF(-r * 1.08f, -r * 1.15f, r * 1.08f, r * 0.4f), 180f, 180f, true, fillPaint)
                canvas.drawArc(RectF(-r * 1.08f, -r * 1.15f, r * 1.08f, r * 0.4f), 180f, 180f, false, strokePaint)
            }
            HairStyle.HIJAB -> {
                canvas.drawArc(RectF(-r * 1.15f, -r * 1.18f, r * 1.15f, r * 0.6f), 180f, 180f, true, fillPaint)
                canvas.drawArc(RectF(-r * 1.15f, -r * 1.18f, r * 1.15f, r * 0.6f), 180f, 180f, false, strokePaint)
            }
            HairStyle.CAP -> {
                canvas.drawArc(RectF(-r * 1.08f, -r * 1.2f, r * 1.08f, r * 0.25f), 180f, 180f, true, fillPaint)
                canvas.drawRoundRect(RectF(-r * 0.1f, -r * 0.56f, r * 1.48f, -r * 0.34f), 10f, 10f, fillPaint)
                canvas.drawArc(RectF(-r * 1.08f, -r * 1.2f, r * 1.08f, r * 0.25f), 180f, 180f, false, strokePaint)
            }
            HairStyle.BALD -> {}
        }
    }

    private fun drawCapsuleLimb(canvas: Canvas, a: PointF, b: PointF, thick: Float, color: Int, outline: Int, outW: Float) {
        strokePaint.color = outline
        strokePaint.strokeWidth = thick + outW * 2f
        canvas.drawLine(a.x, a.y, b.x, b.y, strokePaint)
        strokePaint.color = color
        strokePaint.strokeWidth = thick
        canvas.drawLine(a.x, a.y, b.x, b.y, strokePaint)
    }

    private fun drawHand(canvas: Canvas, p: PointF, r: Float, color: Int, outline: Int, outW: Float) {
        fillPaint.color = color
        canvas.drawCircle(p.x, p.y, r, fillPaint)
        strokePaint.color = outline
        strokePaint.strokeWidth = outW * 0.85f
        canvas.drawCircle(p.x, p.y, r, strokePaint)
    }

    private fun drawShoe(canvas: Canvas, p: PointF, thick: Float, color: Int, outline: Int, outW: Float, dir: Float) {
        val rect = if (dir > 0) {
            RectF(p.x - thick * 0.55f, p.y - thick * 0.35f, p.x + thick * 1.1f, p.y + thick * 0.45f)
        } else {
            RectF(p.x - thick * 1.1f, p.y - thick * 0.35f, p.x + thick * 0.55f, p.y + thick * 0.45f)
        }
        fillPaint.color = color
        canvas.drawRoundRect(rect, thick * 0.4f, thick * 0.4f, fillPaint)
        strokePaint.color = outline
        strokePaint.strokeWidth = outW * 0.9f
        canvas.drawRoundRect(rect, thick * 0.4f, thick * 0.4f, strokePaint)
    }

    private fun drawProp(canvas: Canvas, x: Float, y: Float, prop: SceneProp, baseScale: Float) {
        val s = prop.scale * baseScale * 34f
        val col = prop.colorHex.toInt()
        val out = Color.rgb(20, 22, 32)
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(prop.rotation)
        strokePaint.color = out; strokePaint.strokeWidth = (s * 0.08f).coerceAtLeast(2f)
        fillPaint.color = col
        when (prop.kind) {
            PropKind.PHONE -> {
                val r = RectF(-s * 0.25f, -s * 0.46f, s * 0.25f, s * 0.46f)
                canvas.drawRoundRect(r, 6f, 6f, fillPaint); canvas.drawRoundRect(r, 6f, 6f, strokePaint)
                fillPaint.color = Color.rgb(56, 189, 248)
                canvas.drawRect(-s * 0.18f, -s * 0.34f, s * 0.18f, s * 0.26f, fillPaint)
            }
            PropKind.COFFEE_CUP -> {
                val r = RectF(-s * 0.3f, -s * 0.35f, s * 0.3f, s * 0.35f)
                fillPaint.color = Color.rgb(248, 250, 252)
                canvas.drawRoundRect(r, 6f, 6f, fillPaint); canvas.drawRoundRect(r, 6f, 6f, strokePaint)
                canvas.drawArc(RectF(s * 0.18f, -s * 0.2f, s * 0.52f, s * 0.2f), -90f, 180f, false, strokePaint)
            }
            PropKind.BAG -> {
                val r = RectF(-s * 0.55f, -s * 0.35f, s * 0.55f, s * 0.4f)
                canvas.drawRoundRect(r, 10f, 10f, fillPaint); canvas.drawRoundRect(r, 10f, 10f, strokePaint)
                canvas.drawArc(RectF(-s * 0.24f, -s * 0.65f, s * 0.24f, -s * 0.25f), 180f, 180f, false, strokePaint)
            }
            PropKind.BOOK -> {
                val r = RectF(-s * 0.42f, -s * 0.55f, s * 0.42f, s * 0.55f)
                canvas.drawRoundRect(r, 5f, 5f, fillPaint); canvas.drawRoundRect(r, 5f, 5f, strokePaint)
            }
            PropKind.CHAIR -> {
                canvas.drawRect(-s * 0.6f, -s * 0.1f, s * 0.6f, s * 0.15f, fillPaint)
                canvas.drawRect(-s * 0.6f, -s * 1.15f, -s * 0.4f, s * 0.9f, fillPaint)
                canvas.drawRect(s * 0.4f, s * 0.15f, s * 0.6f, s * 0.9f, fillPaint)
                canvas.drawRect(-s * 0.6f, -s * 1.15f, -s * 0.4f, s * 0.9f, strokePaint)
            }
            PropKind.SOFA -> {
                val base = RectF(-s * 1.4f, -s * 0.25f, s * 1.4f, s * 0.5f)
                val back = RectF(-s * 1.4f, -s * 0.95f, s * 1.4f, -s * 0.15f)
                canvas.drawRoundRect(back, 14f, 14f, fillPaint); canvas.drawRoundRect(back, 14f, 14f, strokePaint)
                canvas.drawRoundRect(base, 14f, 14f, fillPaint); canvas.drawRoundRect(base, 14f, 14f, strokePaint)
            }
            PropKind.BOX -> {
                fillPaint.color = Color.rgb(194, 142, 85)
                val r = RectF(-s * 0.6f, -s * 0.55f, s * 0.6f, s * 0.55f)
                canvas.drawRect(r, fillPaint); canvas.drawRect(r, strokePaint)
            }
            PropKind.DOOR -> {
                fillPaint.color = Color.rgb(120, 72, 42)
                val r = RectF(-s * 0.7f, -s * 1.9f, s * 0.7f, s * 0.6f)
                canvas.drawRect(r, fillPaint); canvas.drawRect(r, strokePaint)
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawCircle(s * 0.42f, -s * 0.65f, s * 0.1f, fillPaint)
            }
            PropKind.LANTERN -> {
                fillPaint.color = Color.rgb(251, 191, 36)
                canvas.drawRoundRect(RectF(-s * 0.35f, -s * 0.5f, s * 0.35f, s * 0.4f), 10f, 10f, fillPaint)
                canvas.drawRoundRect(RectF(-s * 0.35f, -s * 0.5f, s * 0.35f, s * 0.4f), 10f, 10f, strokePaint)
            }
            PropKind.BALL -> {
                canvas.drawCircle(0f, 0f, s * 0.48f, fillPaint); canvas.drawCircle(0f, 0f, s * 0.48f, strokePaint)
            }
            PropKind.GUITAR -> {
                fillPaint.color = Color.rgb(180, 105, 50)
                canvas.drawCircle(0f, s * 0.25f, s * 0.45f, fillPaint); canvas.drawCircle(0f, s * 0.25f, s * 0.45f, strokePaint)
                canvas.drawRect(-s * 0.08f, -s * 1.1f, s * 0.08f, s * 0.0f, fillPaint)
            }
            PropKind.LAPTOP -> {
                fillPaint.color = Color.rgb(71, 85, 105)
                canvas.drawRect(-s * 0.62f, -s * 0.4f, s * 0.62f, s * 0.28f, fillPaint)
                canvas.drawRect(-s * 0.62f, -s * 0.4f, s * 0.62f, s * 0.28f, strokePaint)
                fillPaint.color = Color.rgb(34, 211, 238)
                canvas.drawRect(-s * 0.52f, -s * 0.32f, s * 0.52f, s * 0.2f, fillPaint)
            }
        }
        canvas.restore()
    }

    private fun drawRigOverlay(canvas: Canvas, j: SkeletalRigEngine.RigJoints, isSelected: Boolean) {
        val boneColor = if (isSelected) Color.rgb(34, 211, 238) else Color.argb(145, 34, 211, 238)
        strokePaint.color = boneColor
        strokePaint.strokeWidth = 3.2f
        val links = listOf(
            j.hip to j.chest, j.chest to j.neck, j.neck to j.headCenter,
            j.chest to j.shoulderL, j.shoulderL to j.elbowL, j.elbowL to j.handL,
            j.chest to j.shoulderR, j.shoulderR to j.elbowR, j.elbowR to j.handR,
            j.hip to j.hipL, j.hipL to j.kneeL, j.kneeL to j.footL,
            j.hip to j.hipR, j.hipR to j.kneeR, j.kneeR to j.footR
        )
        links.forEach { (a, b) -> canvas.drawLine(a.x, a.y, b.x, b.y, strokePaint) }

        val fkPts = listOf(j.hip, j.chest, j.headCenter, j.elbowL, j.elbowR, j.kneeL, j.kneeR)
        fkPts.forEach { p ->
            fillPaint.color = if (isSelected) Color.rgb(255, 159, 67) else boneColor
            canvas.drawCircle(p.x, p.y, 6f, fillPaint)
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 1.6f
            canvas.drawCircle(p.x, p.y, 6f, strokePaint)
        }

        // Larger cyan/gold IK End-Effector drag handles on hands & feet
        val ikHandles = listOf(j.handL, j.handR, j.footL, j.footR)
        ikHandles.forEach { p ->
            if (isSelected) {
                fillPaint.color = Color.argb(80, 34, 211, 238)
                canvas.drawCircle(p.x, p.y, 16f, fillPaint)
                strokePaint.color = Color.rgb(34, 211, 238)
                strokePaint.strokeWidth = 2.6f
                canvas.drawCircle(p.x, p.y, 14f, strokePaint)
            }
            fillPaint.color = if (isSelected) Color.rgb(255, 159, 67) else boneColor
            canvas.drawCircle(p.x, p.y, 8f, fillPaint)
        }
    }

    private fun drawCelFrame(canvas: Canvas, frame: CelFrame, w: Float, h: Float, globalAlpha: Float, tint: Int?) {
        frame.layers.filter { it.visible }.forEach { layer ->
            val layerAlpha = (layer.opacity * globalAlpha).coerceIn(0f, 1f)
            layer.strokes.forEach { st ->
                if (st.points.isEmpty()) return@forEach
                val c = tint ?: st.colorArgb.toInt()
                strokePaint.color = Color.argb((st.alpha * layerAlpha * 255).toInt(), Color.red(c), Color.green(c), Color.blue(c))
                strokePaint.strokeWidth = st.strokeWidth * (minOf(w, h) / 400f).coerceAtLeast(0.6f)
                when (st.tool) {
                    DrawingTool.LINE -> {
                        val p0 = st.points.first(); val p1 = st.points.last()
                        canvas.drawLine(p0.x * w, p0.y * h, p1.x * w, p1.y * h, strokePaint)
                    }
                    DrawingTool.RECT -> {
                        val p0 = st.points.first(); val p1 = st.points.last()
                        canvas.drawRect(p0.x * w, p0.y * h, p1.x * w, p1.y * h, strokePaint)
                    }
                    DrawingTool.CIRCLE -> {
                        val p0 = st.points.first(); val p1 = st.points.last()
                        val rx = abs(p1.x - p0.x) * w; val ry = abs(p1.y - p0.y) * h
                        canvas.drawOval(RectF(p0.x * w - rx, p0.y * h - ry, p0.x * w + rx, p0.y * h + ry), strokePaint)
                    }
                    DrawingTool.ERASER -> {
                        // Rendered subtly when previewed; inside DrawingEngine eraser removes strokes
                    }
                    else -> {
                        val path = Path().apply {
                            moveTo(st.points[0].x * w, st.points[0].y * h)
                            for (i in 1 until st.points.size) {
                                lineTo(st.points[i].x * w, st.points[i].y * h)
                            }
                        }
                        canvas.drawPath(path, strokePaint)
                    }
                }
            }
        }
    }

    private fun drawWeatherFx(canvas: Canvas, w: Float, h: Float, fx: WeatherFx, timeMs: Long) {
        val t = timeMs / 1000f
        when (fx) {
            WeatherFx.NONE -> {}
            WeatherFx.RAIN -> {
                strokePaint.color = Color.argb(150, 147, 197, 253)
                strokePaint.strokeWidth = 2.4f
                for (i in 0 until 38) {
                    val x = ((i * 97f + t * 140f) % w)
                    val y = ((i * 53f + t * 520f) % h)
                    canvas.drawLine(x, y, x - 12f, y + 30f, strokePaint)
                }
            }
            WeatherFx.SNOW -> {
                fillPaint.color = Color.argb(210, 241, 245, 249)
                for (i in 0 until 32) {
                    val x = ((i * 113f + sin(t + i) * 35f + w) % w)
                    val y = ((i * 67f + t * 90f) % h)
                    canvas.drawCircle(x, y, (3f + (i % 4) * 1.6f), fillPaint)
                }
            }
            WeatherFx.DUST -> {
                fillPaint.color = Color.argb(110, 253, 224, 71)
                for (i in 0 until 24) {
                    val x = ((i * 131f + t * 24f) % w)
                    val y = ((i * 89f + sin(t * 0.7f + i) * 28f + h) % h)
                    canvas.drawCircle(x, y, (2.5f + (i % 3) * 1.8f), fillPaint)
                }
            }
            WeatherFx.SMOKE -> {
                for (i in 0 until 8) {
                    fillPaint.color = Color.argb(45, 203, 213, 225)
                    val x = ((i * w / 6f + t * 35f) % (w + 180f)) - 90f
                    val y = h * 0.72f + sin(t + i) * 18f
                    canvas.drawCircle(x, y, 80f + (i % 3) * 24f, fillPaint)
                }
            }
            WeatherFx.SPARKLES -> {
                fillPaint.color = Color.argb(220, 250, 204, 21)
                for (i in 0 until 14) {
                    val x = (i * 149f) % w
                    val y = ((i * 97f + sin(t * 1.4f + i) * 25f) % h).coerceAtLeast(20f)
                    val sz = 5f + abs(sin(t * 3f + i)) * 9f
                    drawStarSparkle(canvas, x, y, sz)
                }
            }
            WeatherFx.IMPACT_LINES -> {
                strokePaint.color = Color.argb(120, 255, 255, 255)
                strokePaint.strokeWidth = 3f
                val cx = w / 2f; val cy = h / 2f
                val outer = maxOf(w, h) * 0.78f
                val inner = minOf(w, h) * 0.34f + sin(t * 16f) * 18f
                for (i in 0 until 20) {
                    val ang = i * (2f * PI.toFloat() / 20f) + sin(t * 2f) * 0.03f
                    canvas.drawLine(
                        cx + cos(ang) * inner, cy + sin(ang) * inner,
                        cx + cos(ang) * outer, cy + sin(ang) * outer,
                        strokePaint
                    )
                }
            }
        }
    }

    private fun drawStarSparkle(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.28f, cy - r * 0.28f)
            lineTo(cx + r, cy)
            lineTo(cx + r * 0.28f, cy + r * 0.28f)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.28f, cy + r * 0.28f)
            lineTo(cx - r, cy)
            lineTo(cx - r * 0.28f, cy - r * 0.28f)
            close()
        }
        canvas.drawPath(p, fillPaint)
    }

    private fun darken(color: Int, factor: Float): Int = Color.argb(
        Color.alpha(color),
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )
}
