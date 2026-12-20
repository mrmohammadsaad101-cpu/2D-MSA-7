package com.example.msa7.core

import java.util.UUID

enum class StudioStyle(val label: String) {
    CARTOON_2D("2D Cartoon"),
    ANIME("Anime / Manga"),
    FLAT_MODERN("Flat Modern"),
    SKETCH_INK("Sketch & Ink"),
    CHIBI("Chibi")
}

enum class BodyType(
    val label: String,
    val headScale: Float,
    val torsoHeight: Float,
    val torsoWidth: Float,
    val limbLength: Float
) {
    CLASSIC("Classic", 1.0f, 1.0f, 1.0f, 1.0f),
    ANIME("Anime", 0.92f, 1.08f, 0.88f, 1.15f),
    CHIBI("Chibi", 1.48f, 0.72f, 0.95f, 0.65f),
    HEROIC("Heroic", 0.88f, 1.18f, 1.24f, 1.12f),
    KID("Child", 1.22f, 0.82f, 0.84f, 0.78f)
}

enum class CharacterViewAngle(val label: String) {
    FRONT("Front"),
    THREE_QUARTER("3/4 View"),
    SIDE("Side"),
    BACK("Back")
}

enum class HairStyle(val label: String) {
    SHORT("Short Classic"),
    SPIKY("Spiky Anime"),
    CURLY("Curly"),
    LONG("Long Flowing"),
    PONYTAIL("Ponytail"),
    BOB("Bob Cut"),
    BALD("Bald"),
    HIJAB("Headscarf"),
    CAP("Baseball Cap"),
    AFRO("Afro"),
    DREADS("Dreadlocks"),
    BUZZ("Buzz Cut"),
    SLICKED("Slicked Back"),
    MESSY("Messy Shag"),
    TWINTAILS("Twin Tails"),
    BRAID("Side Braid"),
    BUN("Top Bun"),
    MOHAWK("Mohawk"),
    SIDE_PART("Side Part"),
    WAVY("Wavy Medium")
}

enum class FacialHairStyle(val label: String) {
    NONE("None"),
    MOUSTACHE("Moustache"),
    FULL_BEARD("Full Beard"),
    GOATEE("Goatee"),
    STUBBLE("Stubble"),
    BIG_MUSTACHE("Handlebar"),
    SIDEBURNS("Sideburns"),
    LONG_BEARD("Wizard Beard"),
    SOUL_PATCH("Soul Patch")
}

enum class GenderPresentation(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    NEUTRAL("Neutral")
}

enum class AgeStage(
    val label: String,
    val headScaleMul: Float,
    val eyeScaleMul: Float,
    val bodyScaleMul: Float,
    val defaultWrinkles: Boolean = false
) {
    BABY("Baby", 1.38f, 1.28f, 0.56f),
    TODDLER("Toddler", 1.28f, 1.20f, 0.68f),
    CHILD("Child", 1.16f, 1.12f, 0.80f),
    PRETEEN("Pre-teen", 1.06f, 1.06f, 0.90f),
    TEEN("Teen", 1.00f, 1.04f, 0.96f),
    YOUNG_ADULT("Young Adult", 0.96f, 1.00f, 1.00f),
    MIDDLE_AGED("Middle-aged", 0.96f, 0.95f, 1.02f, defaultWrinkles = true),
    ELDERLY("Elderly", 0.98f, 0.90f, 0.95f, defaultWrinkles = true)
}

enum class HeadShape(val label: String) {
    ROUND("Round"),
    OVAL("Oval"),
    SQUARE("Square"),
    RECTANGULAR("Rectangular"),
    TRIANGULAR("Triangular")
}

enum class EyeShape(val label: String) {
    ROUND("Round"),
    ALMOND("Almond"),
    ANIME_BIG("Anime Big"),
    SHARP("Sharp"),
    DROOPY("Droopy"),
    WIDE("Wide"),
    NARROW("Narrow"),
    SPARKLY("Sparkly Star")
}

enum class NoseStyle(val label: String) {
    BUTTON("Button"),
    ROUND("Round"),
    POINTED("Pointed"),
    WIDE("Wide"),
    LONG("Long"),
    TINY("Tiny Dot"),
    AQUILINE("Aquiline"),
    CARTOON_BIG("Cartoon Big")
}

