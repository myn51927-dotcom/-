package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityRare
import com.example.ui.theme.RarityUncommon
import com.example.ui.theme.RarityUltraRare
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AllelePair(
    val first: String,
    val second: String,
)

enum class PlumageColor(val code: String, val labelFa: String, val primaryHex: Long, val accentHex: Long, val dominance: Int) {
    WHITE("W", "سفید", 0xFFF4F1EA, 0xFFDAD5CB, 2),
    BLACK("B", "سیاه", 0xFF1F2937, 0xFF374151, 5),
    GRAY("G", "خاکستری", 0xFF8C9AA8, 0xFF5D6D7E, 3),
    BLUE_SILVER("S", "آبی‌نقره‌ای", 0xFF6B8EAE, 0xFF3E5C76, 4),
    BROWN("Br", "قهوه‌ای", 0xFF8B5E3C, 0xFF5C3A21, 3),
    RED("R", "سرخ", 0xFFB84A39, 0xFF7E2D22, 4),
    PIED("P", "دورنگ ابلغ", 0xFFEDE8DF, 0xFF283546, 1),
    GOLDEN("Au", "طلایی افسانه‌ای", 0xFFF5B841, 0xFF14B8A6, 0);

    companion object {
        fun fromCode(code: String): PlumageColor =
            entries.firstOrNull { it.code == code } ?: WHITE
    }
}

enum class WingPattern(val code: String, val labelFa: String, val dominance: Int) {
    SOLID("So", "ساده", 4),
    BARRED("Ba", "نواردار", 5),
    CHECKER("Ch", "شطرنجی", 3),
    PIED("Pi", "ابلغ", 2),
    COLLARED("Co", "طوقی", 1),
    SADDLED("Sa", "پشت‌دار", 1);

    companion object {
        fun fromCode(code: String): WingPattern =
            entries.firstOrNull { it.code == code } ?: SOLID
    }
}

enum class EyeColor(val code: String, val labelFa: String, val colorHex: Long, val dominance: Int) {
    BLACK("Bk", "سیاه", 0xFF111827, 5),
    AMBER("Am", "کهربایی", 0xFFF59E0B, 4),
    RUBY("Ru", "یاقوتی", 0xFFDC2626, 3),
    PEARL("Pe", "مرواریدی", 0xFFE2E8F0, 2),
    SKY("Sk", "آسمانی", 0xFF38BDF8, 1);

    companion object {
        fun fromCode(code: String): EyeColor =
            entries.firstOrNull { it.code == code } ?: BLACK
    }
}

enum class Rarity(val labelFa: String, val tier: Int, val colorHex: Long, val multiplier: Double) {
    COMMON("معمولی", 1, 0xFF94A3B8, 1.0),
    UNCOMMON("غیرمعمول", 2, 0xFF22C55E, 1.75),
    RARE("کمیاب", 3, 0xFF38BDF8, 3.0),
    ULTRA_RARE("بسیار کمیاب", 4, 0xFFC084FC, 5.5),
    LEGENDARY("افسانه‌ای", 5, 0xFFFACC15, 11.0);

    fun composeColor(): Color = when (this) {
        COMMON -> RarityCommon
        UNCOMMON -> RarityUncommon
        RARE -> RarityRare
        ULTRA_RARE -> RarityUltraRare
        LEGENDARY -> RarityLegendary
    }
}

enum class Gender(val labelFa: String) {
    MALE("نر"),
    FEMALE("ماده"),
}

enum class LifeStage(val labelFa: String) {
    CHICK("جوجه"),
    JUVENILE("نابالغ"),
    ADULT("بالغ"),
}

