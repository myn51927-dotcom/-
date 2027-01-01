package com.example.game

import com.example.model.AllelePair
import com.example.model.EyeColor
import com.example.model.GameSettings
import com.example.model.GameSnapshot
import com.example.model.Gender
import com.example.model.Genetics
import com.example.model.LandmarkKind
import com.example.model.Mission
import com.example.model.MissionType
import com.example.model.Pigeon
import com.example.model.PlumageColor
import com.example.model.Rarity
import com.example.model.Rival
import com.example.model.RooftopState
import com.example.model.Season
import com.example.model.ShopItem
import com.example.model.ShopItemType
import com.example.model.Weather
import com.example.model.WildPigeon
import com.example.model.WingPattern
import com.example.model.WorldLandmark
import kotlin.random.Random

object WorldData {
    const val WORLD_SIZE = 1600f
    const val HOME_X = 800f
    const val HOME_Z = 820f

    val shopCatalog: List<ShopItem> = listOf(
        ShopItem(ShopItemType.SEED_BASIC, "دان معمولی (۱۰ وعده)", "ارزن و گندم تازه برای تغذیه روزانه کبوترها", 70, true, "feed"),
        ShopItem(ShopItemType.SEED_PREMIUM, "دان تقویتی (۵ وعده)", "مخلوط مغذی برای افزایش سرعت، پرواز و سلامت", 180, true, "feed"),
        ShopItem(ShopItemType.SEED_GOLDEN, "دان طلایی مسابقه (۳ وعده)", "انرژی‌زا و درخشان‌کننده پرها پیش از مسابقه", 320, true, "feed"),
        ShopItem(ShopItemType.WATERER, "آبخوری سفالی حرفه‌ای", "بهداشت و شادابی بیشتر هنگام آب‌دادن", 240, false, "care"),
        ShopItem(ShopItemType.FEEDER, "دان‌خوری چوبی استاندارد", "افزایش راندمان تغذیه و کاهش هدررفت دان", 260, false, "care"),
        ShopItem(ShopItemType.CLEANING_KIT, "لوازم نظافت (۵ بار)", "تمیز کردن لانه و درخشش پر کبوترها", 110, true, "care"),
        ShopItem(ShopItemType.CHICK_FORMULA, "مکمل مخصوص جوجه (۴ بار)", "رشد سریع‌تر و سلامت کامل جوجه‌ها", 160, true, "care"),
        ShopItem(ShopItemType.CAPTURE_NET, "تور ابریشمی صید (۳ بار)", "افزایش شانس گرفتن کبوترهای کمیاب آزاد در شهر", 140, true, "care"),
        ShopItem(ShopItemType.DECOR_CARPET, "قالیچه سنتی پشت‌بام", "تزئین ایرانی روی پشت‌بام و افزایش شادابی گله", 420, false, "decor"),
        ShopItem(ShopItemType.DECOR_LANTERN, "چراغ‌فانوس برنجی", "نور گرم شبانه در پشت‌بام شما", 380, false, "decor"),
        ShopItem(ShopItemType.DECOR_PLANTS, "گلدان یاس و شمعدانی", "زیبایی بیشتر و امتیاز ویژه در مسابقه زیبایی", 310, false, "decor"),
        ShopItem(ShopItemType.DECOR_FLAG, "پرچم فیروزه‌ای قهرمانی", "نشانه افتخار و احترام در محله", 540, false, "decor"),
    )