enum class MouthBaseStyle(val label: String) {
    CLASSIC("Classic"),
    FULL_LIPS("Full Lips"),
    THIN("Thin"),
    SMALL_CUTE("Small Cute"),
    WIDE("Wide"),
    HEART("Heart Lips")
}

enum class EarStyle(val label: String) {
    NORMAL("Normal"),
    BIG("Big"),
    SMALL("Small"),
    POINTED_ELF("Elf Pointed"),
    EARRINGS("Earrings"),
    HEADPHONES("Headphones")
}

enum class BrowStyle(val label: String) {
    NORMAL("Normal"),
    THICK("Thick"),
    THIN("Thin"),
    ARCHED("Arched"),
    BUSHY("Bushy"),
    UNI_BROW("Uni-brow"),
    SHORT("Short")
}

enum class BodyBuild(
    val label: String,
    val widthMul: Float,
    val limbMul: Float,
    val hipMul: Float
) {
    AVERAGE("Average", 1.00f, 1.00f, 1.00f),
    SLIM("Slim", 0.84f, 0.86f, 0.90f),
    ATHLETIC("Athletic", 1.14f, 1.10f, 0.96f),
    BROAD("Broad", 1.28f, 1.18f, 1.08f),
    CURVY("Curvy", 0.98f, 0.96f, 1.22f),
    CHUBBY("Chubby", 1.34f, 1.20f, 1.28f),
    TALL_LEAN("Tall Lean", 0.88f, 0.92f, 0.92f),
    COMPACT("Compact", 1.08f, 1.04f, 1.06f)
}

enum class HeadAccessory(val label: String) {
    NONE("None"),
    SUNGLASSES("Sunglasses"),
    GLASSES_ROUND("Round Glasses"),
    GLASSES_SQUARE("Square Glasses"),
    HAT_FEDORA("Fedora Hat"),
    CROWN("Gold Crown"),
    BEANIE("Beanie"),
    BANDANA("Bandana"),
    HEADBAND("Headband"),
    BOW("Ribbon Bow"),
    TURBAN("Turban"),
    HELMET("Helmet"),
    EARMUFFS("Earmuffs"),
    HALO("Halo")
}

enum class NeckAccessory(val label: String) {
    NONE("None"),
    SCARF("Scarf"),
    TIE("Necktie"),
    BOW_TIE("Bow Tie"),
    NECKLACE("Necklace"),
    MEDAL("Gold Medal"),
    CAPE("Hero Cape"),
    COLLAR_FUR("Fur Collar")
}

enum class PantsStyle(val label: String) {
    JEANS("Jeans"),
    SHORTS("Shorts"),
    SKIRT("Skirt"),
    JOGGERS("Joggers"),
    CARGO("Cargo"),
    SUIT_PANTS("Suit Pants"),
    LEGGINGS("Leggings"),
    BOOTCUT("Bootcut"),
    PAJAMA("Pajama Pants")
}

enum class ShoeStyle(val label: String) {
    SNEAKERS("Sneakers"),
    BOOTS("Boots"),
    DRESS_SHOES("Dress Shoes"),
    SANDALS("Sandals"),
    HEELS("Heels"),
    HIGH_TOPS("High-Tops"),
    BAREFOOT("Barefoot"),
    SLIPPERS("Slippers")
}

enum class OutfitStyle(val label: String) {
    TSHIRT("T-Shirt"),
    SHIRT_COLLAR("Collared Shirt"),
    DRESS("Dress"),
    JACKET("Jacket"),
    HOODIE("Hoodie"),
    SUIT("Business Suit"),
    SPORTSWEAR("Sportswear"),
    TRADITIONAL("Traditional Robe"),
    COAT("Long Coat"),
    FANTASY("Fantasy Tunic"),
    FUTURISTIC("Futuristic Suit"),
    SUPERHERO("Superhero"),
    LAB_COAT("Lab Coat"),
    CHEF("Chef Coat"),
    DOCTOR("Doctor Scrubs"),
    POLICE("Police Uniform"),
    ASTRONAUT("Astronaut"),
    NINJA("Ninja"),
    PIRATE("Pirate"),
    SCHOOL_UNIFORM("School Uniform"),
    SWEATER("Knit Sweater"),
    VEST("Formal Vest"),
    PAJAMAS("Pajamas"),
    ARMOR("Knight Armor"),
    KIMONO("Kimono"),
    ABAYA("Abaya"),
    THOBE("Thobe")
}