@JsonClass(generateAdapter = true)
data class Genetics(
    val colorGenes: AllelePair,
    val patternGenes: AllelePair,
    val eyeGenes: AllelePair,
    val crestGenes: AllelePair,      // "C" = dominant smooth, "c" = recessive crest (کاکل)
    val featherFeetGenes: AllelePair,// "F" = dominant clean, "f" = recessive feathered feet (پاپر)
    val fanTailGenes: AllelePair,    // "T" = dominant normal, "t" = recessive fan tail (دم‌چتری)
    val iridescentMutation: Boolean = false,
) {
    val expressedColor: PlumageColor
        get() {
            val a = PlumageColor.fromCode(colorGenes.first)
            val b = PlumageColor.fromCode(colorGenes.second)
            if (a == PlumageColor.GOLDEN && b == PlumageColor.GOLDEN) return PlumageColor.GOLDEN
            if (iridescentMutation && (a == PlumageColor.GOLDEN || b == PlumageColor.GOLDEN)) return PlumageColor.GOLDEN
            if ((a == PlumageColor.WHITE && b == PlumageColor.BLACK) || (a == PlumageColor.BLACK && b == PlumageColor.WHITE)) {
                return PlumageColor.PIED
            }
            if (a == PlumageColor.WHITE && b == PlumageColor.BLUE_SILVER || b == PlumageColor.WHITE && a == PlumageColor.BLUE_SILVER) {
                return PlumageColor.GRAY
            }
            return if (a.dominance >= b.dominance) a else b
        }

    val expressedPattern: WingPattern
        get() {
            val a = WingPattern.fromCode(patternGenes.first)
            val b = WingPattern.fromCode(patternGenes.second)
            return if (a.dominance >= b.dominance) a else b
        }

    val expressedEye: EyeColor
        get() {
            val a = EyeColor.fromCode(eyeGenes.first)
            val b = EyeColor.fromCode(eyeGenes.second)
            return if (a.dominance >= b.dominance) a else b
        }

    val hasCrest: Boolean get() = crestGenes.first == "c" && crestGenes.second == "c"
    val hasFeatheredFeet: Boolean get() = featherFeetGenes.first == "f" && featherFeetGenes.second == "f"
    val hasFanTail: Boolean get() = fanTailGenes.first == "t" && fanTailGenes.second == "t"

    val carriersSummaryFa: String
        get() = buildList {
            if (crestGenes.first != crestGenes.second) add("حامل ژن کاکل")
            if (featherFeetGenes.first != featherFeetGenes.second) add("حامل ژن پاپر")
            if (fanTailGenes.first != fanTailGenes.second) add("حامل ژن دم‌چتری")
            if (colorGenes.first != colorGenes.second) {
                val hidden = if (PlumageColor.fromCode(colorGenes.first) == expressedColor)
                    PlumageColor.fromCode(colorGenes.second) else PlumageColor.fromCode(colorGenes.first)
                add("حامل رنگ ${hidden.labelFa}")
            }
        }.ifEmpty { listOf("خالص") }.joinToString(" • ")
}

@JsonClass(generateAdapter = true)
data class Pigeon(
    val id: String,
    val serialNumber: String,
    val name: String,
    val breedName: String,
    val gender: Gender,
    val ageDays: Int,
    val rarity: Rarity,
    val genetics: Genetics,
    val generation: Int = 1,
    val fatherId: String? = null,
    val motherId: String? = null,
    val fatherName: String = "نامشخص",
    val motherName: String = "نامشخص",
    val breederName: String = "بازار شهر",
    val hunger: Float = 85f,       // 0..100 (100 = full)
    val thirst: Float = 85f,       // 0..100 (100 = hydrated)
    val health: Float = 95f,       // 0..100
    val cleanliness: Float = 90f,  // 0..100
    val happiness: Float = 85f,    // 0..100
    val flightPower: Int = 45,     // 10..100
    val speed: Int = 45,           // 10..100
    val beauty: Int = 45,          // 10..100
    val breedCooldownDays: Int = 0,
    val isFlying: Boolean = false,
    val winsCount: Int = 0,
) {
    val lifeStage: LifeStage
        get() = when {
            ageDays < 4 -> LifeStage.CHICK
            ageDays < 9 -> LifeStage.JUVENILE
            else -> LifeStage.ADULT
        }

    val canBreed: Boolean
        get() = lifeStage == LifeStage.ADULT && breedCooldownDays <= 0 && health >= 55f

    val marketValue: Int
        get() {
            val base = 180.0 * rarity.multiplier
            val stats = 1.0 + (flightPower + speed + beauty) / 220.0
            val traits = 1.0 +
                (if (genetics.hasCrest) 0.25 else 0.0) +
                (if (genetics.hasFeatheredFeet) 0.25 else 0.0) +
                (if (genetics.hasFanTail) 0.30 else 0.0) +
                (if (genetics.iridescentMutation) 0.50 else 0.0)
            val genBonus = 1.0 + (generation - 1).coerceAtLeast(0) * 0.12
            val winsBonus = 1.0 + winsCount * 0.18
            val condition = 0.55 + (health / 100.0) * 0.45
            return (base * stats * traits * genBonus * winsBonus * condition).toInt().coerceAtLeast(80)
        }
}