    val staticLandmarks: List<WorldLandmark> = listOf(
        WorldLandmark(
            id = "home",
            nameFa = "خانه و پشت‌بام شما",
            subtitleFa = "لانه، جفت‌گیری، نگهداری و ارتقا",
            kind = LandmarkKind.HOME_ROOFTOP,
            x = HOME_X,
            z = HOME_Z,
            width = 180f,
            depth = 160f,
            height = 75f,
            wallColorHex = 0xFFC58C64,
            roofColorHex = 0xFF9F5B3D,
            interactRadius = 120f,
        ),
        WorldLandmark(
            id = "bazaar",
            nameFa = "بازار بزرگ کبوتر",
            subtitleFa = "خرید و فروش نژادهای کمیاب و افسانه‌ای",
            kind = LandmarkKind.BAZAAR_PIGEON,
            x = 420f,
            z = 620f,
            width = 210f,
            depth = 140f,
            height = 88f,
            wallColorHex = 0xFFD2A172,
            roofColorHex = 0xFF1F7A8C,
            interactRadius = 125f,
        ),
        WorldLandmark(
            id = "supplies",
            nameFa = "فروشگاه لوازم",
            subtitleFa = "دان، آبخوری، تور صید و تزئینات",
            kind = LandmarkKind.SHOP_SUPPLIES,
            x = 1170f,
            z = 640f,
            width = 150f,
            depth = 120f,
            height = 68f,
            wallColorHex = 0xFFB88864,
            roofColorHex = 0xFFD97706,
            interactRadius = 110f,
        ),
        WorldLandmark(
            id = "construction",
            nameFa = "کارگاه ساخت‌وساز",
            subtitleFa = "لانه بزرگ، اتاق جوجه و طراحی بام",
            kind = LandmarkKind.SHOP_CONSTRUCTION,
            x = 1190f,
            z = 990f,
            width = 165f,
            depth = 125f,
            height = 72f,
            wallColorHex = 0xFFA47551,
            roofColorHex = 0xFF5D6D7E,
            interactRadius = 115f,
        ),
        WorldLandmark(
            id = "arena",
            nameFa = "میدان مسابقات",
            subtitleFa = "کبوترپرانی، نژاد و زیبایی",
            kind = LandmarkKind.ARENA,
            x = 800f,
            z = 300f,
            width = 230f,
            depth = 160f,
            height = 95f,
            wallColorHex = 0xFFD7BE9B,
            roofColorHex = 0xFF0E7490,
            interactRadius = 140f,
        ),
        WorldLandmark(
            id = "park",
            nameFa = "پارک و میدان فواره",
            subtitleFa = "گردش در شهر و یافتن کبوترهای آزاد",
            kind = LandmarkKind.PARK_SQUARE,
            x = 800f,
            z = 1260f,
            width = 260f,
            depth = 200f,
            height = 6f,
            wallColorHex = 0xFF2D6A4F,
            roofColorHex = 0xFF40916C,
            interactRadius = 140f,
        ),
    )

    data class TreeSpot(val x: Float, val z: Float, val scale: Float)

    val trees: List<TreeSpot> = listOf(
        TreeSpot(705f, 1185f, 1.15f), TreeSpot(895f, 1185f, 1.0f),
        TreeSpot(685f, 1320f, 1.25f), TreeSpot(915f, 1325f, 1.1f),
        TreeSpot(795f, 1380f, 0.95f), TreeSpot(560f, 940f, 0.9f),
        TreeSpot(1040f, 890f, 1.0f), TreeSpot(600f, 440f, 1.1f),
        TreeSpot(1010f, 430f, 1.05f), TreeSpot(320f, 860f, 0.95f),
        TreeSpot(1330f, 820f, 1.0f),
    )

    fun createRivals(rng: Random = Random.Default): List<Rival> {
        val defs = listOf(
            Triple("r1", "حاج کریم", Pair(220f, 360f)),
            Triple("r2", "استاد رضا", Pair(1360f, 340f)),
            Triple("r3", "ممد تهرانی", Pair(180f, 760f)),
            Triple("r4", "سید حسن", Pair(210f, 1120f)),
            Triple("r5", "عباس‌پور", Pair(440f, 1290f)),
            Triple("r6", "جواد کاشانی", Pair(1130f, 1310f)),
            Triple("r7", "داش اکبر", Pair(1390f, 1210f)),
            Triple("r8", "نادر یزدی", Pair(1420f, 800f)),
            Triple("r9", "امیر اصفهانی", Pair(500f, 230f)),
            Triple("r10", "کاظم تبریزی", Pair(1090f, 230f)),
        )
        val titles = listOf(
            "کهنه‌کار محله", "استاد پرش بلند", "مجموعه‌دار تهرانی", "عاشق شازده",
            "پرورش‌دهنده اصیل", "سلطان کاشانی", "کفترباز قدیمی", "بازرگان یزدی",
            "قهرمان نصف‌جهان", "پادشاه سارها",
        )
        val colors = listOf(
            0xFF3A6073, 0xFF7B3F3F, 0xFF2D6A4F, 0xFF6B4E71, 0xFF9B6A2F,
            0xFF2B6777, 0xFF8D4E3B, 0xFF4F5D75, 0xFF2A7B76, 0xFF7A5195,
        )
        val specialties = listOf(
            "سارهای استقامتی", "کبوترهای کاکل‌دار", "دم‌چتری سفید", "سرخ‌های یزدی",
            "کلاغی‌های اصیل", "ابلغ‌های کمیاب", "نژادهای مسابقه‌ای", "طوقی‌های زیبا",
            "هما و افسانه‌ای", "جفت‌های قهرمان",
        )
        return defs.mapIndexed { idx, (id, name, pos) ->
            val skill = (idx % 10) + 1
            val flockSize = 3 + (skill / 3)
            val flock = List(flockSize) {
                val rarity = when {
                    skill >= 9 && it == 0 -> Rarity.LEGENDARY
                    skill >= 6 && it == 0 -> Rarity.ULTRA_RARE
                    skill >= 4 && it <= 1 -> Rarity.RARE
                    rng.nextFloat() < 0.45f -> Rarity.UNCOMMON
                    else -> Rarity.COMMON
                }
                GeneticsEngine.generateRandomPigeon(targetRarity = rarity, breederName = name, rng = rng)
            }
            Rival(
                id = id,
                name = name,
                title = titles[idx],
                houseX = pos.first,
                houseZ = pos.second,
                roofColorHex = colors[idx],
                skillLevel = skill,
                reputation = 140 + skill * 95,
                coins = 900 + skill * 420,
                flock = flock,
                specialtyFa = specialties[idx],
            )
        }
    }