enum class ShirtPattern(val label: String) {
    SOLID("Solid"),
    STRIPES("Stripes"),
    DOTS("Dots"),
    CHECKER("Checker"),
    GRADIENT("Gradient"),
    PLAID("Plaid"),
    CAMO("Camo"),
    STARS("Stars"),
    HEARTS("Hearts"),
    ZIGZAG("Zigzag"),
    LOGO_BADGE("Emblem Badge")
}

data class CharacterTraits(
    val gender: GenderPresentation = GenderPresentation.MALE,
    val ageStage: AgeStage = AgeStage.YOUNG_ADULT,
    val headShape: HeadShape = HeadShape.OVAL,
    val outfitStyle: OutfitStyle = OutfitStyle.TSHIRT,
    val shirtPattern: ShirtPattern = ShirtPattern.SOLID,
    val hasEyelashes: Boolean = false,
    val hasFreckles: Boolean = false,
    val hasWrinkles: Boolean = false,
    val hasScar: Boolean = false,
    val hasSilverHairTint: Boolean = false,
    val randomSeed: Long? = null,
    val eyeShape: EyeShape = EyeShape.ROUND,
    val noseStyle: NoseStyle = NoseStyle.ROUND,
    val mouthBaseStyle: MouthBaseStyle = MouthBaseStyle.CLASSIC,
    val earStyle: EarStyle = EarStyle.NORMAL,
    val browStyle: BrowStyle = BrowStyle.NORMAL,
    val bodyBuild: BodyBuild = BodyBuild.AVERAGE,
    val headAccessory: HeadAccessory = HeadAccessory.NONE,
    val neckAccessory: NeckAccessory = NeckAccessory.NONE,
    val pantsStyle: PantsStyle = PantsStyle.JEANS,
    val shoeStyle: ShoeStyle = ShoeStyle.SNEAKERS
)

enum class EasingCurve(val label: String) {
    LINEAR("Linear"),
    EASE_IN_OUT("Ease In-Out"),
    EASE_IN("Ease In"),
    EASE_OUT("Ease Out"),
    OVERSHOOT("Overshoot"),
    ANTICIPATION("Anticipation"),
    BOUNCE("Bounce"),
    ELASTIC("Elastic"),
    STEPPED("Stepped (2s)")
}

enum class SceneTransition(val label: String) {
    CUT("Hard Cut"),
    FADE_BLACK("Fade to Black"),
    CROSS_DISSOLVE("Cross Dissolve"),
    SLIDE_LEFT("Slide Wipe"),
    ZOOM_IN("Zoom Punch")
}

enum class VisemeShape(val label: String, val openness: Float, val width: Float, val smile: Float) {
    CLOSED("M / B / P (Closed)", 0.0f, 0.7f, 0.0f),
    SLIGHTLY_OPEN("Neutral Open", 0.25f, 0.75f, 0.05f),
    WIDE_OPEN("AA / Jaw Drop", 0.95f, 0.85f, 0.0f),
    SMILING("Smile", 0.15f, 1.05f, 0.9f),
    FROWNING("Frown", 0.12f, 0.85f, -0.85f),
    ROUNDED("OO / W (Round)", 0.52f, 0.42f, -0.1f),
    TEETH_VISIBLE("EE / Grin", 0.34f, 1.05f, 0.75f),
    UPPER_TEETH("F / V (Upper Teeth)", 0.22f, 0.86f, 0.15f),
    LOWER_LIP("Bite Lip", 0.14f, 0.76f, -0.25f),
    TONGUE_VISIBLE("L / TH (Tongue)", 0.42f, 0.72f, 0.25f),
    TALKING("Talking Mid", 0.48f, 0.78f, 0.1f),
    SHOUTING("Shouting", 1.0f, 1.0f, -0.35f),
    LAUGHING("Laughing", 0.82f, 1.12f, 0.95f),
    CRYING("Crying Wail", 0.75f, 0.92f, -0.95f)
}

