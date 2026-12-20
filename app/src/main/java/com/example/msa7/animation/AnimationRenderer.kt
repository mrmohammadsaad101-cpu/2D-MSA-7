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
import com.example.msa7.core.BodyBuild
import com.example.msa7.core.BrowStyle
import com.example.msa7.core.CharacterTraits
import com.example.msa7.core.EarStyle
import com.example.msa7.core.EyeShape
import com.example.msa7.core.GenderPresentation
import com.example.msa7.core.HeadAccessory
import com.example.msa7.core.HeadShape
import com.example.msa7.core.MouthBaseStyle
import com.example.msa7.core.NeckAccessory
import com.example.msa7.core.NoseStyle
import com.example.msa7.core.OutfitStyle
import com.example.msa7.core.PantsStyle
import com.example.msa7.core.ShirtPattern
import com.example.msa7.core.ShoeStyle
import com.example.msa7.core.VisemeShape
import com.example.msa7.core.WeatherFx
import com.example.msa7.expressions.ExpressionLibrary
import com.example.msa7.rigging.SkeletalRigEngine
import com.example.msa7.storage.CharacterTraitsStore
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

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
        val orderedChars = scene.characters
            .filter { "CHAR:${it.characterId}" !in scene.hiddenTracks }
            .sortedBy { it.zOrder }
        val activeDialogue = if ("DLG" in scene.mutedTracks || "DLG" in scene.hiddenTracks) null
            else scene.dialogue.firstOrNull { timeMs in it.startMs..(it.startMs + it.durationMs) }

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
                if (!facingRight || inst.flipVertical) {
                    canvas.scale(if (!facingRight) -1f else 1f, if (inst.flipVertical) -1f else 1f)
                    if (inst.flipVertical) canvas.translate(0f, bmpH)
                }
                canvas.rotate(pose.spineAngle * 0.4f)
                canvas.drawBitmap(
                    importedBmp,
                    null,
                    RectF(-bmpW / 2f, -bmpH, bmpW / 2f, 0f),
                    null
                )
                canvas.restore()
            } else {
                if (inst.flipVertical) {
                    canvas.save()
                    canvas.translate(posX, posY - 105f * stageScale * inst.scale)
                    canvas.scale(1f, -1f)
                    canvas.translate(-posX, -(posY - 105f * stageScale * inst.scale))
                    drawCharacter(canvas, charModel, joints, expr, pose, facingRight, CharacterViewAngle.FRONT)
                    canvas.restore()
                } else {
                    drawCharacter(canvas, charModel, joints, expr, pose, facingRight, CharacterViewAngle.FRONT)
                }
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
        val celFrames = if ("CEL" in scene.hiddenTracks) emptyList() else scene.celFrames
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

        // 11. Preview-only Vertical / Broadcast Safe-Zone Guides & Alignment Grid (never burned into exported videos)
        if (showSafeZoneGuide && scene.safeZoneGuide != SafeZoneGuide.NONE) {
            drawSafeZoneGuide(canvas, w, h, scene.safeZoneGuide)
        }
        if (showSafeZoneGuide && scene.showGrid) {
            drawAlignmentGrid(canvas, w, h)
        }
    }

    private fun drawAlignmentGrid(canvas: Canvas, w: Float, h: Float) {
        val gPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.argb(65, 255, 255, 255)
        }
        val cols = 10
        val rows = 6
        for (i in 1 until cols) {
            val gx = w * i / cols
            canvas.drawLine(gx, 0f, gx, h, gPaint)
        }
        for (j in 1 until rows) {
            val gy = h * j / rows
            canvas.drawLine(0f, gy, w, gy, gPaint)
        }
        // Center crosshairs & Rule-of-Thirds accent
        gPaint.color = Color.argb(135, 34, 211, 238)
        gPaint.strokeWidth = 1.8f
        canvas.drawLine(w / 2f, 0f, w / 2f, h, gPaint)
        canvas.drawLine(0f, h / 2f, w, h / 2f, gPaint)
        gPaint.color = Color.argb(80, 255, 159, 67)
        canvas.drawLine(w / 3f, 0f, w / 3f, h, gPaint)
        canvas.drawLine(w * 2f / 3f, 0f, w * 2f / 3f, h, gPaint)
    }

    /**
     * Real ARGB_8888 chroma-key alpha removal with tolerance, edge softness, and spill suppression.
     */
    fun applyChromaKey(
        source: Bitmap,
        keyColor: Int = Color.rgb(0, 177, 64),
        tolerance: Float = 0.28f,
        softness: Float = 0.10f,
        spillSuppression: Float = 0.35f
    ): Bitmap {
        val w = source.width
        val h = source.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val kr = Color.red(keyColor).toFloat()
        val kg = Color.green(keyColor).toFloat()
        val kb = Color.blue(keyColor).toFloat()
        val maxDist = 441.673f // sqrt(255^2 * 3)
        val tol = tolerance.coerceIn(0.02f, 0.85f)
        val soft = softness.coerceIn(0.001f, 0.4f)
        val spill = spillSuppression.coerceIn(0f, 1f)
        val greenKey = kg > kr * 1.15f && kg > kb * 1.15f
        val blueKey = kb > kr * 1.15f && kb > kg * 1.15f

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a == 0) continue
            var r = Color.red(c).toFloat()
            var g = Color.green(c).toFloat()
            var b = Color.blue(c).toFloat()
            val dr = r - kr
            val dg = g - kg
            val db = b - kb
            val dist = sqrt(dr * dr + dg * dg + db * db) / maxDist

            val alphaMul = when {
                dist <= tol -> 0f
                dist >= tol + soft -> 1f
                else -> (dist - tol) / soft
            }
            if (alphaMul <= 0.01f) {
                pixels[i] = 0
                continue
            }
            // Spill suppression for green/blue screens on translucent rim pixels
            if (spill > 0f && alphaMul < 0.99f) {
                val factor = spill * (1f - alphaMul * 0.6f)
                if (greenKey) {
                    val avg = (r + b) * 0.5f
                    if (g > avg) g -= (g - avg) * factor
                } else if (blueKey) {
                    val avg = (r + g) * 0.5f
                    if (b > avg) b -= (b - avg) * factor
                }
            }
            pixels[i] = Color.argb(
                (a * alphaMul).toInt().coerceIn(0, 255),
                r.toInt().coerceIn(0, 255),
                g.toInt().coerceIn(0, 255),
                b.toInt().coerceIn(0, 255)
            )
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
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
        val traits = CharacterTraitsStore.get(c.id)
        val skin = c.skinColorHex.toInt()
        val rawHair = c.hairColorHex.toInt()
        val hair = if (traits.hasSilverHairTint) blendColor(rawHair, Color.rgb(218, 224, 232), 0.55f) else rawHair
        val shirt = c.shirtColorHex.toInt()
        val pants = c.pantsColorHex.toInt()
        val shoes = c.shoesColorHex.toInt()
        val outlineColor = Color.rgb(22, 24, 34)
        val outW = (j.limbThickness * 0.16f).coerceAtLeast(2.2f)
        val dir = if (facingRight) 1f else -1f

        val build = traits.bodyBuild
        val limbT = j.limbThickness * build.limbMul
        val sleeveColor = when (traits.outfitStyle) {
            OutfitStyle.JACKET, OutfitStyle.SUIT, OutfitStyle.COAT, OutfitStyle.LAB_COAT -> darken(shirt, 0.88f)
            OutfitStyle.DOCTOR -> Color.rgb(14, 165, 233)
            OutfitStyle.ASTRONAUT -> Color.rgb(226, 232, 240)
            OutfitStyle.NINJA -> Color.rgb(24, 24, 34)
            OutfitStyle.CHEF -> Color.rgb(248, 250, 252)
            OutfitStyle.ARMOR -> Color.rgb(148, 163, 184)
            OutfitStyle.ABAYA -> Color.rgb(24, 24, 32)
            OutfitStyle.THOBE -> Color.rgb(248, 250, 252)
            else -> shirt
        }
        val pantsFill = when (traits.outfitStyle) {
            OutfitStyle.TRADITIONAL, OutfitStyle.THOBE -> if (traits.outfitStyle == OutfitStyle.THOBE) Color.rgb(248, 250, 252) else shirt
            OutfitStyle.ABAYA -> Color.rgb(24, 24, 32)
            OutfitStyle.DRESS -> skin
            OutfitStyle.NINJA -> Color.rgb(24, 24, 34)
            OutfitStyle.ASTRONAUT -> Color.rgb(226, 232, 240)
            OutfitStyle.ARMOR -> Color.rgb(100, 116, 139)
            else -> pants
        }
        val upperLegColor = when (traits.pantsStyle) {
            PantsStyle.SKIRT -> pantsFill
            else -> pantsFill
        }
        val lowerLegColor = when {
            traits.outfitStyle == OutfitStyle.DRESS -> skin
            traits.pantsStyle == PantsStyle.SHORTS || traits.pantsStyle == PantsStyle.SKIRT -> skin
            else -> pantsFill
        }

        // Optional Hero Cape behind torso
        if (traits.neckAccessory == NeckAccessory.CAPE || traits.outfitStyle == OutfitStyle.SUPERHERO) {
            canvas.save()
            canvas.translate(j.chest.x, j.chest.y)
            canvas.rotate(pose.spineAngle * 0.6f)
            val capePath = Path().apply {
                moveTo(-j.torsoWidth * 0.56f * build.widthMul, -6f)
                lineTo(j.torsoWidth * 0.56f * build.widthMul, -6f)
                lineTo(j.torsoWidth * 1.18f * build.widthMul, j.torsoWidth * 2.25f)
                quadTo(0f, j.torsoWidth * 2.55f, -j.torsoWidth * 1.18f * build.widthMul, j.torsoWidth * 2.25f)
                close()
            }
            fillPaint.color = darken(shirt, 0.68f).let { if (traits.neckAccessory == NeckAccessory.CAPE) Color.rgb(185, 28, 28) else it }
            canvas.drawPath(capePath, fillPaint)
            strokePaint.color = outlineColor; strokePaint.strokeWidth = outW
            canvas.drawPath(capePath, strokePaint)
            canvas.restore()
        }

        // Back arm
        drawCapsuleLimb(canvas, j.shoulderL, j.elbowL, limbT * 0.9f, sleeveColor, outlineColor, outW)
        drawCapsuleLimb(canvas, j.elbowL, j.handL, limbT * 0.78f, if (traits.outfitStyle in listOf(OutfitStyle.ASTRONAUT, OutfitStyle.NINJA, OutfitStyle.ARMOR)) sleeveColor else skin, outlineColor, outW)
        drawHand(canvas, j.handL, limbT * 0.56f, if (traits.outfitStyle in listOf(OutfitStyle.ASTRONAUT, OutfitStyle.ARMOR)) Color.rgb(203, 213, 225) else skin, outlineColor, outW)

        // Back leg
        drawCapsuleLimb(canvas, j.hipL, j.kneeL, limbT * 1.1f * build.hipMul.coerceAtMost(1.22f), upperLegColor, outlineColor, outW)
        drawCapsuleLimb(canvas, j.kneeL, j.footL, limbT * 0.98f * if (traits.pantsStyle == PantsStyle.BOOTCUT) 1.24f else 1f, lowerLegColor, outlineColor, outW)
        if (traits.pantsStyle == PantsStyle.CARGO) {
            fillPaint.color = darken(pantsFill, 0.8f)
            canvas.drawRect(j.kneeL.x - limbT * 0.5f, (j.hipL.y + j.kneeL.y) / 2f - 4f, j.kneeL.x + limbT * 0.5f, (j.hipL.y + j.kneeL.y) / 2f + 10f, fillPaint)
        }
        drawShoeStyled(canvas, j.footL, limbT, shoes, skin, outlineColor, outW, dir, traits.shoeStyle)

        // Front leg
        drawCapsuleLimb(canvas, j.hipR, j.kneeR, limbT * 1.12f * build.hipMul.coerceAtMost(1.22f), upperLegColor, outlineColor, outW)
        drawCapsuleLimb(canvas, j.kneeR, j.footR, limbT * 1.0f * if (traits.pantsStyle == PantsStyle.BOOTCUT) 1.24f else 1f, lowerLegColor, outlineColor, outW)
        if (traits.pantsStyle == PantsStyle.PAJAMA) {
            strokePaint.color = blendColor(pantsFill, Color.WHITE, 0.4f); strokePaint.strokeWidth = outW * 0.8f
            canvas.drawLine(j.kneeR.x - 4f, j.kneeR.y, j.kneeR.x + 4f, j.kneeR.y, strokePaint)
        }
        drawShoeStyled(canvas, j.footR, limbT, shoes, skin, outlineColor, outW, dir, traits.shoeStyle)

        // Torso with full OutfitStyle silhouette, BodyBuild proportions & ShirtPattern fill
        canvas.save()
        canvas.translate(j.hip.x, j.hip.y)
        canvas.rotate(pose.hipAngle + pose.spineAngle)
        canvas.scale(pose.squashX, pose.squashY)
        val torsoH = kotlin.math.hypot((j.chest.x - j.hip.x).toDouble(), (j.chest.y - j.hip.y).toDouble()).toFloat()
        val halfW = (j.torsoWidth / 2f) * build.widthMul
        val hipW = halfW * build.hipMul
        val torsoRect = RectF(-maxOf(halfW, hipW), -torsoH, maxOf(halfW, hipW), 8f)
        val effectiveShirt = when (traits.outfitStyle) {
            OutfitStyle.LAB_COAT, OutfitStyle.CHEF, OutfitStyle.THOBE -> Color.rgb(248, 250, 252)
            OutfitStyle.ASTRONAUT -> Color.rgb(226, 232, 240)
            OutfitStyle.NINJA, OutfitStyle.ABAYA -> Color.rgb(24, 24, 34)
            OutfitStyle.ARMOR -> Color.rgb(148, 163, 184)
            OutfitStyle.DOCTOR -> Color.rgb(14, 165, 233)
            else -> shirt
        }
        val torsoPath = Path().apply {
            when (traits.outfitStyle) {
                OutfitStyle.DRESS -> {
                    moveTo(-halfW * 0.78f, -torsoH)
                    lineTo(halfW * 0.78f, -torsoH)
                    lineTo(hipW * 1.48f, torsoH * 0.48f)
                    quadTo(0f, torsoH * 0.58f, -hipW * 1.48f, torsoH * 0.48f)
                    close()
                }
                OutfitStyle.TRADITIONAL, OutfitStyle.COAT, OutfitStyle.LAB_COAT, OutfitStyle.KIMONO, OutfitStyle.ABAYA, OutfitStyle.THOBE -> {
                    moveTo(-halfW * 0.96f, -torsoH)
                    lineTo(halfW * 0.96f, -torsoH)
                    lineTo(hipW * 1.26f, torsoH * 0.68f)
                    lineTo(-hipW * 1.26f, torsoH * 0.68f)
                    close()
                }
                OutfitStyle.FANTASY, OutfitStyle.PIRATE -> {
                    addRoundRect(RectF(-halfW * 1.05f, -torsoH, halfW * 1.05f, torsoH * 0.24f), j.torsoWidth * 0.28f, j.torsoWidth * 0.28f, Path.Direction.CW)
                }
                else -> {
                    if (traits.pantsStyle == PantsStyle.SKIRT && traits.outfitStyle !in listOf(OutfitStyle.COAT, OutfitStyle.LAB_COAT)) {
                        addRoundRect(torsoRect, j.torsoWidth * 0.34f, j.torsoWidth * 0.34f, Path.Direction.CW)
                    } else {
                        addRoundRect(torsoRect, j.torsoWidth * 0.34f, j.torsoWidth * 0.34f, Path.Direction.CW)
                    }
                }
            }
        }
        fillPaint.color = effectiveShirt
        canvas.drawPath(torsoPath, fillPaint)
        drawShirtPattern(canvas, torsoPath, torsoRect, effectiveShirt, traits.shirtPattern)
        drawOutfitDetails(canvas, torsoH, halfW, effectiveShirt, traits.outfitStyle, viewAngle, outlineColor, outW)
        strokePaint.color = outlineColor
        strokePaint.strokeWidth = outW
        canvas.drawPath(torsoPath, strokePaint)

        // Optional Skirt overlay on lower hip
        if (traits.pantsStyle == PantsStyle.SKIRT && traits.outfitStyle !in listOf(OutfitStyle.DRESS, OutfitStyle.ABAYA, OutfitStyle.THOBE)) {
            val skirtPath = Path().apply {
                moveTo(-hipW * 0.92f, -4f)
                lineTo(hipW * 0.92f, -4f)
                lineTo(hipW * 1.46f, torsoH * 0.44f)
                quadTo(0f, torsoH * 0.54f, -hipW * 1.46f, torsoH * 0.44f)
                close()
            }
            fillPaint.color = pants
            canvas.drawPath(skirtPath, fillPaint)
            strokePaint.color = outlineColor; strokePaint.strokeWidth = outW
            canvas.drawPath(skirtPath, strokePaint)
        }

        // Neck Accessories
        drawNeckAccessory(canvas, torsoH, halfW, traits.neckAccessory, shirt, outlineColor, outW)
        canvas.restore()

        // Neck
        drawCapsuleLimb(canvas, j.chest, j.neck, limbT * 0.92f, skin, outlineColor, outW)

        // Front arm
        drawCapsuleLimb(canvas, j.shoulderR, j.elbowR, limbT * 0.94f, sleeveColor, outlineColor, outW)
        drawCapsuleLimb(canvas, j.elbowR, j.handR, limbT * 0.8f, if (traits.outfitStyle in listOf(OutfitStyle.ASTRONAUT, OutfitStyle.NINJA, OutfitStyle.ARMOR)) sleeveColor else skin, outlineColor, outW)
        drawHand(canvas, j.handR, limbT * 0.58f, if (traits.outfitStyle in listOf(OutfitStyle.ASTRONAUT, OutfitStyle.ARMOR)) Color.rgb(203, 213, 225) else skin, outlineColor, outW)

        // Head + Hair + Full Facial Rig
        canvas.save()
        canvas.translate(j.headCenter.x, j.headCenter.y)
        canvas.rotate((pose.hipAngle + pose.spineAngle + pose.headAngle) * dir)
        val r = j.headRadius * (traits.ageStage.headScaleMul.coerceIn(0.92f, 1.24f))

        // Back hair for long/ponytail/hijab/twintails/braid/bun/wavy/dreads
        if (c.hairStyle in listOf(HairStyle.LONG, HairStyle.PONYTAIL, HairStyle.HIJAB, HairStyle.TWINTAILS, HairStyle.BRAID, HairStyle.WAVY, HairStyle.DREADS)) {
            fillPaint.color = hair
            when (c.hairStyle) {
                HairStyle.PONYTAIL -> canvas.drawOval(RectF(-r * 1.42f * dir, -r * 0.45f, -r * 0.50f * dir, r * 0.88f), fillPaint)
                HairStyle.TWINTAILS -> {
                    canvas.drawOval(RectF(-r * 1.48f, -r * 0.3f, -r * 0.72f, r * 1.15f), fillPaint)
                    canvas.drawOval(RectF(r * 0.72f, -r * 0.3f, r * 1.48f, r * 1.15f), fillPaint)
                }
                HairStyle.BRAID -> {
                    for (bi in 0..3) {
                        canvas.drawCircle(r * 0.92f * dir, r * (0.28f + bi * 0.34f), r * (0.26f - bi * 0.03f), fillPaint)
                    }
                }
                HairStyle.DREADS -> {
                    for (di in -3..3) {
                        canvas.drawRoundRect(RectF(di * r * 0.30f - r * 0.10f, -r * 0.5f, di * r * 0.30f + r * 0.10f, r * 1.28f), 8f, 8f, fillPaint)
                    }
                }
                HairStyle.WAVY -> canvas.drawRoundRect(RectF(-r * 1.15f, -r * 0.92f, r * 1.15f, r * 1.16f), r * 0.58f, r * 0.58f, fillPaint)
                else -> canvas.drawRoundRect(RectF(-r * 1.08f, -r * 0.95f, r * 1.08f, r * 1.25f), r * 0.45f, r * 0.45f, fillPaint)
            }
        }

        // Ears driven by EarStyle enum
        drawEars(canvas, r, skin, outlineColor, outW, traits.earStyle)

        // Head silhouette driven by HeadShape enum
        fillPaint.color = skin
        val headPath = buildHeadPath(r, traits.headShape)
        canvas.drawPath(headPath, fillPaint)
        strokePaint.color = outlineColor
        strokePaint.strokeWidth = outW
        canvas.drawPath(headPath, strokePaint)

        // Forehead shadow
        if (expr.showShadowForehead) {
            canvas.save()
            canvas.clipPath(headPath)
            fillPaint.color = Color.argb(95, 20, 18, 45)
            canvas.drawRect(-r * 1.2f, -r * 1.2f, r * 1.2f, -r * 0.08f, fillPaint)
            canvas.restore()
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
            drawFace(canvas, r, c, traits, hair, expr, outlineColor, outW)
            canvas.restore()
        }

        // Top Hair
        drawHair(canvas, r, c.hairStyle, hair, outlineColor, outW)

        // Head Accessories (hats, crown, halo, sunglasses, glasses, bandana, bow, helmet, earmuffs)
        drawHeadAccessory(canvas, r, traits.headAccessory, shirt, outlineColor, outW, viewAngle)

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

    private fun buildHeadPath(r: Float, shape: HeadShape): Path = Path().apply {
        when (shape) {
            HeadShape.ROUND -> addOval(RectF(-r * 1.02f, -r * 1.00f, r * 1.02f, r * 1.00f), Path.Direction.CW)
            HeadShape.OVAL -> addOval(RectF(-r * 0.92f, -r * 1.08f, r * 0.92f, r * 1.08f), Path.Direction.CW)
            HeadShape.SQUARE -> addRoundRect(RectF(-r * 0.98f, -r * 1.00f, r * 0.98f, r * 1.00f), r * 0.36f, r * 0.36f, Path.Direction.CW)
            HeadShape.RECTANGULAR -> addRoundRect(RectF(-r * 0.88f, -r * 1.12f, r * 0.88f, r * 1.08f), r * 0.28f, r * 0.28f, Path.Direction.CW)
            HeadShape.TRIANGULAR -> {
                moveTo(-r * 0.96f, -r * 0.56f)
                quadTo(0f, -r * 1.28f, r * 0.96f, -r * 0.56f)
                quadTo(r * 1.02f, r * 0.25f, r * 0.38f, r * 0.86f)
                quadTo(0f, r * 1.16f, -r * 0.38f, r * 0.86f)
                quadTo(-r * 1.02f, r * 0.25f, -r * 0.96f, -r * 0.56f)
                close()
            }
        }
    }

    private fun drawShirtPattern(canvas: Canvas, clipPath: Path, rect: RectF, baseColor: Int, pattern: ShirtPattern) {
        if (pattern == ShirtPattern.SOLID) return
        canvas.save()
        canvas.clipPath(clipPath)
        val accent = blendColor(baseColor, Color.WHITE, 0.28f)
        val dark = darken(baseColor, 0.78f)
        when (pattern) {
            ShirtPattern.SOLID -> {}
            ShirtPattern.STRIPES -> {
                fillPaint.color = accent
                var y = rect.top + 8f
                while (y < rect.bottom + 80f) {
                    canvas.drawRect(rect.left - 40f, y, rect.right + 40f, y + 10f, fillPaint)
                    y += 24f
                }
            }
            ShirtPattern.DOTS -> {
                fillPaint.color = accent
                var y = rect.top + 12f
                while (y < rect.bottom + 70f) {
                    var x = rect.left - 24f
                    while (x < rect.right + 24f) {
                        canvas.drawCircle(x, y, 5f, fillPaint)
                        x += 20f
                    }
                    y += 20f
                }
            }
            ShirtPattern.CHECKER -> {
                fillPaint.color = dark
                val sz = 16f
                var row = 0
                var y = rect.top
                while (y < rect.bottom + 70f) {
                    var col = 0
                    var x = rect.left - 32f
                    while (x < rect.right + 32f) {
                        if ((row + col) % 2 == 0) canvas.drawRect(x, y, x + sz, y + sz, fillPaint)
                        x += sz; col++
                    }
                    y += sz; row++
                }
            }
            ShirtPattern.GRADIENT -> {
                fillPaint.shader = LinearGradient(0f, rect.top, 0f, rect.bottom + 36f, accent, dark, Shader.TileMode.CLAMP)
                canvas.drawRect(rect.left - 40f, rect.top, rect.right + 40f, rect.bottom + 80f, fillPaint)
                fillPaint.shader = null
            }
            ShirtPattern.PLAID -> {
                strokePaint.color = Color.argb(120, Color.red(dark), Color.green(dark), Color.blue(dark))
                strokePaint.strokeWidth = 6f
                var y = rect.top
                while (y < rect.bottom + 80f) {
                    canvas.drawLine(rect.left - 40f, y, rect.right + 40f, y, strokePaint); y += 22f
                }
                strokePaint.color = Color.argb(105, Color.red(accent), Color.green(accent), Color.blue(accent))
                var x = rect.left - 24f
                while (x < rect.right + 32f) {
                    canvas.drawLine(x, rect.top - 10f, x, rect.bottom + 80f, strokePaint); x += 22f
                }
            }
            ShirtPattern.CAMO -> {
                fillPaint.color = dark
                canvas.drawOval(RectF(rect.left + 2f, rect.top + 8f, rect.left + 32f, rect.top + 28f), fillPaint)
                canvas.drawOval(RectF(rect.right - 34f, rect.top + 26f, rect.right - 2f, rect.top + 52f), fillPaint)
                fillPaint.color = accent
                canvas.drawOval(RectF(-12f, rect.top + 22f, 22f, rect.top + 44f), fillPaint)
            }
            ShirtPattern.STARS -> {
                fillPaint.color = Color.rgb(250, 204, 21)
                drawStarSparkle(canvas, -14f, rect.top + 24f, 8f)
                drawStarSparkle(canvas, 16f, rect.top + 38f, 7f)
                drawStarSparkle(canvas, -6f, rect.top + 56f, 6f)
            }
            ShirtPattern.HEARTS -> {
                fillPaint.color = Color.rgb(244, 63, 94)
                listOf(-14f to 22f, 14f to 36f, 0f to 54f).forEach { (hx, hy) ->
                    val cy = rect.top + hy
                    canvas.drawCircle(hx - 4f, cy, 4.5f, fillPaint)
                    canvas.drawCircle(hx + 4f, cy, 4.5f, fillPaint)
                }
            }
            ShirtPattern.ZIGZAG -> {
                strokePaint.color = accent; strokePaint.strokeWidth = 5f
                var y = rect.top + 16f
                while (y < rect.bottom + 56f) {
                    val p = Path().apply {
                        moveTo(rect.left - 30f, y)
                        var x = rect.left - 30f; var up = true
                        while (x < rect.right + 40f) { x += 14f; lineTo(x, if (up) y - 8f else y + 8f); up = !up }
                    }
                    canvas.drawPath(p, strokePaint); y += 24f
                }
            }
            ShirtPattern.LOGO_BADGE -> {
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawCircle(0f, rect.top + (rect.height() * 0.42f), 11f, fillPaint)
                fillPaint.color = dark
                drawStarSparkle(canvas, 0f, rect.top + (rect.height() * 0.42f), 6.5f)
            }
        }
        canvas.restore()
    }

    private fun drawOutfitDetails(
        canvas: Canvas,
        torsoH: Float,
        halfW: Float,
        shirtColor: Int,
        style: OutfitStyle,
        viewAngle: CharacterViewAngle,
        outline: Int,
        outW: Float
    ) {
        if (viewAngle == CharacterViewAngle.BACK) return
        when (style) {
            OutfitStyle.TSHIRT -> {
                fillPaint.color = Color.argb(40, 0, 0, 0)
                val collar = Path().apply {
                    moveTo(-halfW * 0.44f, -torsoH)
                    lineTo(0f, -torsoH + halfW * 0.56f)
                    lineTo(halfW * 0.44f, -torsoH)
                    close()
                }
                canvas.drawPath(collar, fillPaint)
            }
            OutfitStyle.SHIRT_COLLAR -> {
                fillPaint.color = blendColor(shirtColor, Color.WHITE, 0.45f)
                canvas.drawRect(-halfW * 0.14f, -torsoH + 8f, halfW * 0.14f, 4f, fillPaint)
                fillPaint.color = Color.WHITE
                val colL = Path().apply { moveTo(-halfW * 0.46f, -torsoH); lineTo(0f, -torsoH + halfW * 0.35f); lineTo(-halfW * 0.15f, -torsoH + halfW * 0.5f); close() }
                val colR = Path().apply { moveTo(halfW * 0.46f, -torsoH); lineTo(0f, -torsoH + halfW * 0.35f); lineTo(halfW * 0.15f, -torsoH + halfW * 0.5f); close() }
                canvas.drawPath(colL, fillPaint); canvas.drawPath(colR, fillPaint)
            }
            OutfitStyle.SUIT -> {
                // Crisp white inner shirt + crimson tie + jacket lapels
                fillPaint.color = Color.WHITE
                val inner = Path().apply { moveTo(-halfW * 0.36f, -torsoH); lineTo(0f, -torsoH * 0.25f); lineTo(halfW * 0.36f, -torsoH); close() }
                canvas.drawPath(inner, fillPaint)
                fillPaint.color = Color.rgb(220, 38, 38)
                val tie = Path().apply { moveTo(-halfW * 0.12f, -torsoH + 8f); lineTo(halfW * 0.12f, -torsoH + 8f); lineTo(halfW * 0.16f, -torsoH * 0.38f); lineTo(0f, -torsoH * 0.24f); lineTo(-halfW * 0.16f, -torsoH * 0.38f); close() }
                canvas.drawPath(tie, fillPaint)
            }
            OutfitStyle.JACKET, OutfitStyle.COAT -> {
                fillPaint.color = Color.rgb(241, 245, 249)
                canvas.drawRect(-halfW * 0.22f, -torsoH, halfW * 0.22f, 4f, fillPaint)
                strokePaint.color = outline; strokePaint.strokeWidth = outW * 0.7f
                canvas.drawLine(-halfW * 0.22f, -torsoH, -halfW * 0.22f, 4f, strokePaint)
                canvas.drawLine(halfW * 0.22f, -torsoH, halfW * 0.22f, 4f, strokePaint)
            }
            OutfitStyle.HOODIE -> {
                fillPaint.color = darken(shirtColor, 0.76f)
                canvas.drawRoundRect(RectF(-halfW * 0.56f, -torsoH * 0.38f, halfW * 0.56f, -torsoH * 0.08f), 10f, 10f, fillPaint)
                strokePaint.color = Color.WHITE; strokePaint.strokeWidth = outW * 0.8f
                canvas.drawLine(-halfW * 0.18f, -torsoH + 4f, -halfW * 0.18f, -torsoH + 26f, strokePaint)
                canvas.drawLine(halfW * 0.18f, -torsoH + 4f, halfW * 0.18f, -torsoH + 26f, strokePaint)
            }
            OutfitStyle.SPORTSWEAR -> {
                fillPaint.color = Color.WHITE
                canvas.drawRect(-halfW, -torsoH * 0.62f, halfW, -torsoH * 0.48f, fillPaint)
                canvas.drawRect(-halfW * 0.1f, -torsoH, halfW * 0.1f, 4f, fillPaint)
            }
            OutfitStyle.DRESS -> {
                fillPaint.color = Color.argb(95, 255, 255, 255)
                canvas.drawRect(-halfW * 0.84f, -torsoH * 0.28f, halfW * 0.84f, -torsoH * 0.16f, fillPaint)
            }
            OutfitStyle.TRADITIONAL -> {
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawRect(-halfW * 0.12f, -torsoH, halfW * 0.12f, torsoH * 0.62f, fillPaint)
                canvas.drawRect(-halfW * 1.2f, torsoH * 0.48f, halfW * 1.2f, torsoH * 0.58f, fillPaint)
            }
            OutfitStyle.FANTASY -> {
                fillPaint.color = Color.rgb(146, 64, 14)
                canvas.drawRect(-halfW * 1.05f, -torsoH * 0.28f, halfW * 1.05f, -torsoH * 0.14f, fillPaint)
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawRect(-halfW * 0.18f, -torsoH * 0.30f, halfW * 0.18f, -torsoH * 0.12f, fillPaint)
            }
            OutfitStyle.FUTURISTIC -> {
                fillPaint.color = Color.rgb(34, 211, 238)
                canvas.drawCircle(0f, -torsoH * 0.58f, halfW * 0.24f, fillPaint)
                strokePaint.color = Color.rgb(34, 211, 238); strokePaint.strokeWidth = outW
                canvas.drawLine(-halfW * 0.82f, -torsoH * 0.78f, halfW * 0.82f, -torsoH * 0.78f, strokePaint)
                canvas.drawLine(-halfW * 0.72f, -torsoH * 0.20f, halfW * 0.72f, -torsoH * 0.20f, strokePaint)
            }
            OutfitStyle.SUPERHERO -> {
                fillPaint.color = Color.rgb(250, 204, 21)
                val shield = Path().apply {
                    moveTo(0f, -torsoH * 0.80f); lineTo(halfW * 0.44f, -torsoH * 0.62f)
                    lineTo(0f, -torsoH * 0.34f); lineTo(-halfW * 0.44f, -torsoH * 0.62f); close()
                }
                canvas.drawPath(shield, fillPaint)
                canvas.drawRect(-halfW * 0.96f, -torsoH * 0.14f, halfW * 0.96f, -torsoH * 0.02f, fillPaint)
            }
            OutfitStyle.LAB_COAT -> {
                fillPaint.color = Color.rgb(59, 130, 246)
                canvas.drawRect(-halfW * 0.24f, -torsoH, halfW * 0.24f, 4f, fillPaint)
                strokePaint.color = outline; strokePaint.strokeWidth = outW * 0.8f
                canvas.drawLine(-halfW * 0.24f, -torsoH, -halfW * 0.24f, torsoH * 0.65f, strokePaint)
                canvas.drawLine(halfW * 0.24f, -torsoH, halfW * 0.24f, torsoH * 0.65f, strokePaint)
                canvas.drawRect(halfW * 0.36f, -torsoH * 0.56f, halfW * 0.72f, -torsoH * 0.42f, strokePaint)
            }
            OutfitStyle.CHEF -> {
                fillPaint.color = outline
                for (bi in 0..2) {
                    val by = -torsoH * (0.72f - bi * 0.22f)
                    canvas.drawCircle(-halfW * 0.22f, by, 3.2f, fillPaint)
                    canvas.drawCircle(halfW * 0.22f, by, 3.2f, fillPaint)
                }
            }
            OutfitStyle.DOCTOR -> {
                strokePaint.color = Color.rgb(30, 41, 59); strokePaint.strokeWidth = outW * 1.15f
                canvas.drawArc(RectF(-halfW * 0.45f, -torsoH, halfW * 0.45f, -torsoH * 0.38f), 0f, 180f, false, strokePaint)
                fillPaint.color = Color.rgb(148, 163, 184)
                canvas.drawCircle(halfW * 0.24f, -torsoH * 0.36f, 6f, fillPaint)
            }
            OutfitStyle.POLICE -> {
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawCircle(halfW * 0.38f, -torsoH * 0.66f, 7f, fillPaint)
                fillPaint.color = Color.rgb(15, 23, 42)
                canvas.drawRect(-halfW, -torsoH * 0.14f, halfW, 2f, fillPaint)
            }
            OutfitStyle.ASTRONAUT -> {
                fillPaint.color = Color.rgb(239, 68, 68)
                canvas.drawRect(-halfW * 0.36f, -torsoH * 0.72f, halfW * 0.36f, -torsoH * 0.42f, fillPaint)
                fillPaint.color = Color.rgb(56, 189, 248)
                canvas.drawRect(-halfW * 0.24f, -torsoH * 0.64f, halfW * 0.04f, -torsoH * 0.50f, fillPaint)
                fillPaint.color = Color.rgb(71, 85, 105)
                canvas.drawRect(-halfW, -torsoH * 0.16f, halfW, -torsoH * 0.04f, fillPaint)
            }
            OutfitStyle.NINJA -> {
                strokePaint.color = Color.rgb(220, 38, 38); strokePaint.strokeWidth = outW * 1.4f
                canvas.drawLine(-halfW, -torsoH * 0.18f, halfW, -torsoH * 0.18f, strokePaint)
                canvas.drawLine(-halfW * 0.72f, -torsoH * 0.92f, halfW * 0.72f, -torsoH * 0.16f, strokePaint)
            }
            OutfitStyle.PIRATE -> {
                fillPaint.color = Color.rgb(248, 250, 252)
                canvas.drawRect(-halfW * 0.2f, -torsoH, halfW * 0.2f, -torsoH * 0.2f, fillPaint)
                fillPaint.color = Color.rgb(185, 28, 28)
                canvas.drawRect(-halfW * 1.05f, -torsoH * 0.20f, halfW * 1.05f, 4f, fillPaint)
            }
            OutfitStyle.SCHOOL_UNIFORM -> {
                fillPaint.color = Color.WHITE
                val v = Path().apply { moveTo(-halfW * 0.4f, -torsoH); lineTo(0f, -torsoH * 0.45f); lineTo(halfW * 0.4f, -torsoH); close() }
                canvas.drawPath(v, fillPaint)
                fillPaint.color = Color.rgb(220, 38, 38)
                canvas.drawCircle(0f, -torsoH * 0.68f, 5.5f, fillPaint)
            }
            OutfitStyle.SWEATER -> {
                strokePaint.color = blendColor(shirtColor, Color.WHITE, 0.3f); strokePaint.strokeWidth = outW
                canvas.drawLine(-halfW * 0.95f, -torsoH * 0.08f, halfW * 0.95f, -torsoH * 0.08f, strokePaint)
                canvas.drawLine(-halfW * 0.46f, -torsoH * 0.94f, halfW * 0.46f, -torsoH * 0.94f, strokePaint)
            }
            OutfitStyle.VEST -> {
                fillPaint.color = Color.WHITE
                canvas.drawRect(-halfW * 0.28f, -torsoH, halfW * 0.28f, 4f, fillPaint)
                fillPaint.color = outline
                canvas.drawCircle(0f, -torsoH * 0.56f, 3f, fillPaint)
                canvas.drawCircle(0f, -torsoH * 0.34f, 3f, fillPaint)
            }
            OutfitStyle.PAJAMAS -> {
                fillPaint.color = blendColor(shirtColor, Color.WHITE, 0.42f)
                canvas.drawRect(-halfW * 0.12f, -torsoH, halfW * 0.12f, 4f, fillPaint)
                drawStarSparkle(canvas, halfW * 0.42f, -torsoH * 0.62f, 5.5f)
            }
            OutfitStyle.ARMOR -> {
                fillPaint.color = Color.rgb(203, 213, 225)
                canvas.drawRoundRect(RectF(-halfW * 0.85f, -torsoH * 0.88f, halfW * 0.85f, -torsoH * 0.24f), 8f, 8f, fillPaint)
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawRect(-halfW * 0.18f, -torsoH * 0.82f, halfW * 0.18f, -torsoH * 0.34f, fillPaint)
            }
            OutfitStyle.KIMONO -> {
                strokePaint.color = Color.rgb(248, 250, 252); strokePaint.strokeWidth = outW * 1.4f
                canvas.drawLine(-halfW * 0.52f, -torsoH, halfW * 0.28f, -torsoH * 0.28f, strokePaint)
                fillPaint.color = Color.rgb(220, 38, 38)
                canvas.drawRect(-halfW * 1.05f, -torsoH * 0.34f, halfW * 1.05f, -torsoH * 0.08f, fillPaint)
            }
            OutfitStyle.ABAYA -> {
                fillPaint.color = Color.rgb(212, 175, 55)
                canvas.drawRect(-halfW * 0.08f, -torsoH, halfW * 0.08f, torsoH * 0.66f, fillPaint)
                canvas.drawRect(-halfW * 1.2f, torsoH * 0.56f, halfW * 1.2f, torsoH * 0.66f, fillPaint)
            }
            OutfitStyle.THOBE -> {
                strokePaint.color = Color.rgb(203, 213, 225); strokePaint.strokeWidth = outW * 0.9f
                canvas.drawLine(0f, -torsoH, 0f, -torsoH * 0.36f, strokePaint)
                canvas.drawRect(-halfW * 0.16f, -torsoH, halfW * 0.16f, -torsoH * 0.88f, strokePaint)
            }
        }
    }

    private fun drawFace(
        canvas: Canvas,
        r: Float,
        c: CharacterModel,
        traits: CharacterTraits,
        effectiveHairColor: Int,
        expr: ExpressionParams,
        outlineColor: Int,
        outW: Float
    ) {
        val eyeY = -r * 0.08f
        val eyeSep = r * 0.36f
        val eyeR = r * 0.17f * c.eyeScale * (traits.ageStage.eyeScaleMul.coerceIn(0.88f, 1.18f))

        // Blush cheeks
        if (expr.cheekBlush > 0.05f) {
            fillPaint.color = Color.argb((expr.cheekBlush.coerceIn(0f, 1f) * 165).toInt(), 244, 63, 94)
            canvas.drawOval(RectF(-r * 0.68f, r * 0.12f, -r * 0.26f, r * 0.36f), fillPaint)
            canvas.drawOval(RectF(r * 0.26f, r * 0.12f, r * 0.68f, r * 0.36f), fillPaint)
        }

        // Wrinkles (forehead & smile lines for Middle-aged / Elderly)
        if (traits.hasWrinkles) {
            strokePaint.color = darken(c.skinColorHex.toInt(), 0.72f)
            strokePaint.strokeWidth = (outW * 0.6f).coerceAtLeast(1.4f)
            canvas.drawArc(RectF(-r * 0.42f, -r * 0.70f, r * 0.42f, -r * 0.46f), 195f, 150f, false, strokePaint)
            canvas.drawArc(RectF(-r * 0.36f, -r * 0.56f, r * 0.36f, -r * 0.36f), 195f, 150f, false, strokePaint)
            // Under-eye / cheek laugh lines
            canvas.drawArc(RectF(-r * 0.66f, r * 0.18f, -r * 0.36f, r * 0.52f), -45f, 95f, false, strokePaint)
            canvas.drawArc(RectF(r * 0.36f, r * 0.18f, r * 0.66f, r * 0.52f), 130f, 95f, false, strokePaint)
        }

        // Tears
        if (expr.showTears) {
            fillPaint.color = Color.argb(215, 56, 189, 248)
            val tearH = if (expr.heavyTears) r * 0.72f else r * 0.26f
            canvas.drawRoundRect(RectF(-eyeSep - eyeR * 0.35f, eyeY + eyeR * 0.6f, -eyeSep + eyeR * 0.35f, eyeY + eyeR * 0.6f + tearH), 8f, 8f, fillPaint)
            canvas.drawRoundRect(RectF(eyeSep - eyeR * 0.35f, eyeY + eyeR * 0.6f, eyeSep + eyeR * 0.35f, eyeY + eyeR * 0.6f + tearH), 8f, 8f, fillPaint)
        }

        // Eyes (left & right independently for asymmetry, stylized by EyeShape!)
        drawSingleEye(canvas, -eyeSep, eyeY, eyeR, expr.leftEyeOpen, expr.pupilX, expr.pupilY, expr.pupilSize, c.eyeColorHex.toInt(), outlineColor, outW, expr.showDizzySpirals, traits.eyeShape)
        drawSingleEye(canvas, eyeSep, eyeY, eyeR, expr.rightEyeOpen, expr.pupilX, expr.pupilY, expr.pupilSize, c.eyeColorHex.toInt(), outlineColor, outW, expr.showDizzySpirals, traits.eyeShape)

        // Eyelashes
        if (traits.hasEyelashes) {
            strokePaint.color = outlineColor
            strokePaint.strokeWidth = (outW * 0.85f).coerceAtLeast(1.8f)
            canvas.drawLine(-eyeSep - eyeR * 0.85f, eyeY - eyeR * 0.65f, -eyeSep - eyeR * 1.25f, eyeY - eyeR * 1.12f, strokePaint)
            canvas.drawLine(-eyeSep - eyeR * 0.35f, eyeY - eyeR * 0.92f, -eyeSep - eyeR * 0.55f, eyeY - eyeR * 1.32f, strokePaint)
            canvas.drawLine(eyeSep + eyeR * 0.85f, eyeY - eyeR * 0.65f, eyeSep + eyeR * 1.25f, eyeY - eyeR * 1.12f, strokePaint)
            canvas.drawLine(eyeSep + eyeR * 0.35f, eyeY - eyeR * 0.92f, eyeSep + eyeR * 0.55f, eyeY - eyeR * 1.32f, strokePaint)
        }

        // Eyebrows styled by BrowStyle
        strokePaint.color = effectiveHairColor
        val baseBrowW = when (traits.browStyle) {
            BrowStyle.THICK, BrowStyle.BUSHY -> (r * 0.16f).coerceAtLeast(4.2f)
            BrowStyle.THIN -> (r * 0.055f).coerceAtLeast(1.6f)
            else -> if (traits.gender == GenderPresentation.FEMALE) (r * 0.08f).coerceAtLeast(2.2f) else (r * 0.11f).coerceAtLeast(3f)
        }
        strokePaint.strokeWidth = baseBrowW
        val browY = eyeY - eyeR * 1.45f
        val lbY = browY - expr.leftBrowHeight * r * 0.24f
        val rbY = browY - expr.rightBrowHeight * r * 0.24f
        val lbTilt = expr.leftBrowAngle * r * 0.18f
        val rbTilt = expr.rightBrowAngle * r * 0.18f
        val browSpan = if (traits.browStyle == BrowStyle.SHORT) 0.72f else 1.05f
        when (traits.browStyle) {
            BrowStyle.ARCHED -> {
                val lp = Path().apply { moveTo(-eyeSep - eyeR * browSpan, lbY - lbTilt); quadTo(-eyeSep, lbY - eyeR * 0.55f, -eyeSep + eyeR * browSpan, lbY + lbTilt) }
                val rp = Path().apply { moveTo(eyeSep - eyeR * browSpan, rbY + rbTilt); quadTo(eyeSep, rbY - eyeR * 0.55f, eyeSep + eyeR * browSpan, rbY - rbTilt) }
                canvas.drawPath(lp, strokePaint); canvas.drawPath(rp, strokePaint)
            }
            BrowStyle.UNI_BROW -> {
                canvas.drawLine(-eyeSep - eyeR * browSpan, lbY - lbTilt, eyeSep + eyeR * browSpan, rbY - rbTilt, strokePaint)
            }
            else -> {
                canvas.drawLine(-eyeSep - eyeR * browSpan, lbY - lbTilt, -eyeSep + eyeR * browSpan, lbY + lbTilt, strokePaint)
                canvas.drawLine(eyeSep - eyeR * browSpan, rbY + rbTilt, eyeSep + eyeR * browSpan, rbY - rbTilt, strokePaint)
            }
        }

        // Nose styled by NoseStyle
        drawNoseStyled(canvas, r, c.noseScale, c.skinColorHex.toInt(), outlineColor, outW, traits.noseStyle)

        // Freckles
        if (traits.hasFreckles) {
            fillPaint.color = darken(c.skinColorHex.toInt(), 0.65f)
            val frR = (r * 0.035f).coerceAtLeast(1.8f)
            canvas.drawCircle(-r * 0.50f, r * 0.20f, frR, fillPaint)
            canvas.drawCircle(-r * 0.36f, r * 0.26f, frR, fillPaint)
            canvas.drawCircle(-r * 0.58f, r * 0.30f, frR, fillPaint)
            canvas.drawCircle(r * 0.50f, r * 0.20f, frR, fillPaint)
            canvas.drawCircle(r * 0.36f, r * 0.26f, frR, fillPaint)
            canvas.drawCircle(r * 0.58f, r * 0.30f, frR, fillPaint)
        }

        // Scar
        if (traits.hasScar) {
            strokePaint.color = Color.argb(175, 165, 65, 72)
            strokePaint.strokeWidth = (outW * 0.9f).coerceAtLeast(1.8f)
            canvas.drawLine(r * 0.44f, -r * 0.34f, r * 0.64f, r * 0.12f, strokePaint)
        }

        // Legacy hasGlasses toggle (kept in sync with HeadAccessory glasses)
        if (c.hasGlasses && traits.headAccessory !in listOf(HeadAccessory.SUNGLASSES, HeadAccessory.GLASSES_ROUND, HeadAccessory.GLASSES_SQUARE)) {
            strokePaint.color = Color.rgb(30, 35, 50)
            strokePaint.strokeWidth = outW * 1.25f
            val gR = eyeR * 1.45f
            canvas.drawCircle(-eyeSep, eyeY, gR, strokePaint)
            canvas.drawCircle(eyeSep, eyeY, gR, strokePaint)
            canvas.drawLine(-eyeSep + gR, eyeY, eyeSep - gR, eyeY, strokePaint)
        }

        // Facial Hair (9 styles)
        when (c.facialHair) {
            FacialHairStyle.MOUSTACHE -> {
                fillPaint.color = effectiveHairColor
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
            FacialHairStyle.BIG_MUSTACHE -> {
                fillPaint.color = effectiveHairColor
                val mPath = Path().apply {
                    moveTo(-r * 0.68f, r * 0.36f)
                    quadTo(-r * 0.35f, r * 0.62f, 0f, r * 0.38f)
                    quadTo(r * 0.35f, r * 0.62f, r * 0.68f, r * 0.36f)
                    quadTo(r * 0.36f, r * 0.24f, 0f, r * 0.34f)
                    quadTo(-r * 0.36f, r * 0.24f, -r * 0.68f, r * 0.36f)
                    close()
                }
                canvas.drawPath(mPath, fillPaint)
            }
            FacialHairStyle.SIDEBURNS -> {
                fillPaint.color = effectiveHairColor
                canvas.drawRoundRect(RectF(-r * 0.94f, -r * 0.08f, -r * 0.66f, r * 0.56f), 8f, 8f, fillPaint)
                canvas.drawRoundRect(RectF(r * 0.66f, -r * 0.08f, r * 0.94f, r * 0.56f), 8f, 8f, fillPaint)
            }
            FacialHairStyle.LONG_BEARD -> {
                fillPaint.color = effectiveHairColor
                val bp = Path().apply {
                    moveTo(-r * 0.78f, r * 0.26f)
                    quadTo(-r * 0.68f, r * 1.48f, 0f, r * 1.82f)
                    quadTo(r * 0.68f, r * 1.48f, r * 0.78f, r * 0.26f)
                    close()
                }
                canvas.drawPath(bp, fillPaint)
            }
            FacialHairStyle.SOUL_PATCH -> {
                fillPaint.color = effectiveHairColor
                val sp = Path().apply {
                    moveTo(-r * 0.14f, r * 0.70f); lineTo(r * 0.14f, r * 0.70f); lineTo(0f, r * 0.96f); close()
                }
                canvas.drawPath(sp, fillPaint)
            }
            FacialHairStyle.FULL_BEARD -> {
                fillPaint.color = effectiveHairColor
                canvas.drawArc(RectF(-r * 0.85f, r * 0.18f, r * 0.85f, r * 1.08f), 0f, 180f, true, fillPaint)
            }
            FacialHairStyle.GOATEE -> {
                fillPaint.color = effectiveHairColor
                canvas.drawOval(RectF(-r * 0.26f, r * 0.62f, r * 0.26f, r * 0.98f), fillPaint)
            }
            FacialHairStyle.STUBBLE -> {
                fillPaint.color = Color.argb(65, Color.red(effectiveHairColor), Color.green(effectiveHairColor), Color.blue(effectiveHairColor))
                canvas.drawArc(RectF(-r * 0.78f, r * 0.28f, r * 0.78f, r * 1.0f), 10f, 160f, true, fillPaint)
            }
            FacialHairStyle.NONE -> {}
        }

        // Mouth & Viseme styled by MouthBaseStyle
        val mouthWidthMul = when (traits.mouthBaseStyle) {
            MouthBaseStyle.SMALL_CUTE -> 0.68f
            MouthBaseStyle.WIDE -> 1.24f
            MouthBaseStyle.HEART -> 0.82f
            else -> 1.0f
        }
        val lipOutline = when {
            traits.mouthBaseStyle == MouthBaseStyle.FULL_LIPS || traits.mouthBaseStyle == MouthBaseStyle.HEART -> Color.rgb(190, 56, 86)
            traits.gender == GenderPresentation.FEMALE -> Color.rgb(170, 56, 86)
            else -> outlineColor
        }
        val mouthStrokeMul = if (traits.mouthBaseStyle == MouthBaseStyle.FULL_LIPS) 1.55f else if (traits.mouthBaseStyle == MouthBaseStyle.THIN) 0.72f else 1.0f
        drawMouth(canvas, 0f, r * 0.52f + expr.jawDrop * r * 0.12f, r * 0.38f * mouthWidthMul, expr, lipOutline, outW * mouthStrokeMul)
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
        dizzy: Boolean,
        shape: EyeShape = EyeShape.ROUND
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
        val (wMul, hMul) = when (shape) {
            EyeShape.ROUND -> 1.0f to 1.0f
            EyeShape.ALMOND -> 1.15f to 0.78f
            EyeShape.ANIME_BIG -> 1.18f to 1.32f
            EyeShape.SHARP -> 1.16f to 0.68f
            EyeShape.DROOPY -> 1.02f to 0.86f
            EyeShape.WIDE -> 1.26f to 1.10f
            EyeShape.NARROW -> 1.14f to 0.54f
            EyeShape.SPARKLY -> 1.16f to 1.22f
        }
        val rw = r * wMul
        val rh = r * hMul * openness.coerceIn(0.25f, 1.38f)
        val eyeRect = RectF(cx - rw, cy - rh, cx + rw, cy + rh)
        fillPaint.color = Color.WHITE
        canvas.drawOval(eyeRect, fillPaint)
        strokePaint.color = outlineColor
        strokePaint.strokeWidth = outW * 0.9f
        canvas.drawOval(eyeRect, strokePaint)

        // Pupil clipped inside sclera
        canvas.save()
        val clip = Path().apply { addOval(eyeRect, Path.Direction.CW) }
        canvas.clipPath(clip)
        val pr = (minOf(rw, rh) * 0.56f * pupilScale).coerceIn(r * 0.18f, r * 0.78f)
        val pCx = cx + px * rw * 0.36f
        val pCy = cy + py * rh * 0.32f
        fillPaint.color = irisColor
        canvas.drawCircle(pCx, pCy, pr, fillPaint)
        fillPaint.color = Color.BLACK
        canvas.drawCircle(pCx, pCy, pr * 0.56f, fillPaint)
        fillPaint.color = Color.WHITE
        if (shape == EyeShape.SPARKLY) {
            drawStarSparkle(canvas, pCx - pr * 0.25f, pCy - pr * 0.25f, pr * 0.38f)
        } else {
            canvas.drawCircle(pCx - pr * 0.28f, pCy - pr * 0.28f, pr * 0.24f, fillPaint)
        }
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
            HairStyle.AFRO -> {
                canvas.drawCircle(0f, -r * 0.34f, r * 1.28f, fillPaint)
                canvas.drawCircle(0f, -r * 0.34f, r * 1.28f, strokePaint)
            }
            HairStyle.DREADS -> {
                for (di in -3..3) {
                    canvas.drawCircle(di * r * 0.28f, -r * 0.78f, r * 0.24f, fillPaint)
                    canvas.drawCircle(di * r * 0.28f, -r * 0.78f, r * 0.24f, strokePaint)
                }
            }
            HairStyle.BUZZ -> {
                fillPaint.color = Color.argb(140, Color.red(color), Color.green(color), Color.blue(color))
                canvas.drawArc(RectF(-r * 0.96f, -r * 1.08f, r * 0.96f, r * 0.1f), 180f, 180f, true, fillPaint)
            }
            HairStyle.SLICKED -> {
                val p = Path().apply {
                    moveTo(-r * 1.04f, -r * 0.14f)
                    quadTo(-r * 0.4f, -r * 1.42f, r * 0.98f, -r * 0.82f)
                    lineTo(r * 1.04f, -r * 0.16f)
                    quadTo(0f, -r * 0.65f, -r * 1.04f, -r * 0.14f); close()
                }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            HairStyle.MESSY -> {
                val p = Path().apply {
                    moveTo(-r * 1.12f, -r * 0.08f)
                    lineTo(-r * 1.0f, -r * 0.92f); lineTo(-r * 0.38f, -r * 1.22f)
                    lineTo(-r * 0.06f, -r * 0.86f); lineTo(r * 0.36f, -r * 1.28f)
                    lineTo(r * 0.86f, -r * 0.98f); lineTo(r * 1.14f, -r * 0.12f)
                    quadTo(r * 0.25f, -r * 0.56f, -r * 1.12f, -r * 0.08f); close()
                }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            HairStyle.TWINTAILS -> {
                canvas.drawArc(RectF(-r * 1.06f, -r * 1.12f, r * 1.06f, r * 0.35f), 180f, 180f, true, fillPaint)
                canvas.drawArc(RectF(-r * 1.06f, -r * 1.12f, r * 1.06f, r * 0.35f), 180f, 180f, false, strokePaint)
                fillPaint.color = Color.rgb(244, 63, 94)
                canvas.drawCircle(-r * 1.02f, -r * 0.24f, r * 0.16f, fillPaint)
                canvas.drawCircle(r * 1.02f, -r * 0.24f, r * 0.16f, fillPaint)
            }
            HairStyle.BRAID -> {
                canvas.drawArc(RectF(-r * 1.06f, -r * 1.12f, r * 1.06f, r * 0.35f), 180f, 180f, true, fillPaint)
                canvas.drawArc(RectF(-r * 1.06f, -r * 1.12f, r * 1.06f, r * 0.35f), 180f, 180f, false, strokePaint)
            }
            HairStyle.BUN -> {
                canvas.drawCircle(0f, -r * 1.24f, r * 0.42f, fillPaint)
                canvas.drawCircle(0f, -r * 1.24f, r * 0.42f, strokePaint)
                canvas.drawArc(RectF(-r * 1.05f, -r * 1.08f, r * 1.05f, r * 0.32f), 180f, 180f, true, fillPaint)
                canvas.drawArc(RectF(-r * 1.05f, -r * 1.08f, r * 1.05f, r * 0.32f), 180f, 180f, false, strokePaint)
            }
            HairStyle.MOHAWK -> {
                val p = Path().apply {
                    moveTo(-r * 0.28f, -r * 0.72f)
                    lineTo(-r * 0.20f, -r * 1.56f); lineTo(r * 0.20f, -r * 1.56f); lineTo(r * 0.28f, -r * 0.72f); close()
                }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            HairStyle.SIDE_PART -> {
                val p = Path().apply {
                    moveTo(-r * 1.04f, -r * 0.14f)
                    arcTo(RectF(-r * 1.05f, -r * 1.18f, r * 1.05f, r * 0.55f), 180f, 180f, false)
                    quadTo(r * 0.2f, -r * 0.52f, -r * 0.35f, -r * 0.85f)
                    quadTo(-r * 0.75f, -r * 0.42f, -r * 1.04f, -r * 0.14f); close()
                }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            HairStyle.WAVY -> {
                val p = Path().apply {
                    moveTo(-r * 1.12f, -r * 0.1f)
                    quadTo(-r * 1.0f, -r * 1.3f, 0f, -r * 1.12f)
                    quadTo(r * 1.0f, -r * 1.3f, r * 1.12f, -r * 0.1f)
                    quadTo(r * 0.5f, -r * 0.62f, 0f, -r * 0.52f)
                    quadTo(-r * 0.5f, -r * 0.62f, -r * 1.12f, -r * 0.1f); close()
                }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            HairStyle.BALD -> {}
        }
    }

    private fun drawEars(canvas: Canvas, r: Float, skin: Int, outlineColor: Int, outW: Float, style: EarStyle) {
        val er = when (style) {
            EarStyle.BIG -> r * 0.29f
            EarStyle.SMALL -> r * 0.14f
            else -> r * 0.2f
        }
        fillPaint.color = skin
        strokePaint.color = outlineColor; strokePaint.strokeWidth = outW
        if (style == EarStyle.POINTED_ELF) {
            val lp = Path().apply { moveTo(-r * 0.90f, -r * 0.04f); lineTo(-r * 1.38f, -r * 0.26f); lineTo(-r * 0.92f, r * 0.22f); close() }
            val rp = Path().apply { moveTo(r * 0.90f, -r * 0.04f); lineTo(r * 1.38f, -r * 0.26f); lineTo(r * 0.92f, r * 0.22f); close() }
            canvas.drawPath(lp, fillPaint); canvas.drawPath(lp, strokePaint)
            canvas.drawPath(rp, fillPaint); canvas.drawPath(rp, strokePaint)
        } else {
            canvas.drawCircle(-r * 0.98f, r * 0.08f, er, fillPaint)
            canvas.drawCircle(-r * 0.98f, r * 0.08f, er, strokePaint)
            canvas.drawCircle(r * 0.98f, r * 0.08f, er, fillPaint)
            canvas.drawCircle(r * 0.98f, r * 0.08f, er, strokePaint)
        }
        if (style == EarStyle.EARRINGS) {
            fillPaint.color = Color.rgb(250, 204, 21)
            canvas.drawCircle(-r * 1.0f, r * 0.34f, r * 0.09f, fillPaint)
            canvas.drawCircle(r * 1.0f, r * 0.34f, r * 0.09f, fillPaint)
        } else if (style == EarStyle.HEADPHONES) {
            strokePaint.color = Color.rgb(30, 41, 59); strokePaint.strokeWidth = (r * 0.14f).coerceAtLeast(4f)
            canvas.drawArc(RectF(-r * 1.08f, -r * 1.18f, r * 1.08f, r * 0.2f), 180f, 180f, false, strokePaint)
            fillPaint.color = Color.rgb(34, 211, 238)
            canvas.drawRoundRect(RectF(-r * 1.24f, -r * 0.18f, -r * 0.86f, r * 0.34f), 10f, 10f, fillPaint)
            canvas.drawRoundRect(RectF(r * 0.86f, -r * 0.18f, r * 1.24f, r * 0.34f), 10f, 10f, fillPaint)
        }
    }

    private fun drawNoseStyled(canvas: Canvas, r: Float, noseScale: Float, skinColor: Int, outlineColor: Int, outW: Float, style: NoseStyle) {
        val nr = r * 0.13f * noseScale
        fillPaint.color = darken(skinColor, 0.9f)
        strokePaint.color = outlineColor; strokePaint.strokeWidth = outW * 0.85f
        when (style) {
            NoseStyle.TINY -> {
                fillPaint.color = darken(skinColor, 0.72f)
                canvas.drawCircle(0f, r * 0.18f, (nr * 0.36f).coerceAtLeast(2f), fillPaint)
            }
            NoseStyle.BUTTON -> {
                val rect = RectF(-nr * 0.8f, r * 0.08f, nr * 0.8f, r * 0.08f + nr * 1.1f)
                canvas.drawOval(rect, fillPaint); canvas.drawArc(rect, 0f, 180f, false, strokePaint)
            }
            NoseStyle.POINTED -> {
                val p = Path().apply { moveTo(0f, -r * 0.02f); lineTo(nr * 1.15f, r * 0.26f); lineTo(-nr * 0.4f, r * 0.26f) }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            NoseStyle.WIDE -> {
                val rect = RectF(-nr * 1.4f, r * 0.08f, nr * 1.4f, r * 0.08f + nr * 1.2f)
                canvas.drawOval(rect, fillPaint); canvas.drawArc(rect, 0f, 180f, false, strokePaint)
            }
            NoseStyle.LONG -> {
                val rect = RectF(-nr * 0.65f, -r * 0.04f, nr * 0.65f, r * 0.36f)
                canvas.drawOval(rect, fillPaint); canvas.drawArc(rect, -20f, 220f, false, strokePaint)
            }
            NoseStyle.AQUILINE -> {
                val p = Path().apply { moveTo(-nr * 0.2f, -r * 0.04f); quadTo(nr * 1.15f, r * 0.10f, nr * 0.5f, r * 0.28f); lineTo(-nr * 0.5f, r * 0.28f) }
                canvas.drawPath(p, fillPaint); canvas.drawPath(p, strokePaint)
            }
            NoseStyle.CARTOON_BIG -> {
                val rect = RectF(-nr * 1.35f, r * 0.02f, nr * 1.35f, r * 0.34f)
                fillPaint.color = blendColor(skinColor, Color.rgb(244, 63, 94), 0.28f)
                canvas.drawOval(rect, fillPaint); canvas.drawOval(rect, strokePaint)
            }
            NoseStyle.ROUND -> {
                val rect = RectF(-nr, r * 0.04f, nr, r * 0.04f + nr * 1.65f)
                canvas.drawOval(rect, fillPaint); canvas.drawArc(rect, -30f, 240f, false, strokePaint)
            }
        }
    }

    private fun drawHeadAccessory(
        canvas: Canvas,
        r: Float,
        acc: HeadAccessory,
        shirtColor: Int,
        outlineColor: Int,
        outW: Float,
        viewAngle: CharacterViewAngle
    ) {
        if (acc == HeadAccessory.NONE) return
        val eyeY = -r * 0.08f
        val eyeSep = r * 0.36f
        val gR = r * 0.24f
        strokePaint.color = outlineColor; strokePaint.strokeWidth = outW * 1.15f
        when (acc) {
            HeadAccessory.SUNGLASSES -> if (viewAngle != CharacterViewAngle.BACK) {
                fillPaint.color = Color.rgb(15, 23, 42)
                canvas.drawRoundRect(RectF(-eyeSep - gR, eyeY - gR * 0.72f, -eyeSep + gR, eyeY + gR * 0.78f), 8f, 8f, fillPaint)
                canvas.drawRoundRect(RectF(eyeSep - gR, eyeY - gR * 0.72f, eyeSep + gR, eyeY + gR * 0.78f), 8f, 8f, fillPaint)
                canvas.drawLine(-eyeSep + gR, eyeY - 2f, eyeSep - gR, eyeY - 2f, strokePaint)
            }
            HeadAccessory.GLASSES_ROUND -> if (viewAngle != CharacterViewAngle.BACK) {
                canvas.drawCircle(-eyeSep, eyeY, gR, strokePaint)
                canvas.drawCircle(eyeSep, eyeY, gR, strokePaint)
                canvas.drawLine(-eyeSep + gR, eyeY, eyeSep - gR, eyeY, strokePaint)
            }
            HeadAccessory.GLASSES_SQUARE -> if (viewAngle != CharacterViewAngle.BACK) {
                canvas.drawRect(-eyeSep - gR, eyeY - gR * 0.78f, -eyeSep + gR, eyeY + gR * 0.78f, strokePaint)
                canvas.drawRect(eyeSep - gR, eyeY - gR * 0.78f, eyeSep + gR, eyeY + gR * 0.78f, strokePaint)
                canvas.drawLine(-eyeSep + gR, eyeY, eyeSep - gR, eyeY, strokePaint)
            }
            HeadAccessory.HAT_FEDORA -> {
                fillPaint.color = darken(shirtColor, 0.52f)
                canvas.drawOval(RectF(-r * 1.48f, -r * 0.72f, r * 1.48f, -r * 0.42f), fillPaint)
                canvas.drawRoundRect(RectF(-r * 0.88f, -r * 1.48f, r * 0.88f, -r * 0.56f), 14f, 14f, fillPaint)
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawRect(-r * 0.88f, -r * 0.74f, r * 0.88f, -r * 0.60f, fillPaint)
            }
            HeadAccessory.CROWN -> {
                fillPaint.color = Color.rgb(250, 204, 21)
                val cp = Path().apply {
                    moveTo(-r * 0.72f, -r * 0.84f); lineTo(-r * 0.68f, -r * 1.48f)
                    lineTo(-r * 0.24f, -r * 1.08f); lineTo(0f, -r * 1.62f)
                    lineTo(r * 0.24f, -r * 1.08f); lineTo(r * 0.68f, -r * 1.48f)
                    lineTo(r * 0.72f, -r * 0.84f); close()
                }
                canvas.drawPath(cp, fillPaint); canvas.drawPath(cp, strokePaint)
            }
            HeadAccessory.BEANIE -> {
                fillPaint.color = shirtColor
                canvas.drawArc(RectF(-r * 1.08f, -r * 1.38f, r * 1.08f, r * 0.08f), 180f, 180f, true, fillPaint)
                canvas.drawRoundRect(RectF(-r * 1.12f, -r * 0.74f, r * 1.12f, -r * 0.46f), 10f, 10f, fillPaint)
                canvas.drawCircle(0f, -r * 1.42f, r * 0.18f, fillPaint)
            }
            HeadAccessory.BANDANA -> {
                fillPaint.color = Color.rgb(220, 38, 38)
                canvas.drawRect(-r * 1.02f, -r * 0.78f, r * 1.02f, -r * 0.50f, fillPaint)
                canvas.drawRect(-r * 1.02f, -r * 0.78f, r * 1.02f, -r * 0.50f, strokePaint)
            }
            HeadAccessory.HEADBAND -> {
                fillPaint.color = Color.rgb(34, 211, 238)
                canvas.drawRoundRect(RectF(-r * 1.04f, -r * 0.74f, r * 1.04f, -r * 0.54f), 8f, 8f, fillPaint)
            }
            HeadAccessory.BOW -> {
                fillPaint.color = Color.rgb(244, 63, 94)
                canvas.drawOval(RectF(-r * 0.56f, -r * 1.24f, 0f, -r * 0.86f), fillPaint)
                canvas.drawOval(RectF(0f, -r * 1.24f, r * 0.56f, -r * 0.86f), fillPaint)
                canvas.drawCircle(0f, -r * 1.05f, r * 0.14f, fillPaint)
            }
            HeadAccessory.TURBAN -> {
                fillPaint.color = Color.rgb(248, 250, 252)
                canvas.drawOval(RectF(-r * 1.16f, -r * 1.44f, r * 1.16f, -r * 0.42f), fillPaint)
                canvas.drawOval(RectF(-r * 1.16f, -r * 1.44f, r * 1.16f, -r * 0.42f), strokePaint)
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawCircle(0f, -r * 0.94f, r * 0.14f, fillPaint)
            }
            HeadAccessory.HELMET -> {
                fillPaint.color = Color.rgb(100, 116, 139)
                canvas.drawArc(RectF(-r * 1.16f, -r * 1.28f, r * 1.16f, r * 0.25f), 180f, 180f, true, fillPaint)
                canvas.drawArc(RectF(-r * 1.16f, -r * 1.28f, r * 1.16f, r * 0.25f), 180f, 180f, false, strokePaint)
                fillPaint.color = Color.rgb(56, 189, 248)
                canvas.drawRoundRect(RectF(-r * 0.68f, -r * 0.50f, r * 0.68f, -r * 0.28f), 8f, 8f, fillPaint)
            }
            HeadAccessory.EARMUFFS -> {
                strokePaint.color = Color.rgb(244, 63, 94); strokePaint.strokeWidth = (r * 0.12f).coerceAtLeast(3f)
                canvas.drawArc(RectF(-r * 1.08f, -r * 1.16f, r * 1.08f, r * 0.2f), 180f, 180f, false, strokePaint)
                fillPaint.color = Color.rgb(244, 63, 94)
                canvas.drawCircle(-r * 1.08f, r * 0.08f, r * 0.28f, fillPaint)
                canvas.drawCircle(r * 1.08f, r * 0.08f, r * 0.28f, fillPaint)
            }
            HeadAccessory.HALO -> {
                strokePaint.color = Color.rgb(250, 204, 21); strokePaint.strokeWidth = (r * 0.11f).coerceAtLeast(3f)
                canvas.drawOval(RectF(-r * 0.68f, -r * 1.66f, r * 0.68f, -r * 1.38f), strokePaint)
            }
            HeadAccessory.NONE -> {}
        }
    }

    private fun drawNeckAccessory(
        canvas: Canvas,
        torsoH: Float,
        halfW: Float,
        acc: NeckAccessory,
        shirtColor: Int,
        outlineColor: Int,
        outW: Float
    ) {
        when (acc) {
            NeckAccessory.NONE, NeckAccessory.CAPE -> {}
            NeckAccessory.SCARF -> {
                fillPaint.color = Color.rgb(220, 38, 38)
                canvas.drawRoundRect(RectF(-halfW * 0.92f, -torsoH - 6f, halfW * 0.92f, -torsoH + 14f), 8f, 8f, fillPaint)
                canvas.drawRoundRect(RectF(halfW * 0.15f, -torsoH + 6f, halfW * 0.56f, -torsoH * 0.28f), 8f, 8f, fillPaint)
            }
            NeckAccessory.TIE -> {
                fillPaint.color = Color.rgb(220, 38, 38)
                val tie = Path().apply {
                    moveTo(-halfW * 0.12f, -torsoH + 2f); lineTo(halfW * 0.12f, -torsoH + 2f)
                    lineTo(halfW * 0.18f, -torsoH * 0.34f); lineTo(0f, -torsoH * 0.18f)
                    lineTo(-halfW * 0.18f, -torsoH * 0.34f); close()
                }
                canvas.drawPath(tie, fillPaint)
            }
            NeckAccessory.BOW_TIE -> {
                fillPaint.color = Color.rgb(220, 38, 38)
                canvas.drawOval(RectF(-halfW * 0.44f, -torsoH - 4f, 0f, -torsoH + 14f), fillPaint)
                canvas.drawOval(RectF(0f, -torsoH - 4f, halfW * 0.44f, -torsoH + 14f), fillPaint)
                canvas.drawCircle(0f, -torsoH + 5f, 5f, fillPaint)
            }
            NeckAccessory.NECKLACE -> {
                strokePaint.color = Color.rgb(250, 204, 21); strokePaint.strokeWidth = outW
                canvas.drawArc(RectF(-halfW * 0.52f, -torsoH - 8f, halfW * 0.52f, -torsoH * 0.52f), 10f, 160f, false, strokePaint)
                fillPaint.color = Color.rgb(34, 211, 238)
                canvas.drawCircle(0f, -torsoH * 0.52f, 5.5f, fillPaint)
            }
            NeckAccessory.MEDAL -> {
                strokePaint.color = Color.rgb(220, 38, 38); strokePaint.strokeWidth = outW * 1.1f
                canvas.drawLine(-halfW * 0.28f, -torsoH, 0f, -torsoH * 0.56f, strokePaint)
                canvas.drawLine(halfW * 0.28f, -torsoH, 0f, -torsoH * 0.56f, strokePaint)
                fillPaint.color = Color.rgb(250, 204, 21)
                canvas.drawCircle(0f, -torsoH * 0.50f, 10f, fillPaint)
                strokePaint.color = outlineColor; strokePaint.strokeWidth = outW * 0.7f
                canvas.drawCircle(0f, -torsoH * 0.50f, 10f, strokePaint)
            }
            NeckAccessory.COLLAR_FUR -> {
                fillPaint.color = Color.rgb(241, 245, 249)
                for (i in -3..3) {
                    canvas.drawCircle(i * halfW * 0.28f, -torsoH + 2f, 9f, fillPaint)
                }
            }
        }
    }

    private fun drawShoeStyled(canvas: Canvas, p: PointF, thick: Float, color: Int, skinColor: Int, outline: Int, outW: Float, dir: Float, style: ShoeStyle) {
        if (style == ShoeStyle.BAREFOOT) {
            fillPaint.color = skinColor
            val rect = RectF(p.x - thick * 0.48f, p.y - thick * 0.25f, p.x + thick * 0.85f * dir.coerceAtLeast(0.5f), p.y + thick * 0.35f)
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            return
        }
        val extraH = when (style) {
            ShoeStyle.BOOTS, ShoeStyle.HIGH_TOPS -> thick * 0.58f
            else -> 0f
        }
        val rect = if (dir > 0) {
            RectF(p.x - thick * 0.55f, p.y - thick * 0.35f - extraH, p.x + thick * 1.15f, p.y + thick * 0.45f)
        } else {
            RectF(p.x - thick * 1.15f, p.y - thick * 0.35f - extraH, p.x + thick * 0.55f, p.y + thick * 0.45f)
        }
        fillPaint.color = when (style) {
            ShoeStyle.SLIPPERS -> blendColor(color, Color.WHITE, 0.35f)
            else -> color
        }
        canvas.drawRoundRect(rect, thick * 0.36f, thick * 0.36f, fillPaint)
        strokePaint.color = outline; strokePaint.strokeWidth = outW * 0.9f
        canvas.drawRoundRect(rect, thick * 0.36f, thick * 0.36f, strokePaint)
        when (style) {
            ShoeStyle.SNEAKERS, ShoeStyle.HIGH_TOPS -> {
                fillPaint.color = Color.WHITE
                canvas.drawRect(rect.left + 2f, rect.bottom - 5f, rect.right - 2f, rect.bottom, fillPaint)
            }
            ShoeStyle.HEELS -> {
                fillPaint.color = color
                canvas.drawRect(if (dir > 0) rect.left else rect.right - 5f, rect.bottom - 2f, if (dir > 0) rect.left + 5f else rect.right, rect.bottom + 8f, fillPaint)
            }
            ShoeStyle.SANDALS -> {
                strokePaint.color = skinColor; strokePaint.strokeWidth = thick * 0.25f
                canvas.drawLine(rect.centerX() - 4f, rect.top + 3f, rect.centerX() + 4f, rect.top + 3f, strokePaint)
            }
            else -> {}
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

    private fun blendColor(a: Int, b: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        return Color.argb(
            255,
            (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt().coerceIn(0, 255),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt().coerceIn(0, 255),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt().coerceIn(0, 255)
        )
    }
}