    fun rivalLandmarks(rivals: List<Rival>): List<WorldLandmark> = rivals.map { r ->
        WorldLandmark(
            id = "landmark_${r.id}",
            nameFa = "بام ${r.name}",
            subtitleFa = "${r.title} • ${r.specialtyFa}",
            kind = LandmarkKind.RIVAL_HOUSE,
            x = r.houseX,
            z = r.houseZ,
            width = 115f,
            depth = 105f,
            height = 58f + (r.skillLevel % 3) * 14f,
            wallColorHex = 0xFFBFA084,
            roofColorHex = r.roofColorHex,
            interactRadius = 92f,
            rivalId = r.id,
        )
    }

    fun allLandmarks(rivals: List<Rival>): List<WorldLandmark> = staticLandmarks + rivalLandmarks(rivals)

    fun createWildPigeons(rng: Random = Random.Default): List<WildPigeon> {
        val spots = listOf(
            Triple("پارک فواره", 760f, 1210f),
            Triple("کنار میدان", 880f, 1300f),
            Triple("کوچه بازار", 510f, 700f),
            Triple("پشت بام‌های کهنه", 640f, 470f),
            Triple("خیابان شرقی", 1040f, 760f),
            Triple("محوطه مسابقه", 940f, 360f),
        )
        return spots.mapIndexed { idx, (label, x, z) ->
            val rarity = when {
                idx == 3 && rng.nextFloat() < 0.25f -> Rarity.LEGENDARY
                rng.nextFloat() < 0.14f -> Rarity.ULTRA_RARE
                rng.nextFloat() < 0.35f -> Rarity.RARE
                rng.nextFloat() < 0.65f -> Rarity.UNCOMMON
                else -> Rarity.COMMON
            }
            WildPigeon(
                id = "wild_${System.nanoTime()}_$idx",
                x = x + rng.nextInt(-30, 31),
                z = z + rng.nextInt(-30, 31),
                flyHeight = rng.nextInt(12, 34).toFloat(),
                locationName = label,
                pigeon = GeneticsEngine.generateRandomPigeon(targetRarity = rarity, breederName = "آزاد در شهر", rng = rng),
            )
        }
    }

    fun createMarketStock(rng: Random = Random.Default): List<Pigeon> = listOf(
        GeneticsEngine.generateRandomPigeon(targetRarity = Rarity.COMMON, rng = rng),
        GeneticsEngine.generateRandomPigeon(targetRarity = Rarity.UNCOMMON, rng = rng),
        GeneticsEngine.generateRandomPigeon(targetRarity = Rarity.UNCOMMON, rng = rng),
        GeneticsEngine.generateRandomPigeon(targetRarity = Rarity.RARE, rng = rng),
        GeneticsEngine.generateRandomPigeon(
            targetRarity = if (rng.nextFloat() < 0.72f) Rarity.ULTRA_RARE else Rarity.RARE,
            rng = rng,
        ),
        GeneticsEngine.generateRandomPigeon(
            targetRarity = if (rng.nextFloat() < 0.38f) Rarity.LEGENDARY else Rarity.ULTRA_RARE,
            rng = rng,
        ),
    )