enum class ExpressionCategory(val label: String) {
    HAPPINESS("Happiness"),
    SADNESS("Sadness"),
    ANGER("Anger"),
    SURPRISE("Surprise"),
    FEAR("Fear"),
    DISGUST("Disgust"),
    THINKING("Thinking"),
    SOCIAL("Social"),
    PHYSICAL("Physical"),
    EXTRA("Mixed & Extra")
}

data class ExpressionParams(
    val leftBrowHeight: Float = 0f,
    val rightBrowHeight: Float = 0f,
    val leftBrowAngle: Float = 0f,
    val rightBrowAngle: Float = 0f,
    val leftEyeOpen: Float = 1f,
    val rightEyeOpen: Float = 1f,
    val pupilX: Float = 0f,
    val pupilY: Float = 0f,
    val pupilSize: Float = 1f,
    val mouthShape: VisemeShape = VisemeShape.CLOSED,
    val mouthCurve: Float = 0f,
    val mouthOpen: Float = 0f,
    val jawDrop: Float = 0f,
    val cheekBlush: Float = 0f,
    val showTears: Boolean = false,
    val heavyTears: Boolean = false,
    val showSweatDrop: Boolean = false,
    val showAngerVein: Boolean = false,
    val showSparkle: Boolean = false,
    val showShadowForehead: Boolean = false,
    val showDizzySpirals: Boolean = false
)

data class FacialExpressionPreset(
    val id: String,
    val name: String,
    val category: ExpressionCategory,
    val params: ExpressionParams,
    val tags: List<String> = emptyList(),
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false
)

enum class ActionCategory(val label: String) {
    IDLE("Idle & Standing"),
    WALKING("Walking"),
    RUNNING("Running"),
    SITTING("Sitting & Resting"),
    GESTURES("Hand Gestures"),
    EMOTIONAL("Emotional Acting"),
    JUMPING("Jump & Fall"),
    COMBAT("Combat & Action"),
    DANCING("Dancing"),
    INTERACTION("Interactions"),
    OBJECT_USE("Object Use"),
    HEAD_EYES("Head & Eyes")
}

data class BonePose(
    val rootX: Float = 0f,
    val rootY: Float = 0f,
    val hipAngle: Float = 0f,
    val spineAngle: Float = 0f,
    val headAngle: Float = 0f,
    val upperArmL: Float = 12f,
    val forearmL: Float = -10f,
    val upperArmR: Float = -12f,
    val forearmR: Float = 10f,
    val thighL: Float = 4f,
    val calfL: Float = 0f,
    val thighR: Float = -4f,
    val calfR: Float = 0f,
    val squashX: Float = 1f,
    val squashY: Float = 1f
)

enum class ActionMotionKind {
    IDLE_BREATHE,
    WALK_CYCLE,
    RUN_CYCLE,
    SIT_STATIC,
    ARM_WAVE,
    ARM_POINT,
    JUMP_ARC,
    FALL_OVER,
    DANCE_GROOVE,
    PUNCH_STRIKE,
    KICK_STRIKE,
    HEAD_NOD,
    HEAD_SHAKE,
    SHIVER,
    CELEBRATE,
    CLAP,
    BOW,
    FACEPALM,
    SHRUG,
    INTERACT_REACH,
    OBJECT_HOLD,
    CUSTOM_KEYFRAME
}

data class ActionPreset(
    val id: String,
    val name: String,
    val category: ActionCategory,
    val motionKind: ActionMotionKind,
    val defaultDurationMs: Long = 1600L,
    val speed: Float = 1.0f,
    val intensity: Float = 1.0f,
    val looping: Boolean = true,
    val basePose: BonePose = BonePose(),
    val targetPose: BonePose = BonePose(),
    val suggestedExpressionId: String = "exp_happy",
    val travelSpeedX: Float = 0f,
    val tags: List<String> = emptyList(),
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false
)

