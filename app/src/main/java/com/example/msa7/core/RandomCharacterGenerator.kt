package com.example.msa7.core

import java.util.UUID
import kotlin.random.Random

/**
 * Lock flags so users can freeze any category while randomizing the rest.
 */
data class RandomTraitLocks(
    val lockGenderAge: Boolean = false,
    val lockHead: Boolean = false,
    val lockHair: Boolean = false,
    val lockOutfit: Boolean = false,
    val lockColors: Boolean = false,
    val lockVoice: Boolean = false
)

data class GeneratedCharacterCandidate(
    val character: CharacterModel,
    val traits: CharacterTraits,
    val seed: Long
)

/**
 * Deterministic seedable Random Character Generator supporting age stages,
 * gender presentation, head shapes, outfit styles, shirt patterns, facial
 * details (wrinkles, freckles, scars, eyelashes), harmonious palettes, and voice presets.
 */
object RandomCharacterGenerator {

    private val MALE_NAMES = listOf("Omar", "Karim", "Zaid", "Tariq", "Youssef", "Adam", "Samir", "Nabil", "Leo", "Max", "Rami", "Fadi")
    private val FEMALE_NAMES = listOf("Laila", "Nour", "Salma", "Mona", "Dina", "Hana", "Maya", "Yara", "Farah", "Zara", "Nadia", "Rana")
    private val NEUTRAL_NAMES = listOf("Sky", "Alex", "Jordan", "Noor", "Rowan", "Sage", "Ari", "KAI", "Sam", "River")

    private val SKIN_TONES = listOf(0xFFF6D5BE, 0xFFE8B896, 0xFFD9A077, 0xFFC08159, 0xFF9C613D, 0xFF6B3E26)
    private val HAIR_COLORS = listOf(0xFF1C1B22, 0xFF3E2723, 0xFF5D4037, 0xFF92400E, 0xFFD97706, 0xFFB91C1C, 0xFF475569, 0xFFCBD5E1)
    private val EYE_COLORS = listOf(0xFF2A1D17, 0xFF1E3A8A, 0xFF065F46, 0xFF78350F, 0xFF334155, 0xFF6B21A8)
    private val OUTFIT_COLORS = listOf(0xFF2563EB, 0xFF0D9488, 0xFFF59E0B, 0xFFDC2626, 0xFF7C3AED, 0xFF10B981, 0xFF1E293B, 0xFFEC4899, 0xFF0EA5E9, 0xFFEA580C)
    private val PANTS_COLORS = listOf(0xFF1E293B, 0xFF334155, 0xFF1E3A8A, 0xFF3F3F46, 0xFF57534E, 0xFF4B2E1E)
    private val SHOE_COLORS = listOf(0xFF4B2E1E, 0xFF1E293B, 0xFF7C2D12, 0xFFDC2626, 0xFFF8FAFC)

    private val VOICE_PRESETS = listOf(
        "Warm Baritone (EN)",
        "Bright Alto (EN)",
        "Energetic Youth (EN)",
        "Arabic Classic (AR)",
        "Egyptian Comedy (AR-EG)"
    )

