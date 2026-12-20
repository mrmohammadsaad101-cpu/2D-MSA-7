package com.example.msa7.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight, zero-dependency JSON codec using org.json for Room persistence
 * and editable project archive export/import.
 */
object JsonCodec {

    fun expressionParamsToJson(p: ExpressionParams): String = JSONObject().apply {
        put("lbh", p.leftBrowHeight.toDouble())
        put("rbh", p.rightBrowHeight.toDouble())
        put("lba", p.leftBrowAngle.toDouble())
        put("rba", p.rightBrowAngle.toDouble())
        put("leo", p.leftEyeOpen.toDouble())
        put("reo", p.rightEyeOpen.toDouble())
        put("px", p.pupilX.toDouble())
        put("py", p.pupilY.toDouble())
        put("ps", p.pupilSize.toDouble())
        put("ms", p.mouthShape.name)
        put("mc", p.mouthCurve.toDouble())
        put("mo", p.mouthOpen.toDouble())
        put("jd", p.jawDrop.toDouble())
        put("cb", p.cheekBlush.toDouble())
        put("t", p.showTears)
        put("ht", p.heavyTears)
        put("sw", p.showSweatDrop)
        put("av", p.showAngerVein)
        put("sp", p.showSparkle)
        put("sf", p.showShadowForehead)
        put("dz", p.showDizzySpirals)
    }.toString()

    fun expressionParamsFromJson(raw: String): ExpressionParams = runCatching {
        val o = JSONObject(raw)
        ExpressionParams(
            leftBrowHeight = o.optDouble("lbh", 0.0).toFloat(),
            rightBrowHeight = o.optDouble("rbh", 0.0).toFloat(),
            leftBrowAngle = o.optDouble("lba", 0.0).toFloat(),
            rightBrowAngle = o.optDouble("rba", 0.0).toFloat(),
            leftEyeOpen = o.optDouble("leo", 1.0).toFloat(),
            rightEyeOpen = o.optDouble("reo", 1.0).toFloat(),
            pupilX = o.optDouble("px", 0.0).toFloat(),
            pupilY = o.optDouble("py", 0.0).toFloat(),
            pupilSize = o.optDouble("ps", 1.0).toFloat(),
            mouthShape = runCatching { VisemeShape.valueOf(o.optString("ms", "CLOSED")) }.getOrDefault(VisemeShape.CLOSED),
            mouthCurve = o.optDouble("mc", 0.0).toFloat(),
            mouthOpen = o.optDouble("mo", 0.0).toFloat(),
            jawDrop = o.optDouble("jd", 0.0).toFloat(),
            cheekBlush = o.optDouble("cb", 0.0).toFloat(),
            showTears = o.optBoolean("t", false),
            heavyTears = o.optBoolean("ht", false),
            showSweatDrop = o.optBoolean("sw", false),
            showAngerVein = o.optBoolean("av", false),
            showSparkle = o.optBoolean("sp", false),
            showShadowForehead = o.optBoolean("sf", false),
            showDizzySpirals = o.optBoolean("dz", false)
        )
    }.getOrDefault(ExpressionParams())

    fun bonePoseToJson(b: BonePose): String = JSONObject().apply {
        put("rx", b.rootX.toDouble()); put("ry", b.rootY.toDouble())
        put("ha", b.hipAngle.toDouble()); put("sa", b.spineAngle.toDouble())
        put("hd", b.headAngle.toDouble())
        put("ual", b.upperArmL.toDouble()); put("fl", b.forearmL.toDouble())
        put("uar", b.upperArmR.toDouble()); put("fr", b.forearmR.toDouble())
        put("tl", b.thighL.toDouble()); put("cl", b.calfL.toDouble())
        put("tr", b.thighR.toDouble()); put("cr", b.calfR.toDouble())
        put("sx", b.squashX.toDouble()); put("sy", b.squashY.toDouble())
    }.toString()

    fun bonePoseFromJson(raw: String): BonePose = runCatching {
        val o = JSONObject(raw)
        BonePose(
            rootX = o.optDouble("rx", 0.0).toFloat(),
            rootY = o.optDouble("ry", 0.0).toFloat(),
            hipAngle = o.optDouble("ha", 0.0).toFloat(),
            spineAngle = o.optDouble("sa", 0.0).toFloat(),
            headAngle = o.optDouble("hd", 0.0).toFloat(),
            upperArmL = o.optDouble("ual", 12.0).toFloat(),
            forearmL = o.optDouble("fl", -10.0).toFloat(),
            upperArmR = o.optDouble("uar", -12.0).toFloat(),
            forearmR = o.optDouble("fr", 10.0).toFloat(),
            thighL = o.optDouble("tl", 4.0).toFloat(),
            calfL = o.optDouble("cl", 0.0).toFloat(),
            thighR = o.optDouble("tr", -4.0).toFloat(),
            calfR = o.optDouble("cr", 0.0).toFloat(),
            squashX = o.optDouble("sx", 1.0).toFloat(),
            squashY = o.optDouble("sy", 1.0).toFloat()
        )
    }.getOrDefault(BonePose())