data class CharacterModel(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val style: StudioStyle = StudioStyle.CARTOON_2D,
    val bodyType: BodyType = BodyType.CLASSIC,
    val skinColorHex: Long = 0xFFE8B896,
    val hairColorHex: Long = 0xFF1F1D24,
    val shirtColorHex: Long = 0xFF2563EB,
    val pantsColorHex: Long = 0xFF1E293B,
    val shoesColorHex: Long = 0xFF472D20,
    val eyeColorHex: Long = 0xFF2A1D17,
    val hairStyle: HairStyle = HairStyle.SHORT,
    val facialHair: FacialHairStyle = FacialHairStyle.MOUSTACHE,
    val hasGlasses: Boolean = false,
    val noseScale: Float = 1.0f,
    val eyeScale: Float = 1.0f,
    val importedArtworkUri: String? = null,
    val voiceProfileName: String = "Warm Tenor (EN/AR)",
    val voicePitch: Float = 1.0f,
    val voiceSpeed: Float = 1.0f,
    val isFavorite: Boolean = false,
    val folder: String = "Main Cast",
    val tags: List<String> = emptyList(),
    val isAiGenerated: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

enum class PropKind(val label: String) {
    PHONE("Phone"),
    COFFEE_CUP("Coffee Cup"),
    BAG("Travel Bag"),
    BOOK("Book"),
    CHAIR("Chair"),
    SOFA("Sofa"),
    BOX("Cardboard Box"),
    DOOR("Door"),
    LANTERN("Lantern"),
    BALL("Ball"),
    GUITAR("Guitar"),
    LAPTOP("Laptop")
}

data class SceneProp(
    val id: String = UUID.randomUUID().toString(),
    val kind: PropKind,
    val label: String = kind.label,
    val x: Float = 0.5f,
    val y: Float = 0.72f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val colorHex: Long = 0xFF64748B,
    val attachedCharacterId: String? = null,
    val attachedHand: String? = null
)

enum class LightingPreset(val label: String, val tintArgb: Long, val darkness: Float) {
    DAYLIGHT("Daylight", 0x00FFFFFF, 0.0f),
    WARM_SUNSET("Warm Sunset", 0x38FF8C42, 0.12f),
    COOL_MORNING("Cold Morning", 0x2E38BDF8, 0.08f),
    NIGHT("Night", 0x880B1230, 0.42f),
    DRAMATIC("Dramatic", 0x661E1128, 0.32f),
    GOLDEN_GLOW("Golden Glow", 0x32FACC15, 0.05f)
}

enum class WeatherFx(val label: String) {
    NONE("Clear"),
    RAIN("Rain"),
    SNOW("Snow"),
    DUST("Sun Dust"),
    SMOKE("Mist / Smoke"),
    SPARKLES("Sparkles"),
    IMPACT_LINES("Speed Lines")
}

data class CameraState(
    val zoom: Float = 1.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val rotation: Float = 0f,
    val shotLabel: String = "Wide Shot",
    val shakeIntensity: Float = 0f
)

data class CameraKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val state: CameraState,
    val easing: EasingCurve = EasingCurve.EASE_IN_OUT
)

data class CharacterTimelineClip(
    val id: String = UUID.randomUUID().toString(),
    val characterId: String,
    val actionId: String,
    val expressionId: String,
    val startMs: Long,
    val endMs: Long,
    val startX: Float = 0.5f,
    val endX: Float = 0.5f,
    val speed: Float = 1.0f,
    val intensity: Float = 1.0f,
    val facingRight: Boolean = true,
    val reversed: Boolean = false,
    val easing: EasingCurve = EasingCurve.EASE_IN_OUT,
    val blendInMs: Long = 220L,
    val anticipation: Float = 0f,
    val overshoot: Float = 0f,
    val squashStretch: Float = 0f
)

data class SceneCharacterInstance(
    val characterId: String,
    val x: Float = 0.35f,
    val y: Float = 0.78f,
    val scale: Float = 1.0f,
    val facingRight: Boolean = true,
    val flipVertical: Boolean = false,
    val isLocked: Boolean = false,
    val activeActionId: String = "act_idle_breathe",
    val activeExpressionId: String = "exp_smiling",
    val zOrder: Int = 1,
    val manualPoseOverride: BonePose? = null,
    val customExpressionOverride: ExpressionParams? = null
)