    fun createStarterMissions(): List<Mission> = listOf(
        Mission("m_feed", "مراقبت از گله", "به ۳ کبوتر غذا یا آب بدهید", MissionType.FEED, target = 3, rewardCoins = 220, rewardXp = 60),
        Mission("m_breed", "آغاز نسل جدید", "اولین جفت‌گیری را انجام دهید", MissionType.BREED, target = 1, rewardCoins = 340, rewardXp = 90),
        Mission("m_catch", "صیاد کوچه‌ها", "یک کبوتر آزاد در شهر بگیرید", MissionType.CATCH_WILD, target = 1, rewardCoins = 400, rewardXp = 110),
        Mission("m_win", "افتخار محله", "در یکی از مسابقات اول شوید", MissionType.WIN_COMPETITION, target = 1, rewardCoins = 650, rewardXp = 180),
        Mission("m_upgrade", "توسعه پشت‌بام", "لانه یا پشت‌بام را ارتقا دهید", MissionType.BUY_UPGRADE, target = 1, rewardCoins = 480, rewardXp = 120),
        Mission("m_rare", "شکارچی نژاد خاص", "یک کبوتر کمیاب یا بالاتر داشته باشید", MissionType.OWN_RARE, target = 1, rewardCoins = 550, rewardXp = 150),
    )

    fun createInitialSnapshot(rng: Random = Random.Default): GameSnapshot {
        // Starter pair: White Male + Black Female so the player immediately sees real genetics (White, Black, Gray, Pied)!
        val whiteMale = Pigeon(
            id = "starter_m1",
            serialNumber = "IR-1001-A1",
            name = "سپیدپر",
            breedName = "کفتر تهرانی سفید",
            gender = Gender.MALE,
            ageDays = 18,
            rarity = Rarity.UNCOMMON,
            genetics = Genetics(
                colorGenes = AllelePair(PlumageColor.WHITE.code, PlumageColor.WHITE.code),
                patternGenes = AllelePair(WingPattern.SOLID.code, WingPattern.COLLARED.code),
                eyeGenes = AllelePair(EyeColor.PEARL.code, EyeColor.AMBER.code),
                crestGenes = AllelePair("C", "c"),
                featherFeetGenes = AllelePair("F", "F"),
                fanTailGenes = AllelePair("T", "t"),
            ),
            breederName = "هدیه پدربزرگ",
            flightPower = 58,
            speed = 56,
            beauty = 64,
        )
        val blackFemale = Pigeon(
            id = "starter_f1",
            serialNumber = "IR-1002-B2",
            name = "شبنم",
            breedName = "کلاغی مشکی",
            gender = Gender.FEMALE,
            ageDays = 16,
            rarity = Rarity.UNCOMMON,
            genetics = Genetics(
                colorGenes = AllelePair(PlumageColor.BLACK.code, PlumageColor.BLACK.code),
                patternGenes = AllelePair(WingPattern.SOLID.code, WingPattern.PIED.code),
                eyeGenes = AllelePair(EyeColor.RUBY.code, EyeColor.BLACK.code),
                crestGenes = AllelePair("C", "c"),
                featherFeetGenes = AllelePair("F", "f"),
                fanTailGenes = AllelePair("T", "T"),
            ),
            breederName = "هدیه پدربزرگ",
            flightPower = 54,
            speed = 60,
            beauty = 62,
        )
        val silverMale = GeneticsEngine.generateRandomPigeon(
            targetRarity = Rarity.COMMON,
            gender = Gender.MALE,
            ageDays = 14,
            breederName = "محله قدیمی",
            rng = rng,
        )
        val rivals = createRivals(rng)
        return GameSnapshot(
            coins = 1250,
            xp = 0,
            reputation = 100,
            playerName = "امیر",
            playerX = HOME_X,
            playerZ = HOME_Z + 115f,
            day = 1,
            timeOfDay = 16.5f, // Warm golden hour start!
            season = Season.SPRING,
            weather = Weather.SUNNY,
            marketTrendMultiplier = 1.0,
            pigeons = listOf(whiteMale, blackFemale, silverMale),
            eggs = emptyList(),
            marketStock = createMarketStock(rng),
            rivals = rivals,
            wildPigeons = createWildPigeons(rng),
            inventory = mapOf(
                ShopItemType.SEED_BASIC.name to 12,
                ShopItemType.SEED_PREMIUM.name to 3,
                ShopItemType.CLEANING_KIT.name to 4,
                ShopItemType.CHICK_FORMULA.name to 2,
                ShopItemType.CAPTURE_NET.name to 3,
            ),
            rooftop = RooftopState(),
            missions = createStarterMissions(),
            totalRacesWon = 0,
            totalWildCaught = 0,
            totalBredCount = 0,
            settings = GameSettings(),
        )
    }
}
