package com.example.game

import com.example.model.AllelePair
import com.example.model.EyeColor
import com.example.model.Gender
import com.example.model.Genetics
import com.example.model.Pigeon
import com.example.model.PlumageColor
import com.example.model.Rarity
import com.example.model.WingPattern
import kotlin.math.roundToInt
import kotlin.random.Random

object GeneticsEngine {

    private val maleNames = listOf(
        "سفیدپر", "طوفان", "شاهین", "پاشا", "رعد", "شازده", "یاقوت", "زرین",
        "سیاه‌تاج", "بام‌گرد", "قهرمان", "فیروزه", "تندباد", "آرش", "سهراب",
        "پهلوان", "دریا", "خورشید", "همایون", "شفق", "الماس", "کوهیار",
    )

    private val femaleNames = listOf(
        "ستاره", "پریا", "نازنین", "مرجان", "ابرک", "سپیده", "آهو", "نغمه",
        "یاسمن", "طلوع", "صدف", "مروارید", "مهتاب", "رویا", "ترانه", "نرگس",
        "باران", "گلبرگ", "آسمان", "نگین", "عسل", "پروانه",
    )

    private val breedByColor = mapOf(
        PlumageColor.WHITE to "کفتر تهرانی سفید",
        PlumageColor.BLACK to "کلاغی مشکی",
        PlumageColor.GRAY to "سار خاکستری",
        PlumageColor.BLUE_SILVER to "سار آبی‌نقره‌ای",
        PlumageColor.BROWN to "قهوه‌ای کاشانی",
        PlumageColor.RED to "سرخ یزدی",
        PlumageColor.PIED to "ابلغ دورنگ",
        PlumageColor.GOLDEN to "همای افسانه‌ای",
    )

    fun randomName(gender: Gender, rng: Random = Random.Default): String =
        if (gender == Gender.MALE) maleNames.random(rng) else femaleNames.random(rng)

    private fun serialFor(rng: Random = Random.Default): String =
        "IR-${rng.nextInt(1000, 9999)}-${('A'..'Z').random(rng)}${rng.nextInt(10, 99)}"

    fun breedLabel(genetics: Genetics): String {
        val base = breedByColor[genetics.expressedColor] ?: "کفتر ایرانی"
        return when {
            genetics.expressedColor == PlumageColor.GOLDEN && genetics.hasCrest -> "هما تاجدار افسانه‌ای"
            genetics.hasFanTail -> "دم‌چتری $base"
            genetics.hasCrest && genetics.hasFeatheredFeet -> "کاکل‌پاپر $base"
            genetics.hasCrest -> "کاکل‌دار $base"
            genetics.hasFeatheredFeet -> "پاپر $base"
            genetics.expressedPattern == WingPattern.COLLARED -> "طوقی $base"
            genetics.expressedPattern == WingPattern.SADDLED -> "پشت‌دار $base"
            else -> base
        }
    }

    fun evaluateRarity(genetics: Genetics, generation: Int = 1): Rarity {
        var score = 0
        if (genetics.expressedColor == PlumageColor.GOLDEN) score += 6
        if (genetics.iridescentMutation) score += 4
        if (genetics.hasCrest) score += 2
        if (genetics.hasFeatheredFeet) score += 2
        if (genetics.hasFanTail) score += 3
        if (genetics.expressedEye == EyeColor.SKY || genetics.expressedEye == EyeColor.PEARL) score += 2
        if (genetics.expressedEye == EyeColor.RUBY) score += 1
        if (genetics.expressedPattern == WingPattern.COLLARED || genetics.expressedPattern == WingPattern.SADDLED) score += 2
        if (genetics.expressedColor == PlumageColor.PIED) score += 1
        if (generation >= 3) score += 1
        if (generation >= 5) score += 1

        return when {
            score >= 9 -> Rarity.LEGENDARY
            score >= 6 -> Rarity.ULTRA_RARE
            score >= 4 -> Rarity.RARE
            score >= 2 -> Rarity.UNCOMMON
            else -> Rarity.COMMON
        }
    }