enum class DrawingTool(val label: String) {
    PENCIL("Pencil"),
    PEN("Ink Pen"),
    BRUSH("Brush"),
    MARKER("Marker"),
    ERASER("Eraser"),
    LINE("Line"),
    RECT("Rect"),
    CIRCLE("Circle")
}

data class StrokePoint(val x: Float, val y: Float)

data class DrawingStroke(
    val id: String = UUID.randomUUID().toString(),
    val tool: DrawingTool,
    val colorArgb: Long,
    val strokeWidth: Float,
    val alpha: Float = 1.0f,
    val points: List<StrokePoint>
)

data class DrawingLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1.0f,
    val strokes: List<DrawingStroke> = emptyList()
)

data class CelFrame(
    val index: Int,
    val exposure: Int = 2,
    val layers: List<DrawingLayer> = listOf(DrawingLayer(name = "Ink Layer"))
)

enum class AudioTrackKind(val label: String) {
    VOICE("Voice"),
    SFX("SFX"),
    MUSIC("Music")
}

data class AudioClip(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val filePath: String,
    val characterId: String? = null,
    val startMs: Long = 0L,
    val durationMs: Long = 2000L,
    val volume: Float = 1.0f,
    val kind: AudioTrackKind = AudioTrackKind.VOICE,
    val waveform: List<Float> = emptyList(),
    val visemeTimeline: List<Pair<Long, VisemeShape>> = emptyList()
)

data class DialogueLine(
    val id: String = UUID.randomUUID().toString(),
    val characterId: String,
    val text: String,
    val startMs: Long,
    val durationMs: Long,
    val emotionTag: String = "neutral"
)

data class BackgroundAsset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val drawableName: String? = null,
    val importedUri: String? = null,
    val topColorHex: Long = 0xFF1E293B,
    val bottomColorHex: Long = 0xFF334155,
    val category: String = "Interior",
    val isFavorite: Boolean = false
)

enum class CaptionStyle(val label: String) {
    CLASSIC_BOX("Classic Box"),
    CARTOON_POP("Cartoon Pop"),
    KINETIC_KARAOKE("Karaoke"),
    MINIMAL_CLEAN("Clean"),
    NONE("Hidden")
}

enum class CaptionPosition(val label: String) {
    BOTTOM("Bottom"),
    UPPER_THIRD("Top"),
    CENTER("Center")
}

data class CaptionConfig(
    val style: CaptionStyle = CaptionStyle.CLASSIC_BOX,
    val position: CaptionPosition = CaptionPosition.BOTTOM,
    val fontScale: Float = 1.0f,
    val accentColorHex: Long = 0xFFFF9F43
)

enum class SafeZoneGuide(val label: String) {
    NONE("Off"),
    VERTICAL_9_16("9:16 Reels"),
    TV_16_9("16:9 Safe"),
    SQUARE_1_1("1:1 Square")
}

data class CharacterKit(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val style: StudioStyle = StudioStyle.CARTOON_2D,
    val bodyType: BodyType = BodyType.CLASSIC,
    val skinColorHex: Long = 0xFFE8B896,
    val hairColorHex: Long = 0xFF1F1D24,
    val shirtColorHex: Long = 0xFF2563EB,
    val pantsColorHex: Long = 0xFF1E293B,
    val shoesColorHex: Long = 0xFF472D20,
    val eyeColorHex: Long = 0xFF2A1D17,
    val hairStyle: HairStyle = HairStyle.SHORT,
    val facialHair: FacialHairStyle = FacialHairStyle.NONE,
    val hasGlasses: Boolean = false,
    val noseScale: Float = 1.0f,
    val eyeScale: Float = 1.0f,
    val voiceProfileName: String = "Warm Baritone (EN)",
    val voicePitch: Float = 1.0f,
    val voiceSpeed: Float = 1.0f,
    val defaultActionId: String = "act_idle_breathe",
    val defaultExpressionId: String = "exp_happy",
    val isBuiltIn: Boolean = false
)