    fun scenePayloadToJson(scene: SceneModel): String = JSONObject().apply {
        put("transition", scene.transition.name)
        put("parallax", scene.parallaxDepth.toDouble())
        put("duck", scene.autoDuckMusic)
        put("capStyle", scene.captionConfig.style.name)
        put("capPos", scene.captionConfig.position.name)
        put("capScale", scene.captionConfig.fontScale.toDouble())
        put("capAccent", scene.captionConfig.accentColorHex)
        put("safeZone", scene.safeZoneGuide.name)
        put("showGrid", scene.showGrid)
        put("gridSnap", scene.gridSnap)
        put("ckEn", scene.chromaKeyEnabled)
        put("ckCol", scene.chromaKeyColorHex)
        put("ckTol", scene.chromaKeyTolerance.toDouble())
        put("ckSoft", scene.chromaKeySoftness.toDouble())
        put("ckSpill", scene.chromaKeySpill.toDouble())
        put("mutedTracks", JSONArray(scene.mutedTracks.toList()))
        put("lockedTracks", JSONArray(scene.lockedTracks.toList()))
        put("hiddenTracks", JSONArray(scene.hiddenTracks.toList()))
        put("camera", JSONObject().apply {
            put("zoom", scene.camera.zoom.toDouble())
            put("panX", scene.camera.panX.toDouble())
            put("panY", scene.camera.panY.toDouble())
            put("rot", scene.camera.rotation.toDouble())
            put("shot", scene.camera.shotLabel)
            put("shake", scene.camera.shakeIntensity.toDouble())
        })
        put("camKeys", JSONArray().apply {
            scene.cameraKeyframes.forEach { ck ->
                put(JSONObject().apply {
                    put("id", ck.id); put("t", ck.timeMs); put("ease", ck.easing.name)
                    put("zoom", ck.state.zoom.toDouble()); put("panX", ck.state.panX.toDouble())
                    put("panY", ck.state.panY.toDouble()); put("rot", ck.state.rotation.toDouble())
                    put("shot", ck.state.shotLabel); put("shake", ck.state.shakeIntensity.toDouble())
                })
            }
        })
        put("characters", JSONArray().apply {
            scene.characters.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.characterId)
                    put("x", c.x.toDouble()); put("y", c.y.toDouble())
                    put("scale", c.scale.toDouble())
                    put("fr", c.facingRight)
                    put("fv", c.flipVertical)
                    put("lk", c.isLocked)
                    put("act", c.activeActionId)
                    put("exp", c.activeExpressionId)
                    put("z", c.zOrder)
                    c.manualPoseOverride?.let { put("pose", bonePoseToJson(it)) }
                    c.customExpressionOverride?.let { put("cexp", expressionParamsToJson(it)) }
                })
            }
        })
        put("clips", JSONArray().apply {
            scene.clips.forEach { cl ->
                put(JSONObject().apply {
                    put("id", cl.id); put("cid", cl.characterId)
                    put("aid", cl.actionId); put("eid", cl.expressionId)
                    put("s", cl.startMs); put("e", cl.endMs)
                    put("sx", cl.startX.toDouble()); put("ex", cl.endX.toDouble())
                    put("sp", cl.speed.toDouble()); put("in", cl.intensity.toDouble())
                    put("fr", cl.facingRight); put("rev", cl.reversed)
                    put("ease", cl.easing.name); put("bl", cl.blendInMs)
                    put("ant", cl.anticipation.toDouble())
                    put("ovs", cl.overshoot.toDouble())
                    put("sq", cl.squashStretch.toDouble())
                })
            }
        })
        put("props", JSONArray().apply {
            scene.props.forEach { pr ->
                put(JSONObject().apply {
                    put("id", pr.id); put("k", pr.kind.name); put("lbl", pr.label)
                    put("x", pr.x.toDouble()); put("y", pr.y.toDouble())
                    put("sc", pr.scale.toDouble()); put("rot", pr.rotation.toDouble())
                    put("col", pr.colorHex)
                    pr.attachedCharacterId?.let { put("acid", it) }
                    pr.attachedHand?.let { put("ah", it) }
                })
            }
        })
        put("dialogue", JSONArray().apply {
            scene.dialogue.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("cid", d.characterId); put("txt", d.text)
                    put("s", d.startMs); put("dur", d.durationMs); put("emo", d.emotionTag)
                })
            }
        })
        put("audio", JSONArray().apply {
            scene.audioClips.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("lbl", a.label); put("fp", a.filePath)
                    a.characterId?.let { put("cid", it) }
                    put("s", a.startMs); put("dur", a.durationMs); put("vol", a.volume.toDouble())
                    put("kind", a.kind.name)
                    put("wf", JSONArray().apply { a.waveform.forEach { put(it.toDouble()) } })
                })
            }
        })
        put("celFrames", JSONArray().apply {
            scene.celFrames.forEach { f ->
                put(JSONObject().apply {
                    put("idx", f.index); put("exp", f.exposure)
                    put("layers", JSONArray().apply {
                        f.layers.forEach { l ->
                            put(JSONObject().apply {
                                put("id", l.id); put("name", l.name)
                                put("vis", l.visible); put("lock", l.locked)
                                put("op", l.opacity.toDouble())
                                put("strokes", JSONArray().apply {
                                    l.strokes.forEach { st ->
                                        put(JSONObject().apply {
                                            put("id", st.id); put("t", st.tool.name)
                                            put("c", st.colorArgb); put("w", st.strokeWidth.toDouble())
                                            put("a", st.alpha.toDouble())
                                            put("pts", JSONArray().apply {
                                                st.points.forEach { pt ->
                                                    put(JSONObject().apply {
                                                        put("x", pt.x.toDouble()); put("y", pt.y.toDouble())
                                                    })
                                                }
                                            })
                                        })
                                    }
                                })
                            })
                        }
                    })
                })
            }
        })
    }.toString()

    fun applyScenePayload(base: SceneModel, raw: String): SceneModel = runCatching {
        val o = JSONObject(raw)
        val transition = runCatching { SceneTransition.valueOf(o.optString("transition", "CROSS_DISSOLVE")) }.getOrDefault(SceneTransition.CROSS_DISSOLVE)
        val parallax = o.optDouble("parallax", 0.55).toFloat().coerceIn(0f, 1f)
        val autoDuck = o.optBoolean("duck", true)
        val captionConfig = CaptionConfig(
            style = runCatching { CaptionStyle.valueOf(o.optString("capStyle", "CLASSIC_BOX")) }.getOrDefault(CaptionStyle.CLASSIC_BOX),
            position = runCatching { CaptionPosition.valueOf(o.optString("capPos", "BOTTOM")) }.getOrDefault(CaptionPosition.BOTTOM),
            fontScale = o.optDouble("capScale", 1.0).toFloat().coerceIn(0.65f, 1.65f),
            accentColorHex = o.optLong("capAccent", 0xFFFF9F43)
        )
        val safeZone = runCatching { SafeZoneGuide.valueOf(o.optString("safeZone", "NONE")) }.getOrDefault(SafeZoneGuide.NONE)
        val showGrid = o.optBoolean("showGrid", false)
        val gridSnap = o.optBoolean("gridSnap", false)
        val ckEn = o.optBoolean("ckEn", false)
        val ckCol = o.optLong("ckCol", 0xFF00B140)
        val ckTol = o.optDouble("ckTol", 0.28).toFloat().coerceIn(0.05f, 0.75f)
        val ckSoft = o.optDouble("ckSoft", 0.10).toFloat().coerceIn(0f, 0.35f)
        val ckSpill = o.optDouble("ckSpill", 0.35).toFloat().coerceIn(0f, 1f)
        fun readSet(key: String): Set<String> {
            val arr = o.optJSONArray(key) ?: return emptySet()
            return buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }.filter { it.isNotBlank() }.toSet()
        }
        val mutedTracks = readSet("mutedTracks")
        val lockedTracks = readSet("lockedTracks")
        val hiddenTracks = readSet("hiddenTracks")
        val camObj = o.optJSONObject("camera")
        val camera = if (camObj != null) CameraState(
            zoom = camObj.optDouble("zoom", 1.0).toFloat(),
            panX = camObj.optDouble("panX", 0.0).toFloat(),
            panY = camObj.optDouble("panY", 0.0).toFloat(),
            rotation = camObj.optDouble("rot", 0.0).toFloat(),
            shotLabel = camObj.optString("shot", "Wide Shot"),
            shakeIntensity = camObj.optDouble("shake", 0.0).toFloat()
        ) else base.camera

        val camKeys = mutableListOf<CameraKeyframe>()
        o.optJSONArray("camKeys")?.let { arr ->
            for (i in 0 until arr.length()) {
                val ck = arr.getJSONObject(i)
                camKeys.add(CameraKeyframe(
                    id = ck.optString("id"),
                    timeMs = ck.optLong("t", 0L),
                    easing = runCatching { EasingCurve.valueOf(ck.optString("ease", "EASE_IN_OUT")) }.getOrDefault(EasingCurve.EASE_IN_OUT),
                    state = CameraState(
                        zoom = ck.optDouble("zoom", 1.0).toFloat(),
                        panX = ck.optDouble("panX", 0.0).toFloat(),
                        panY = ck.optDouble("panY", 0.0).toFloat(),
                        rotation = ck.optDouble("rot", 0.0).toFloat(),
                        shotLabel = ck.optString("shot", "Shot"),
                        shakeIntensity = ck.optDouble("shake", 0.0).toFloat()
                    )
                ))
            }
        }

        val chars = mutableListOf<SceneCharacterInstance>()
        o.optJSONArray("characters")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                chars.add(SceneCharacterInstance(
                    characterId = c.getString("id"),
                    x = c.optDouble("x", 0.35).toFloat(),
                    y = c.optDouble("y", 0.78).toFloat(),
                    scale = c.optDouble("scale", 1.0).toFloat(),
                    facingRight = c.optBoolean("fr", true),
                    flipVertical = c.optBoolean("fv", false),
                    isLocked = c.optBoolean("lk", false),
                    activeActionId = c.optString("act", "act_idle_breathe"),
                    activeExpressionId = c.optString("exp", "exp_smiling"),
                    zOrder = c.optInt("z", i + 1),
                    manualPoseOverride = if (c.has("pose")) bonePoseFromJson(c.getString("pose")) else null,
                    customExpressionOverride = if (c.has("cexp")) expressionParamsFromJson(c.getString("cexp")) else null
                ))
            }
        }

        val clips = mutableListOf<CharacterTimelineClip>()
        o.optJSONArray("clips")?.let { arr ->
            for (i in 0 until arr.length()) {
                val cl = arr.getJSONObject(i)
                clips.add(CharacterTimelineClip(
                    id = cl.optString("id"),
                    characterId = cl.getString("cid"),
                    actionId = cl.optString("aid", "act_idle_breathe"),
                    expressionId = cl.optString("eid", "exp_smiling"),
                    startMs = cl.optLong("s", 0L),
                    endMs = cl.optLong("e", 2000L),
                    startX = cl.optDouble("sx", 0.5).toFloat(),
                    endX = cl.optDouble("ex", 0.5).toFloat(),
                    speed = cl.optDouble("sp", 1.0).toFloat(),
                    intensity = cl.optDouble("in", 1.0).toFloat(),
                    facingRight = cl.optBoolean("fr", true),
                    reversed = cl.optBoolean("rev", false),
                    easing = runCatching { EasingCurve.valueOf(cl.optString("ease", "EASE_IN_OUT")) }.getOrDefault(EasingCurve.EASE_IN_OUT),
                    blendInMs = cl.optLong("bl", 220L),
                    anticipation = cl.optDouble("ant", 0.0).toFloat().coerceIn(0f, 1f),
                    overshoot = cl.optDouble("ovs", 0.0).toFloat().coerceIn(0f, 1f),
                    squashStretch = cl.optDouble("sq", 0.0).toFloat().coerceIn(0f, 1f)
                ))
            }
        }

        val props = mutableListOf<SceneProp>()
        o.optJSONArray("props")?.let { arr ->
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val kind = runCatching { PropKind.valueOf(p.getString("k")) }.getOrDefault(PropKind.BAG)
                props.add(SceneProp(
                    id = p.optString("id"),
                    kind = kind,
                    label = p.optString("lbl", kind.label),
                    x = p.optDouble("x", 0.5).toFloat(),
                    y = p.optDouble("y", 0.72).toFloat(),
                    scale = p.optDouble("sc", 1.0).toFloat(),
                    rotation = p.optDouble("rot", 0.0).toFloat(),
                    colorHex = p.optLong("col", 0xFF64748B),
                    attachedCharacterId = p.optString("acid").takeIf { it.isNotBlank() },
                    attachedHand = p.optString("ah").takeIf { it.isNotBlank() }
                ))
            }
        }

        val dialogue = mutableListOf<DialogueLine>()
        o.optJSONArray("dialogue")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                dialogue.add(DialogueLine(
                    id = d.optString("id"),
                    characterId = d.getString("cid"),
                    text = d.optString("txt"),
                    startMs = d.optLong("s", 0L),
                    durationMs = d.optLong("dur", 2000L),
                    emotionTag = d.optString("emo", "neutral")
                ))
            }
        }

        val audio = mutableListOf<AudioClip>()
        o.optJSONArray("audio")?.let { arr ->
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                val wf = mutableListOf<Float>()
                a.optJSONArray("wf")?.let { wArr ->
                    for (j in 0 until wArr.length()) wf.add(wArr.optDouble(j, 0.0).toFloat())
                }
                audio.add(AudioClip(
                    id = a.optString("id"),
                    label = a.optString("lbl", "Voice Clip"),
                    filePath = a.optString("fp"),
                    characterId = a.optString("cid").takeIf { it.isNotBlank() },
                    startMs = a.optLong("s", 0L),
                    durationMs = a.optLong("dur", 2000L),
                    volume = a.optDouble("vol", 1.0).toFloat(),
                    kind = runCatching { AudioTrackKind.valueOf(a.optString("kind", "VOICE")) }.getOrDefault(AudioTrackKind.VOICE),
                    waveform = wf
                ))
            }
        }

        val cels = mutableListOf<CelFrame>()
        o.optJSONArray("celFrames")?.let { arr ->
            for (i in 0 until arr.length()) {
                val f = arr.getJSONObject(i)
                val layers = mutableListOf<DrawingLayer>()
                f.optJSONArray("layers")?.let { lArr ->
                    for (j in 0 until lArr.length()) {
                        val l = lArr.getJSONObject(j)
                        val strokes = mutableListOf<DrawingStroke>()
                        l.optJSONArray("strokes")?.let { sArr ->
                            for (k in 0 until sArr.length()) {
                                val st = sArr.getJSONObject(k)
                                val pts = mutableListOf<StrokePoint>()
                                st.optJSONArray("pts")?.let { pArr ->
                                    for (m in 0 until pArr.length()) {
                                        val pt = pArr.getJSONObject(m)
                                        pts.add(StrokePoint(pt.optDouble("x").toFloat(), pt.optDouble("y").toFloat()))
                                    }
                                }
                                strokes.add(DrawingStroke(
                                    id = st.optString("id"),
                                    tool = runCatching { DrawingTool.valueOf(st.optString("t", "PEN")) }.getOrDefault(DrawingTool.PEN),
                                    colorArgb = st.optLong("c", 0xFF000000),
                                    strokeWidth = st.optDouble("w", 4.0).toFloat(),
                                    alpha = st.optDouble("a", 1.0).toFloat(),
                                    points = pts
                                ))
                            }
                        }
                        layers.add(DrawingLayer(
                            id = l.optString("id"),
                            name = l.optString("name", "Layer ${j + 1}"),
                            visible = l.optBoolean("vis", true),
                            locked = l.optBoolean("lock", false),
                            opacity = l.optDouble("op", 1.0).toFloat(),
                            strokes = strokes
                        ))
                    }
                }
                cels.add(CelFrame(
                    index = f.optInt("idx", i),
                    exposure = f.optInt("exp", 2),
                    layers = layers.ifEmpty { listOf(DrawingLayer(name = "Ink Layer")) }
                ))
            }
        }

        base.copy(
            transition = transition,
            parallaxDepth = parallax,
            autoDuckMusic = autoDuck,
            captionConfig = captionConfig,
            safeZoneGuide = safeZone,
            showGrid = showGrid,
            gridSnap = gridSnap,
            chromaKeyEnabled = ckEn,
            chromaKeyColorHex = ckCol,
            chromaKeyTolerance = ckTol,
            chromaKeySoftness = ckSoft,
            chromaKeySpill = ckSpill,
            camera = camera,
            cameraKeyframes = camKeys,
            characters = chars,
            clips = clips,
            props = props,
            dialogue = dialogue,
            audioClips = audio,
            celFrames = cels.ifEmpty { listOf(CelFrame(index = 0)) },
            mutedTracks = mutedTracks,
            lockedTracks = lockedTracks,
            hiddenTracks = hiddenTracks
        )
    }.getOrDefault(base)

    fun stringListToJson(list: List<String>): String = JSONArray(list).toString()

    fun stringListFromJson(raw: String): List<String> = runCatching {
        val a = JSONArray(raw)
        (0 until a.length()).map { a.getString(it) }
    }.getOrDefault(emptyList())
}