    fun generateRandomPigeon(
        targetRarity: Rarity? = null,
        gender: Gender? = null,
        ageDays: Int? = null,
        breederName: String = "بازار شهر",
        rng: Random = Random.Default,
    ): Pigeon {
        val rarity = targetRarity ?: rollRarity(rng)
        val g = gender ?: if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE

        val colorPool = when (rarity) {
            Rarity.COMMON -> listOf(PlumageColor.WHITE, PlumageColor.GRAY, PlumageColor.BLACK, PlumageColor.BROWN)
            Rarity.UNCOMMON -> listOf(PlumageColor.BLUE_SILVER, PlumageColor.RED, PlumageColor.WHITE, PlumageColor.BLACK)
            Rarity.RARE -> listOf(PlumageColor.PIED, PlumageColor.RED, PlumageColor.BLUE_SILVER)
            Rarity.ULTRA_RARE -> listOf(PlumageColor.PIED, PlumageColor.BLUE_SILVER, PlumageColor.RED, PlumageColor.WHITE)
            Rarity.LEGENDARY -> listOf(PlumageColor.GOLDEN)
        }
        val c1 = colorPool.random(rng)
        val c2 = if (rarity == Rarity.LEGENDARY) PlumageColor.GOLDEN
        else if (c1 == PlumageColor.PIED) listOf(PlumageColor.WHITE, PlumageColor.BLACK).random(rng)
        else if (rng.nextFloat() < 0.35f) PlumageColor.entries.filter { it != PlumageColor.GOLDEN }.random(rng) else c1

        val colorPair = if (c1 == PlumageColor.PIED) AllelePair(PlumageColor.WHITE.code, PlumageColor.BLACK.code)
        else AllelePair(c1.code, c2.code)

        val patternPool = WingPattern.entries
        val p1 = when (rarity) {
            Rarity.LEGENDARY, Rarity.ULTRA_RARE -> listOf(WingPattern.COLLARED, WingPattern.SADDLED, WingPattern.PIED).random(rng)
            Rarity.RARE -> listOf(WingPattern.CHECKER, WingPattern.PIED, WingPattern.COLLARED).random(rng)
            else -> patternPool.random(rng)
        }
        val p2 = if (rng.nextFloat() < 0.55f) p1 else patternPool.random(rng)

        val eyePool = when (rarity) {
            Rarity.LEGENDARY -> listOf(EyeColor.SKY, EyeColor.PEARL, EyeColor.RUBY)
            Rarity.ULTRA_RARE -> listOf(EyeColor.SKY, EyeColor.PEARL, EyeColor.RUBY)
            Rarity.RARE -> listOf(EyeColor.RUBY, EyeColor.PEARL, EyeColor.AMBER)
            else -> listOf(EyeColor.BLACK, EyeColor.AMBER, EyeColor.RUBY)
        }
        val e1 = eyePool.random(rng)
        val e2 = if (rng.nextFloat() < 0.6f) e1 else eyePool.random(rng)

        val crestChance = when (rarity) {
            Rarity.LEGENDARY -> 0.85f
            Rarity.ULTRA_RARE -> 0.55f
            Rarity.RARE -> 0.35f
            Rarity.UNCOMMON -> 0.15f
            Rarity.COMMON -> 0.05f
        }
        val feetChance = when (rarity) {
            Rarity.LEGENDARY -> 0.75f
            Rarity.ULTRA_RARE -> 0.5f
            Rarity.RARE -> 0.3f
            else -> 0.1f
        }
        val fanChance = when (rarity) {
            Rarity.LEGENDARY -> 0.8f
            Rarity.ULTRA_RARE -> 0.4f
            Rarity.RARE -> 0.2f
            else -> 0.05f
        }

        val genetics = Genetics(
            colorGenes = colorPair,
            patternGenes = AllelePair(p1.code, p2.code),
            eyeGenes = AllelePair(e1.code, e2.code),
            crestGenes = makeRecessivePair("C", "c", crestChance, rng),
            featherFeetGenes = makeRecessivePair("F", "f", feetChance, rng),
            fanTailGenes = makeRecessivePair("T", "t", fanChance, rng),
            iridescentMutation = rarity == Rarity.LEGENDARY || (rarity == Rarity.ULTRA_RARE && rng.nextFloat() < 0.45f),
        )

        val baseStat = when (rarity) {
            Rarity.COMMON -> 34..54
            Rarity.UNCOMMON -> 46..66
            Rarity.RARE -> 58..78
            Rarity.ULTRA_RARE -> 70..89
            Rarity.LEGENDARY -> 84..99
        }

        return Pigeon(
            id = "p_${System.nanoTime()}_${rng.nextInt(10000)}",
            serialNumber = serialFor(rng),
            name = randomName(g, rng),
            breedName = breedLabel(genetics),
            gender = g,
            ageDays = ageDays ?: rng.nextInt(10, 42),
            rarity = rarity,
            genetics = genetics,
            generation = 1,
            breederName = breederName,
            hunger = rng.nextInt(72, 98).toFloat(),
            thirst = rng.nextInt(72, 98).toFloat(),
            health = rng.nextInt(84, 100).toFloat(),
            cleanliness = rng.nextInt(74, 98).toFloat(),
            happiness = rng.nextInt(72, 96).toFloat(),
            flightPower = baseStat.random(rng),
            speed = baseStat.random(rng),
            beauty = baseStat.random(rng),
        )
    }

