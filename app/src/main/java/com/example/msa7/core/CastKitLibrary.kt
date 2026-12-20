package com.example.msa7.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Reusable Character & Rig Template Kits (Cast Kits).
 * Lets creators maintain consistent series outfits, rigs, voices, and starter poses in one tap.
 */
object CastKitLibrary {

    val builtIn: List<CharacterKit> = listOf(
        CharacterKit(
            id = "kit_cairo_lead",
            name = "Cairo Lead",
            description = "Warm Egyptian sitcom hero with moustache, classic blue shirt, and baritone voice.",
            style = StudioStyle.CARTOON_2D,
            bodyType = BodyType.CLASSIC,
            skinColorHex = 0xFFD9A077,
            hairColorHex = 0xFF1C1B22,
            shirtColorHex = 0xFF2563EB,
            pantsColorHex = 0xFF1E293B,
            shoesColorHex = 0xFF4B2E1E,
            eyeColorHex = 0xFF3E2723,
            hairStyle = HairStyle.SHORT,
            facialHair = FacialHairStyle.MOUSTACHE,
            noseScale = 1.15f,
            voiceProfileName = "Egyptian Comedy (AR-EG)",
            voicePitch = 0.94f,
            voiceSpeed = 1.02f,
            defaultActionId = "act_wave",
            defaultExpressionId = "exp_happy",
            isBuiltIn = true
        ),
        CharacterKit(
            id = "kit_studio_host",
            name = "Studio Host",
            description = "Crisp presenter with glasses, teal blazer, bright alto voice.",
            style = StudioStyle.FLAT_MODERN,
            bodyType = BodyType.ANIME,
            skinColorHex = 0xFFE8B896,
            hairColorHex = 0xFF2E1A16,
            shirtColorHex = 0xFF0D9488,
            pantsColorHex = 0xFF334155,
            shoesColorHex = 0xFF1E293B,
            eyeColorHex = 0xFF155E75,
            hairStyle = HairStyle.BOB,
            hasGlasses = true,
            eyeScale = 1.12f,
            voiceProfileName = "Bright Alto (EN)",
            voicePitch = 1.12f,
            voiceSpeed = 1.0f,
            defaultActionId = "act_idle_breathe",
            defaultExpressionId = "exp_friendly",
            isBuiltIn = true
        ),
        CharacterKit(
            id = "kit_anime_hero",
            name = "Anime Hero",
            description = "Spiky-haired action protagonist in crimson jacket with heroic proportions.",
            style = StudioStyle.ANIME,
            bodyType = BodyType.HEROIC,
            skinColorHex = 0xFFF6D5BE,
            hairColorHex = 0xFF1C1B22,
            shirtColorHex = 0xFFDC2626,
            pantsColorHex = 0xFF1E293B,
            shoesColorHex = 0xFFDC2626,
            eyeColorHex = 0xFF2563EB,
            hairStyle = HairStyle.SPIKY,
            eyeScale = 1.18f,
            voiceProfileName = "Energetic Youth (EN)",
            voicePitch = 1.05f,
            voiceSpeed = 1.1f,
            defaultActionId = "act_dance_happy",
            defaultExpressionId = "exp_excited",
            isBuiltIn = true
        ),
        CharacterKit(
            id = "kit_chibi_buddy",
            name = "Chibi Buddy",
            description = "Expressive kid/mascot sidekick with cap, amber hoodie, and high playful pitch.",
            style = StudioStyle.CHIBI,
            bodyType = BodyType.CHIBI,
            skinColorHex = 0xFFD49870,
            hairColorHex = 0xFF4A2E1B,
            shirtColorHex = 0xFFF59E0B,
            pantsColorHex = 0xFF1F2937,
            shoesColorHex = 0xFFF8FAFC,
            hairStyle = HairStyle.CAP,
            eyeScale = 1.28f,
            noseScale = 0.8f,
            voiceProfileName = "Energetic Youth (EN)",
            voicePitch = 1.38f,
            voiceSpeed = 1.14f,
            defaultActionId = "act_wave_big",
            defaultExpressionId = "exp_very_happy",
            isBuiltIn = true
        ),
        CharacterKit(
            id = "kit_noir_detective",
            name = "Noir Detective",
            description = "Low-pitched narrator/investigator with beard and slate trench coat.",
            style = StudioStyle.SKETCH_INK,
            bodyType = BodyType.HEROIC,
            skinColorHex = 0xFFC08159,
            hairColorHex = 0xFF4A2E1B,
            shirtColorHex = 0xFF1E293B,
            pantsColorHex = 0xFF0F172A,
            shoesColorHex = 0xFF4B2E1E,
            hairStyle = HairStyle.SHORT,
            facialHair = FacialHairStyle.FULL_BEARD,
            hasGlasses = true,
            voiceProfileName = "Warm Baritone (EN)",
            voicePitch = 0.76f,
            voiceSpeed = 0.9f,
            defaultActionId = "act_idle_breathe",
            defaultExpressionId = "exp_curious",
            isBuiltIn = true
        )
    )