    fun generate(
        seed: Long = System.nanoTime() and 0x7FFFFFFFL,
        baseCharacter: CharacterModel? = null,
        baseTraits: CharacterTraits? = null,
        locks: RandomTraitLocks = RandomTraitLocks()
    ): GeneratedCharacterCandidate {
        val rng = Random(seed)

        val gender = if (locks.lockGenderAge && baseTraits != null) baseTraits.gender else GenderPresentation.entries.random(rng)
        val age = if (locks.lockGenderAge && baseTraits != null) baseTraits.ageStage else AgeStage.entries.random(rng)

        val bodyType = when (age) {
            AgeStage.BABY, AgeStage.TODDLER -> BodyType.CHIBI
            AgeStage.CHILD, AgeStage.PRETEEN -> BodyType.KID
            AgeStage.TEEN -> if (rng.nextBoolean()) BodyType.ANIME else BodyType.CLASSIC
            AgeStage.ELDERLY -> BodyType.CLASSIC
            else -> if (rng.nextFloat() < 0.25f) BodyType.HEROIC else if (rng.nextFloat() < 0.5f) BodyType.ANIME else BodyType.CLASSIC
        }

        val headShape = if (locks.lockHead && baseTraits != null) baseTraits.headShape else {
            when (gender) {
                GenderPresentation.FEMALE -> listOf(HeadShape.OVAL, HeadShape.ROUND, HeadShape.TRIANGULAR).random(rng)
                GenderPresentation.MALE -> listOf(HeadShape.SQUARE, HeadShape.RECTANGULAR, HeadShape.OVAL, HeadShape.ROUND).random(rng)
                GenderPresentation.NEUTRAL -> HeadShape.entries.random(rng)
            }
        }

        val hairStyle = if (locks.lockHair && baseCharacter != null) baseCharacter.hairStyle else {
            when {
                age == AgeStage.BABY -> if (rng.nextFloat() < 0.6f) HairStyle.BALD else HairStyle.SHORT
                gender == GenderPresentation.FEMALE -> listOf(
                    HairStyle.LONG, HairStyle.PONYTAIL, HairStyle.BOB, HairStyle.CURLY, HairStyle.HIJAB,
                    HairStyle.TWINTAILS, HairStyle.BRAID, HairStyle.BUN, HairStyle.WAVY, HairStyle.AFRO, HairStyle.DREADS
                ).random(rng)
                gender == GenderPresentation.MALE -> listOf(
                    HairStyle.SHORT, HairStyle.SPIKY, HairStyle.CURLY, HairStyle.CAP, HairStyle.BALD,
                    HairStyle.AFRO, HairStyle.DREADS, HairStyle.BUZZ, HairStyle.SLICKED, HairStyle.MESSY,
                    HairStyle.MOHAWK, HairStyle.SIDE_PART, HairStyle.WAVY
                ).random(rng)
                else -> HairStyle.entries.random(rng)
            }
        }

        val facialHair = if (locks.lockHair && baseCharacter != null) baseCharacter.facialHair else {
            val canGrow = gender == GenderPresentation.MALE && age in listOf(AgeStage.YOUNG_ADULT, AgeStage.MIDDLE_AGED, AgeStage.ELDERLY)
            if (canGrow && rng.nextFloat() < 0.58f) {
                FacialHairStyle.entries.filter { it != FacialHairStyle.NONE }.random(rng)
            } else {
                FacialHairStyle.NONE
            }
        }

        val outfitStyle = if (locks.lockOutfit && baseTraits != null) baseTraits.outfitStyle else {
            val pool = when (gender) {
                GenderPresentation.FEMALE -> listOf(
                    OutfitStyle.DRESS, OutfitStyle.JACKET, OutfitStyle.HOODIE, OutfitStyle.TSHIRT,
                    OutfitStyle.COAT, OutfitStyle.TRADITIONAL, OutfitStyle.SPORTSWEAR, OutfitStyle.FANTASY,
                    OutfitStyle.FUTURISTIC, OutfitStyle.ABAYA, OutfitStyle.KIMONO, OutfitStyle.LAB_COAT,
                    OutfitStyle.DOCTOR, OutfitStyle.CHEF, OutfitStyle.SWEATER, OutfitStyle.SCHOOL_UNIFORM,
                    OutfitStyle.PAJAMAS, OutfitStyle.SUPERHERO, OutfitStyle.ASTRONAUT
                )
                GenderPresentation.MALE -> OutfitStyle.entries.filter { it != OutfitStyle.DRESS && it != OutfitStyle.ABAYA }
                GenderPresentation.NEUTRAL -> OutfitStyle.entries
            }
            pool.random(rng)
        }

        val shirtPattern = if (locks.lockOutfit && baseTraits != null) baseTraits.shirtPattern else ShirtPattern.entries.random(rng)
        val bodyBuild = if (locks.lockHead && baseTraits != null) baseTraits.bodyBuild else BodyBuild.entries.random(rng)
        val eyeShape = if (locks.lockHead && baseTraits != null) baseTraits.eyeShape else EyeShape.entries.random(rng)
        val noseStyle = if (locks.lockHead && baseTraits != null) baseTraits.noseStyle else NoseStyle.entries.random(rng)
        val mouthBaseStyle = if (locks.lockHead && baseTraits != null) baseTraits.mouthBaseStyle else MouthBaseStyle.entries.random(rng)
        val earStyle = if (locks.lockHead && baseTraits != null) baseTraits.earStyle else EarStyle.entries.random(rng)
        val browStyle = if (locks.lockHead && baseTraits != null) baseTraits.browStyle else BrowStyle.entries.random(rng)
        val pantsStyle = if (locks.lockOutfit && baseTraits != null) baseTraits.pantsStyle else {
            if (gender == GenderPresentation.FEMALE) PantsStyle.entries.random(rng)
            else PantsStyle.entries.filter { it != PantsStyle.SKIRT }.random(rng)
        }
        val shoeStyle = if (locks.lockOutfit && baseTraits != null) baseTraits.shoeStyle else {
            if (gender == GenderPresentation.FEMALE) ShoeStyle.entries.random(rng)
            else ShoeStyle.entries.filter { it != ShoeStyle.HEELS }.random(rng)
        }
        val headAccessory = if (locks.lockHead && baseTraits != null) baseTraits.headAccessory else {
            if (rng.nextFloat() < 0.48f) HeadAccessory.entries.filter { it != HeadAccessory.NONE }.random(rng)
            else HeadAccessory.NONE
        }
        val neckAccessory = if (locks.lockOutfit && baseTraits != null) baseTraits.neckAccessory else {
            if (rng.nextFloat() < 0.42f) NeckAccessory.entries.filter { it != NeckAccessory.NONE }.random(rng)
            else NeckAccessory.NONE
        }

        val skin = if (locks.lockColors && baseCharacter != null) baseCharacter.skinColorHex else SKIN_TONES.random(rng)
        val rawHair = if (locks.lockColors && baseCharacter != null) baseCharacter.hairColorHex else {
            if (age == AgeStage.ELDERLY && rng.nextFloat() < 0.75f) 0xFFCBD5E1 else HAIR_COLORS.random(rng)
        }
        val eye = if (locks.lockColors && baseCharacter != null) baseCharacter.eyeColorHex else EYE_COLORS.random(rng)
        val shirt = if (locks.lockColors && baseCharacter != null) baseCharacter.shirtColorHex else OUTFIT_COLORS.random(rng)
        val pants = if (locks.lockColors && baseCharacter != null) baseCharacter.pantsColorHex else PANTS_COLORS.random(rng)
        val shoes = if (locks.lockColors && baseCharacter != null) baseCharacter.shoesColorHex else SHOE_COLORS.random(rng)

        val hasGlasses = if (locks.lockHead && baseCharacter != null) baseCharacter.hasGlasses else (age == AgeStage.ELDERLY && rng.nextFloat() < 0.55f) || rng.nextFloat() < 0.28f
        val hasEyelashes = if (locks.lockHead && baseTraits != null) baseTraits.hasEyelashes else gender == GenderPresentation.FEMALE || rng.nextFloat() < 0.15f
        val hasFreckles = if (locks.lockHead && baseTraits != null) baseTraits.hasFreckles else (age in listOf(AgeStage.CHILD, AgeStage.PRETEEN, AgeStage.TEEN) && rng.nextFloat() < 0.35f) || rng.nextFloat() < 0.12f
        val hasWrinkles = if (locks.lockHead && baseTraits != null) baseTraits.hasWrinkles else age.defaultWrinkles
        val hasScar = if (locks.lockHead && baseTraits != null) baseTraits.hasScar else (age != AgeStage.BABY && rng.nextFloat() < 0.14f)
        val silverTint = age == AgeStage.ELDERLY && rng.nextFloat() < 0.65f

        val voiceProfile = if (locks.lockVoice && baseCharacter != null) baseCharacter.voiceProfileName else VOICE_PRESETS.random(rng)
        val voicePitch = if (locks.lockVoice && baseCharacter != null) baseCharacter.voicePitch else when {
            age in listOf(AgeStage.BABY, AgeStage.TODDLER) -> 1.45f + rng.nextFloat() * 0.25f
            age in listOf(AgeStage.CHILD, AgeStage.PRETEEN) -> 1.25f + rng.nextFloat() * 0.2f
            gender == GenderPresentation.FEMALE -> 1.08f + rng.nextFloat() * 0.25f
            age == AgeStage.ELDERLY -> 0.78f + rng.nextFloat() * 0.18f
            else -> 0.82f + rng.nextFloat() * 0.28f
        }.coerceIn(0.6f, 1.75f)
        val voiceSpeed = if (locks.lockVoice && baseCharacter != null) baseCharacter.voiceSpeed else when (age) {
            AgeStage.ELDERLY -> 0.80f + rng.nextFloat() * 0.15f
            AgeStage.CHILD, AgeStage.TEEN -> 1.02f + rng.nextFloat() * 0.2f
            else -> 0.90f + rng.nextFloat() * 0.22f
        }.coerceIn(0.65f, 1.5f)

        val namePool = when (gender) {
            GenderPresentation.MALE -> MALE_NAMES
            GenderPresentation.FEMALE -> FEMALE_NAMES
            GenderPresentation.NEUTRAL -> NEUTRAL_NAMES
        }
        val charName = "${namePool.random(rng)} ${(seed % 90 + 10)}"
        val traits = CharacterTraits(
            gender = gender,
            ageStage = age,
            headShape = headShape,
            outfitStyle = outfitStyle,
            shirtPattern = shirtPattern,
            hasEyelashes = hasEyelashes,
            hasFreckles = hasFreckles,
            hasWrinkles = hasWrinkles,
            hasScar = hasScar,
            hasSilverHairTint = silverTint,
            randomSeed = seed,
            eyeShape = eyeShape,
            noseStyle = noseStyle,
            mouthBaseStyle = mouthBaseStyle,
            earStyle = earStyle,
            browStyle = browStyle,
            bodyBuild = bodyBuild,
            headAccessory = headAccessory,
            neckAccessory = neckAccessory,
            pantsStyle = pantsStyle,
            shoeStyle = shoeStyle
        )

        val model = CharacterModel(
            id = baseCharacter?.id ?: "char_${UUID.randomUUID().toString().take(8)}",
            name = charName,
            description = "${age.label} ${gender.label} • ${bodyBuild.label} • ${outfitStyle.label} (${shirtPattern.label}) [seed:$seed]",
            style = baseCharacter?.style ?: StudioStyle.entries.random(rng),
            bodyType = bodyType,
            skinColorHex = skin,
            hairColorHex = rawHair,
            shirtColorHex = shirt,
            pantsColorHex = pants,
            shoesColorHex = shoes,
            eyeColorHex = eye,
            hairStyle = hairStyle,
            facialHair = facialHair,
            hasGlasses = hasGlasses,
            noseScale = (0.78f + rng.nextFloat() * 0.45f),
            eyeScale = (0.85f + rng.nextFloat() * 0.32f) * age.eyeScaleMul.coerceAtMost(1.18f),
            voiceProfileName = voiceProfile,
            voicePitch = voicePitch,
            voiceSpeed = voiceSpeed,
            folder = "Generated Cast",
            tags = listOf(age.label, gender.label, outfitStyle.label, bodyBuild.label)
        )
        return GeneratedCharacterCandidate(model, traits, seed)
    }

    fun generateCandidates(
        count: Int = 4,
        baseSeed: Long = System.nanoTime() and 0x7FFFFFFFL,
        baseCharacter: CharacterModel? = null,
        baseTraits: CharacterTraits? = null,
        locks: RandomTraitLocks = RandomTraitLocks()
    ): List<GeneratedCharacterCandidate> = List(count) { idx ->
        generate(
            seed = (baseSeed + idx * 7919L) and 0x7FFFFFFFL,
            baseCharacter = baseCharacter,
            baseTraits = baseTraits,
            locks = locks
        )
    }
}