    private fun makeRecessivePair(dom: String, rec: String, homozygousChance: Float, rng: Random): AllelePair {
        val roll = rng.nextFloat()
        return when {
            roll < homozygousChance -> AllelePair(rec, rec)
            roll < homozygousChance + 0.30f -> AllelePair(dom, rec)
            else -> AllelePair(dom, dom)
        }
    }

    fun rollRarity(rng: Random = Random.Default): Rarity {
        val r = rng.nextFloat()
        return when {
            r < 0.46f -> Rarity.COMMON
            r < 0.76f -> Rarity.UNCOMMON
            r < 0.92f -> Rarity.RARE
            r < 0.98f -> Rarity.ULTRA_RARE
            else -> Rarity.LEGENDARY
        }
    }

    private fun pickAllele(pair: AllelePair, rng: Random): String =
        if (rng.nextBoolean()) pair.first else pair.second

    fun breed(father: Pigeon, mother: Pigeon, breederName: String = "شما", rng: Random = Random.Default): Pigeon {
        val fg = father.genetics
        val mg = mother.genetics

        val childColorFirst = pickAllele(fg.colorGenes, rng)
        val childColorSecond = pickAllele(mg.colorGenes, rng)

        // Small realistic genetic mutation possibility!
        val mutatedGolden = rng.nextFloat() < (if (fg.iridescentMutation || mg.iridescentMutation) 0.14f else 0.025f)
        val finalColorGenes = if (mutatedGolden && rng.nextFloat() < 0.45f) {
            AllelePair(PlumageColor.GOLDEN.code, if (rng.nextFloat() < 0.45f) PlumageColor.GOLDEN.code else childColorSecond)
        } else {
            AllelePair(childColorFirst, childColorSecond)
        }

        // Special White x Black real-world cross surprise (white, black, gray, or pied!)
        val fExp = fg.expressedColor
        val mExp = mg.expressedColor
        val effectiveColorGenes = if ((fExp == PlumageColor.WHITE && mExp == PlumageColor.BLACK) ||
            (fExp == PlumageColor.BLACK && mExp == PlumageColor.WHITE)
        ) {
            when (rng.nextInt(4)) {
                0 -> AllelePair(PlumageColor.WHITE.code, PlumageColor.WHITE.code)
                1 -> AllelePair(PlumageColor.BLACK.code, PlumageColor.BLACK.code)
                2 -> AllelePair(PlumageColor.WHITE.code, PlumageColor.BLUE_SILVER.code) // expresses GRAY!
                else -> AllelePair(PlumageColor.WHITE.code, PlumageColor.BLACK.code) // expresses PIED!
            }
        } else finalColorGenes

        val childGenetics = Genetics(
            colorGenes = effectiveColorGenes,
            patternGenes = AllelePair(pickAllele(fg.patternGenes, rng), pickAllele(mg.patternGenes, rng)),
            eyeGenes = AllelePair(pickAllele(fg.eyeGenes, rng), pickAllele(mg.eyeGenes, rng)),
            crestGenes = AllelePair(pickAllele(fg.crestGenes, rng), pickAllele(mg.crestGenes, rng)),
            featherFeetGenes = AllelePair(pickAllele(fg.featherFeetGenes, rng), pickAllele(mg.featherFeetGenes, rng)),
            fanTailGenes = AllelePair(pickAllele(fg.fanTailGenes, rng), pickAllele(mg.fanTailGenes, rng)),
            iridescentMutation = mutatedGolden || ((fg.iridescentMutation || mg.iridescentMutation) && rng.nextFloat() < 0.35f),
        )

        val gen = maxOf(father.generation, mother.generation) + 1
        val gender = if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE
        val rarity = maxOf(
            evaluateRarity(childGenetics, gen),
            if (father.rarity.tier >= 4 && mother.rarity.tier >= 4 && rng.nextFloat() < 0.3f) Rarity.LEGENDARY else Rarity.COMMON,
        )

        fun inheritStat(a: Int, b: Int): Int {
            val avg = (a + b) / 2.0
            val bonus = (rarity.tier - 1) * 2.0
            val variance = rng.nextInt(-6, 11)
            return (avg + bonus + variance).roundToInt().coerceIn(20, 100)
        }

        return Pigeon(
            id = "p_${System.nanoTime()}_${rng.nextInt(10000)}",
            serialNumber = serialFor(rng),
            name = randomName(gender, rng),
            breedName = breedLabel(childGenetics),
            gender = gender,
            ageDays = 0,
            rarity = rarity,
            genetics = childGenetics,
            generation = gen,
            fatherId = father.id,
            motherId = mother.id,
            fatherName = father.name,
            motherName = mother.name,
            breederName = breederName,
            hunger = 100f,
            thirst = 100f,
            health = 98f,
            cleanliness = 100f,
            happiness = 95f,
            flightPower = inheritStat(father.flightPower, mother.flightPower),
            speed = inheritStat(father.speed, mother.speed),
            beauty = inheritStat(father.beauty, mother.beauty),
        )
    }