@JsonClass(generateAdapter = true)
data class Egg(
    val id: String,
    val fatherId: String,
    val motherId: String,
    val fatherName: String,
    val motherName: String,
    val childPigeon: Pigeon,
    val remainingSeconds: Float,
    val totalSeconds: Float,
)

enum class ShopItemType(val labelFa: String) {
    SEED_BASIC("دان معمولی"),
    SEED_PREMIUM("دان تقویتی"),
    SEED_GOLDEN("دان طلایی مسابقه"),
    WATERER("آبخوری حرفه‌ای"),
    FEEDER("دان‌خوری هوشمند"),
    CLEANING_KIT("لوازم نظافت"),
    CHICK_FORMULA("مکمل مخصوص جوجه"),
    CAPTURE_NET("تور صید کبوتر"),
    DECOR_CARPET("قالیچه سنتی پشت‌بام"),
    DECOR_LANTERN("چراغ‌فانوس برنجی"),
    DECOR_PLANTS("گلدان و یاس"),
    DECOR_FLAG("پرچم قهرمانی"),
}

@JsonClass(generateAdapter = true)
data class ShopItem(
    val type: ShopItemType,
    val nameFa: String,
    val descriptionFa: String,
    val price: Int,
    val isConsumable: Boolean,
    val category: String, // "feed", "care", "decor"
)

enum class RooftopTheme(val labelFa: String, val price: Int, val tileHex: Long, val trimHex: Long) {
    BRICK_CLASSIC("آجری سنتی", 0, 0xFFB56E4B, 0xFF7D4930),
    TURQUOISE_TILE("کاشی فیروزه‌ای", 1800, 0xFF1F7A8C, 0xFFF5B041),
    ROOFTOP_GARDEN("باغ بام سرسبز", 3400, 0xFF3E7B59, 0xFFD99A4E),
}

@JsonClass(generateAdapter = true)
data class RooftopState(
    val coopLevel: Int = 1,          // 1 = basic, 2 = small upgraded, 3 = large, 4 = pro palace
    val hasChickNursery: Boolean = false,
    val hasSeparatedWings: Boolean = false,
    val hasAutoWaterer: Boolean = false,
    val hasAutoFeeder: Boolean = false,
    val theme: RooftopTheme = RooftopTheme.BRICK_CLASSIC,
    val ownedDecor: List<ShopItemType> = emptyList(),
    val coopOffsetX: Float = -12f,
    val coopOffsetZ: Float = -14f,
    val carpetOffsetX: Float = -18f,
    val carpetOffsetZ: Float = 38f,
    val watererOffsetX: Float = 36f,
    val watererOffsetZ: Float = 26f,
    val feederOffsetX: Float = -48f,
    val feederOffsetZ: Float = 16f,
) {
    val maxCapacity: Int
        get() = when (coopLevel) {
            1 -> 6
            2 -> 12
            3 -> 20
            else -> 32
        } + (if (hasChickNursery) 6 else 0) + (if (hasSeparatedWings) 8 else 0)
}

@JsonClass(generateAdapter = true)
data class Rival(
    val id: String,
    val name: String,
    val title: String,
    val houseX: Float,
    val houseZ: Float,
    val roofColorHex: Long,
    val skillLevel: Int,      // 1..10
    val reputation: Int,
    val coins: Int,
    val flock: List<Pigeon>,
    val specialtyFa: String,
)

@JsonClass(generateAdapter = true)
data class WildPigeon(
    val id: String,
    val x: Float,
    val z: Float,
    val flyHeight: Float,
    val locationName: String,
    val pigeon: Pigeon,
)

enum class MissionType {
    FEED,
    PET,
    BREED,
    HATCH,
    CATCH_WILD,
    WIN_COMPETITION,
    BUY_UPGRADE,
    OWN_RARE,
}

@JsonClass(generateAdapter = true)
data class Mission(
    val id: String,
    val titleFa: String,
    val descriptionFa: String,
    val type: MissionType,
    val target: Int,
    val progress: Int = 0,
    val rewardCoins: Int,
    val rewardXp: Int,
    val completed: Boolean = false,
    val claimed: Boolean = false,
)