    fun fromCharacter(c: CharacterModel, kitName: String): CharacterKit = CharacterKit(
        name = kitName.ifBlank { "${c.name} Kit" },
        description = "Reusable cast kit saved from ${c.name}.",
        style = c.style,
        bodyType = c.bodyType,
        skinColorHex = c.skinColorHex,
        hairColorHex = c.hairColorHex,
        shirtColorHex = c.shirtColorHex,
        pantsColorHex = c.pantsColorHex,
        shoesColorHex = c.shoesColorHex,
        eyeColorHex = c.eyeColorHex,
        hairStyle = c.hairStyle,
        facialHair = c.facialHair,
        hasGlasses = c.hasGlasses,
        noseScale = c.noseScale,
        eyeScale = c.eyeScale,
        voiceProfileName = c.voiceProfileName,
        voicePitch = c.voicePitch,
        voiceSpeed = c.voiceSpeed,
        isBuiltIn = false
    )

    fun applyKitToCharacter(target: CharacterModel, kit: CharacterKit): CharacterModel = target.copy(
        style = kit.style,
        bodyType = kit.bodyType,
        skinColorHex = kit.skinColorHex,
        hairColorHex = kit.hairColorHex,
        shirtColorHex = kit.shirtColorHex,
        pantsColorHex = kit.pantsColorHex,
        shoesColorHex = kit.shoesColorHex,
        eyeColorHex = kit.eyeColorHex,
        hairStyle = kit.hairStyle,
        facialHair = kit.facialHair,
        hasGlasses = kit.hasGlasses,
        noseScale = kit.noseScale,
        eyeScale = kit.eyeScale,
        voiceProfileName = kit.voiceProfileName,
        voicePitch = kit.voicePitch,
        voiceSpeed = kit.voiceSpeed
    )

    fun spawnCharacterFromKit(kit: CharacterKit, count: Int): CharacterModel = CharacterModel(
        name = "${kit.name} ${count + 1}",
        description = kit.description,
        style = kit.style,
        bodyType = kit.bodyType,
        skinColorHex = kit.skinColorHex,
        hairColorHex = kit.hairColorHex,
        shirtColorHex = kit.shirtColorHex,
        pantsColorHex = kit.pantsColorHex,
        shoesColorHex = kit.shoesColorHex,
        eyeColorHex = kit.eyeColorHex,
        hairStyle = kit.hairStyle,
        facialHair = kit.facialHair,
        hasGlasses = kit.hasGlasses,
        noseScale = kit.noseScale,
        eyeScale = kit.eyeScale,
        voiceProfileName = kit.voiceProfileName,
        voicePitch = kit.voicePitch,
        voiceSpeed = kit.voiceSpeed
    )

    fun kitsToJson(kits: List<CharacterKit>): String = JSONArray().apply {
        kits.forEach { k ->
            put(JSONObject().apply {
                put("id", k.id)
                put("name", k.name)
                put("desc", k.description)
                put("style", k.style.name)
                put("body", k.bodyType.name)
                put("skin", k.skinColorHex)
                put("hairCol", k.hairColorHex)
                put("shirt", k.shirtColorHex)
                put("pants", k.pantsColorHex)
                put("shoes", k.shoesColorHex)
                put("eye", k.eyeColorHex)
                put("hair", k.hairStyle.name)
                put("fh", k.facialHair.name)
                put("gl", k.hasGlasses)
                put("ns", k.noseScale.toDouble())
                put("es", k.eyeScale.toDouble())
                put("vp", k.voiceProfileName)
                put("vpi", k.voicePitch.toDouble())
                put("vsp", k.voiceSpeed.toDouble())
            })
        }
    }.toString()

    fun kitsFromJson(raw: String): List<CharacterKit> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            CharacterKit(
                id = o.optString("id"),
                name = o.optString("name", "Custom Kit"),
                description = o.optString("desc", ""),
                style = runCatching { StudioStyle.valueOf(o.optString("style", "CARTOON_2D")) }.getOrDefault(StudioStyle.CARTOON_2D),
                bodyType = runCatching { BodyType.valueOf(o.optString("body", "CLASSIC")) }.getOrDefault(BodyType.CLASSIC),
                skinColorHex = o.optLong("skin", 0xFFE8B896),
                hairColorHex = o.optLong("hairCol", 0xFF1F1D24),
                shirtColorHex = o.optLong("shirt", 0xFF2563EB),
                pantsColorHex = o.optLong("pants", 0xFF1E293B),
                shoesColorHex = o.optLong("shoes", 0xFF472D20),
                eyeColorHex = o.optLong("eye", 0xFF2A1D17),
                hairStyle = runCatching { HairStyle.valueOf(o.optString("hair", "SHORT")) }.getOrDefault(HairStyle.SHORT),
                facialHair = runCatching { FacialHairStyle.valueOf(o.optString("fh", "NONE")) }.getOrDefault(FacialHairStyle.NONE),
                hasGlasses = o.optBoolean("gl", false),
                noseScale = o.optDouble("ns", 1.0).toFloat(),
                eyeScale = o.optDouble("es", 1.0).toFloat(),
                voiceProfileName = o.optString("vp", "Warm Baritone (EN)"),
                voicePitch = o.optDouble("vpi", 1.0).toFloat(),
                voiceSpeed = o.optDouble("vsp", 1.0).toFloat(),
                isBuiltIn = false
            )
        }
    }.getOrDefault(emptyList())
}
