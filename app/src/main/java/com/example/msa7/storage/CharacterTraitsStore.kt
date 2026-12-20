package com.example.msa7.storage

import android.content.Context
import com.example.msa7.core.AgeStage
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
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Zero-migration persistent store for extended CharacterTraits (body parts, accessories,
 * clothing styles, patterns, facial details, and seed).
 * Keeps an in-memory ConcurrentHashMap synchronized for fast Canvas rendering in both
 * live preview and MP4/PNG exporters.
 */
object CharacterTraitsStore {
    private const val PREF_NAME = "msa7_char_traits"
    private val cache = ConcurrentHashMap<String, CharacterTraits>()

    fun loadAll(context: Context): Map<String, CharacterTraits> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val result = mutableMapOf<String, CharacterTraits>()
        prefs.all.forEach { (id, value) ->
            val raw = value as? String ?: return@forEach
            parse(raw)?.let { traits ->
                result[id] = traits
                cache[id] = traits
            }
        }
        return result
    }

    fun get(characterId: String): CharacterTraits = cache[characterId] ?: CharacterTraits()

    fun put(context: Context, characterId: String, traits: CharacterTraits) {
        cache[characterId] = traits
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(characterId, serialize(traits))
            .apply()
    }

    fun putInMemory(characterId: String, traits: CharacterTraits) {
        cache[characterId] = traits
    }

    fun delete(context: Context, characterId: String) {
        cache.remove(characterId)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(characterId)
            .apply()
    }

    fun serialize(t: CharacterTraits): String = JSONObject().apply {
        put("g", t.gender.name)
        put("a", t.ageStage.name)
        put("hs", t.headShape.name)
        put("os", t.outfitStyle.name)
        put("sp", t.shirtPattern.name)
        put("el", t.hasEyelashes)
        put("fr", t.hasFreckles)
        put("wr", t.hasWrinkles)
        put("sc", t.hasScar)
        put("sv", t.hasSilverHairTint)
        t.randomSeed?.let { put("seed", it) }
        put("es", t.eyeShape.name)
        put("ns", t.noseStyle.name)
        put("mb", t.mouthBaseStyle.name)
        put("er", t.earStyle.name)
        put("bs", t.browStyle.name)
        put("bb", t.bodyBuild.name)
        put("ha", t.headAccessory.name)
        put("na", t.neckAccessory.name)
        put("ps", t.pantsStyle.name)
        put("sh", t.shoeStyle.name)
    }.toString()

    fun parse(raw: String): CharacterTraits? = runCatching {
        val o = JSONObject(raw)
        CharacterTraits(
            gender = runCatching { GenderPresentation.valueOf(o.optString("g", "MALE")) }.getOrDefault(GenderPresentation.MALE),
            ageStage = runCatching { AgeStage.valueOf(o.optString("a", "YOUNG_ADULT")) }.getOrDefault(AgeStage.YOUNG_ADULT),
            headShape = runCatching { HeadShape.valueOf(o.optString("hs", "OVAL")) }.getOrDefault(HeadShape.OVAL),
            outfitStyle = runCatching { OutfitStyle.valueOf(o.optString("os", "TSHIRT")) }.getOrDefault(OutfitStyle.TSHIRT),
            shirtPattern = runCatching { ShirtPattern.valueOf(o.optString("sp", "SOLID")) }.getOrDefault(ShirtPattern.SOLID),
            hasEyelashes = o.optBoolean("el", false),
            hasFreckles = o.optBoolean("fr", false),
            hasWrinkles = o.optBoolean("wr", false),
            hasScar = o.optBoolean("sc", false),
            hasSilverHairTint = o.optBoolean("sv", false),
            randomSeed = if (o.has("seed")) o.optLong("seed") else null,
            eyeShape = runCatching { EyeShape.valueOf(o.optString("es", "ROUND")) }.getOrDefault(EyeShape.ROUND),
            noseStyle = runCatching { NoseStyle.valueOf(o.optString("ns", "ROUND")) }.getOrDefault(NoseStyle.ROUND),
            mouthBaseStyle = runCatching { MouthBaseStyle.valueOf(o.optString("mb", "CLASSIC")) }.getOrDefault(MouthBaseStyle.CLASSIC),
            earStyle = runCatching { EarStyle.valueOf(o.optString("er", "NORMAL")) }.getOrDefault(EarStyle.NORMAL),
            browStyle = runCatching { BrowStyle.valueOf(o.optString("bs", "NORMAL")) }.getOrDefault(BrowStyle.NORMAL),
            bodyBuild = runCatching { BodyBuild.valueOf(o.optString("bb", "AVERAGE")) }.getOrDefault(BodyBuild.AVERAGE),
            headAccessory = runCatching { HeadAccessory.valueOf(o.optString("ha", "NONE")) }.getOrDefault(HeadAccessory.NONE),
            neckAccessory = runCatching { NeckAccessory.valueOf(o.optString("na", "NONE")) }.getOrDefault(NeckAccessory.NONE),
            pantsStyle = runCatching { PantsStyle.valueOf(o.optString("ps", "JEANS")) }.getOrDefault(PantsStyle.JEANS),
            shoeStyle = runCatching { ShoeStyle.valueOf(o.optString("sh", "SNEAKERS")) }.getOrDefault(ShoeStyle.SNEAKERS)
        )
    }.getOrNull()
}