enum class Season(val labelFa: String) {
    SPRING("بهار"),
    SUMMER("تابستان"),
    AUTUMN("پاییز"),
    WINTER("زمستان"),
}

enum class Weather(val labelFa: String) {
    SUNNY("آفتابی"),
    CLOUDY("ابری"),
    RAINY("بارانی"),
    WINDY("بادی"),
    SNOWY("برفی"),
}

enum class LandmarkKind {
    HOME_ROOFTOP,
    BAZAAR_PIGEON,
    SHOP_SUPPLIES,
    SHOP_CONSTRUCTION,
    ARENA,
    PARK_SQUARE,
    RIVAL_HOUSE,
}

data class WorldLandmark(
    val id: String,
    val nameFa: String,
    val subtitleFa: String,
    val kind: LandmarkKind,
    val x: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val height: Float,
    val wallColorHex: Long,
    val roofColorHex: Long,
    val interactRadius: Float = 95f,
    val rivalId: String? = null,
)

enum class CompetitionType(val labelFa: String, val entryFee: Int, val prizeFirst: Int, val descFa: String) {
    FLYING("کبوترپرانی و استقامت", 120, 650, "کبوتر خود را در آسمان نگه دارید و با موج باد اوج بگیرید!"),
    LINEAGE("بهترین نژاد و ژنتیک", 150, 800, "بر اساس کمیابی، نسل شجره‌نامه، صفات ژنتیکی و سلامت قضاوت می‌شود."),
    BEAUTY("زیبایی کبوترها", 100, 580, "بر اساس رنگ، کاکل، پاپر، دم‌چتری، نظافت و شادابی قضاوت می‌شود."),
}

data class LeaderboardEntry(
    val name: String,
    val isPlayer: Boolean,
    val score: Int,
    val badgeFa: String,
)

data class CompetitionResult(
    val type: CompetitionType,
    val playerPigeonName: String,
    val playerRank: Int,
    val prizeEarned: Int,
    val standings: List<LeaderboardEntry>,
)

enum class GraphicsQuality(val labelFa: String) {
    LOW("پایین"),
    MEDIUM("متوسط"),
    HIGH("بالا"),
}

@JsonClass(generateAdapter = true)
data class GameSettings(
    val soundEnabled: Boolean = true,
    val fastTime: Boolean = false,
    val weatherEnabled: Boolean = true,
    val cameraSensitivity: Float = 1.0f,
    val thirdPersonDistance: Float = 440f,
    val defaultCameraMode: String = "THIRD_PERSON",
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val controlScale: Float = 1.0f,
)

@JsonClass(generateAdapter = true)
data class GameSnapshot(
    val coins: Int,
    val xp: Int,
    val reputation: Int,
    val playerName: String,
    val playerX: Float,
    val playerZ: Float,
    val day: Int,
    val timeOfDay: Float,          // 0..24
    val season: Season,
    val weather: Weather,
    val marketTrendMultiplier: Double,
    val pigeons: List<Pigeon>,
    val eggs: List<Egg>,
    val marketStock: List<Pigeon>,
    val rivals: List<Rival>,
    val wildPigeons: List<WildPigeon>,
    val inventory: Map<String, Int>,
    val rooftop: RooftopState,
    val missions: List<Mission>,
    val totalRacesWon: Int,
    val totalWildCaught: Int,
    val totalBredCount: Int,
    val settings: GameSettings,
    val lastSavedMillis: Long = System.currentTimeMillis(),
)

enum class AppScreen {
    MENU,
    PLAYING,
}

enum class CameraMode(val labelFa: String) {
    THIRD_PERSON("سوم‌شخص"),
    FIRST_PERSON("اول‌شخص"),
}

enum class HandActionKind {
    IDLE,
    FEED,
    WATER,
    PET,
}

enum class ActiveSheet {
    NONE,
    LOFT,
    BAZAAR,
    SUPPLIES,
    CONSTRUCTION,
    ARENA,
    RIVALS,
    RIVAL_DETAIL,
    MAP,
    MISSIONS,
    SETTINGS,
    CATCH_MINIGAME,
    FLYING_RACE,
}