data class SceneModel(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val episodeNumber: Int = 1,
    val sceneNumber: Int = 1,
    val title: String,
    val description: String = "",
    val backgroundId: String = "bg_living_room",
    val durationMs: Long = 8000L,
    val fps: Int = 24,
    val lighting: LightingPreset = LightingPreset.DAYLIGHT,
    val weatherFx: WeatherFx = WeatherFx.NONE,
    val transition: SceneTransition = SceneTransition.CROSS_DISSOLVE,
    val parallaxDepth: Float = 0.55f,
    val autoDuckMusic: Boolean = true,
    val captionConfig: CaptionConfig = CaptionConfig(),
    val safeZoneGuide: SafeZoneGuide = SafeZoneGuide.NONE,
    val showGrid: Boolean = false,
    val gridSnap: Boolean = false,
    val chromaKeyEnabled: Boolean = false,
    val chromaKeyColorHex: Long = 0xFF00B140,
    val chromaKeyTolerance: Float = 0.28f,
    val chromaKeySoftness: Float = 0.10f,
    val chromaKeySpill: Float = 0.35f,
    val camera: CameraState = CameraState(),
    val cameraKeyframes: List<CameraKeyframe> = emptyList(),
    val characters: List<SceneCharacterInstance> = emptyList(),
    val clips: List<CharacterTimelineClip> = emptyList(),
    val props: List<SceneProp> = emptyList(),
    val dialogue: List<DialogueLine> = emptyList(),
    val audioClips: List<AudioClip> = emptyList(),
    val celFrames: List<CelFrame> = listOf(CelFrame(index = 0)),
    val mutedTracks: Set<String> = emptySet(),
    val lockedTracks: Set<String> = emptySet(),
    val hiddenTracks: Set<String> = emptySet(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ProjectModel(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val folder: String = "Series",
    val style: StudioStyle = StudioStyle.CARTOON_2D,
    val coverBgId: String = "bg_living_room",
    val screenplay: String = "",
    val fps: Int = 24,
    val aspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE_16_9,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

enum class AspectRatioOption(val label: String, val ratioW: Int, val ratioH: Int) {
    LANDSCAPE_16_9("16:9", 16, 9),
    PORTRAIT_9_16("9:16", 9, 16),
    SQUARE_1_1("1:1", 1, 1),
    SOCIAL_4_5("4:5", 4, 5)
}

enum class ExportResolution(val label: String, val shortSide: Int) {
    P480("480p", 480),
    P720("720p", 720),
    P1080("1080p", 1080)
}

enum class AiDirectorMode(val label: String) {
    AUTOMATIC("Auto"),
    ASSISTED("Assisted"),
    MANUAL("Manual")
}

data class AiSceneDirective(
    val summary: String,
    val backgroundId: String? = null,
    val lighting: LightingPreset? = null,
    val weatherFx: WeatherFx? = null,
    val cameraShotLabel: String = "Medium Shot",
    val cameraZoom: Float = 1.0f,
    val cameraPanX: Float = 0f,
    val newClips: List<AiClipInstruction> = emptyList(),
    val newDialogue: List<AiDialogueInstruction> = emptyList(),
    val suggestedProps: List<PropKind> = emptyList()
)

data class AiClipInstruction(
    val characterName: String,
    val actionId: String,
    val expressionId: String,
    val startMs: Long,
    val endMs: Long,
    val startX: Float,
    val endX: Float,
    val facingRight: Boolean = true,
    val speed: Float = 1.0f,
    val intensity: Float = 1.0f
)

data class AiDialogueInstruction(
    val characterName: String,
    val text: String,
    val startMs: Long,
    val durationMs: Long,
    val emotionTag: String = "neutral"
)

data class ExportRecord(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val sceneTitle: String,
    val filePath: String,
    val contentUri: String? = null,
    val resolution: String,
    val fps: Int,
    val aspectRatio: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAt: Long = System.currentTimeMillis()
)

enum class ScriptProcessMode(val label: String, val description: String) {
    PRESERVE("Preserve Exact", "Keep your original wording untouched and structure scenes."),
    IMPROVE("Improve Meaning", "Polish pacing & dialogue while preserving your meaning."),
    ADAPT("Adapt to Screenplay", "Convert prose or story text into animation-ready scenes.")
}