    data class GeneticPrediction(
        val colorProbabilities: List<Pair<PlumageColor, Int>>,
        val patternProbabilities: List<Pair<WingPattern, Int>>,
        val crestChance: Int,
        val featheredFeetChance: Int,
        val fanTailChance: Int,
        val rareUpgradeChance: Int,
    )

    fun predictOffspring(p1: Pigeon, p2: Pigeon): GeneticPrediction {
        val g1 = p1.genetics
        val g2 = p2.genetics

        val colorCounts = mutableMapOf<PlumageColor, Int>()
        val c1List = listOf(g1.colorGenes.first, g1.colorGenes.second)
        val c2List = listOf(g2.colorGenes.first, g2.colorGenes.second)
        val fExp = g1.expressedColor
        val mExp = g2.expressedColor
        if ((fExp == PlumageColor.WHITE && mExp == PlumageColor.BLACK) ||
            (fExp == PlumageColor.BLACK && mExp == PlumageColor.WHITE)
        ) {
            colorCounts[PlumageColor.WHITE] = 25
            colorCounts[PlumageColor.BLACK] = 25
            colorCounts[PlumageColor.GRAY] = 25
            colorCounts[PlumageColor.PIED] = 25
        } else {
            for (a in c1List) {
                for (b in c2List) {
                    val temp = g1.copy(colorGenes = AllelePair(a, b))
                    colorCounts[temp.expressedColor] = (colorCounts[temp.expressedColor] ?: 0) + 25
                }
            }
        }

        val patternCounts = mutableMapOf<WingPattern, Int>()
        for (a in listOf(g1.patternGenes.first, g1.patternGenes.second)) {
            for (b in listOf(g2.patternGenes.first, g2.patternGenes.second)) {
                val temp = g1.copy(patternGenes = AllelePair(a, b))
                patternCounts[temp.expressedPattern] = (patternCounts[temp.expressedPattern] ?: 0) + 25
            }
        }

        fun recessiveProb(a: AllelePair, b: AllelePair, rec: String): Int {
            var count = 0
            for (x in listOf(a.first, a.second)) {
                for (y in listOf(b.first, b.second)) {
                    if (x == rec && y == rec) count++
                }
            }
            return count * 25
        }

        val rareChance = ((maxOf(p1.rarity.tier, p2.rarity.tier) * 14) +
            (if (g1.iridescentMutation || g2.iridescentMutation) 20 else 0)).coerceIn(8, 92)

        return GeneticPrediction(
            colorProbabilities = colorCounts.entries.sortedByDescending { it.value }.map { it.key to it.value },
            patternProbabilities = patternCounts.entries.sortedByDescending { it.value }.map { it.key to it.value },
            crestChance = recessiveProb(g1.crestGenes, g2.crestGenes, "c"),
            featheredFeetChance = recessiveProb(g1.featherFeetGenes, g2.featherFeetGenes, "f"),
            fanTailChance = recessiveProb(g1.fanTailGenes, g2.fanTailGenes, "t"),
            rareUpgradeChance = rareChance,
        )
    }
}
