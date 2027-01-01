package com.example

import com.example.game.GeneticsEngine
import com.example.game.WorldData
import com.example.model.Gender
import com.example.model.PlumageColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneticsEngineTest {
    @Test
    fun whiteCrossBlackPredictionSumsTo100WithAllFourOutcomes() {
        val snapshot = WorldData.createInitialSnapshot()
        val whiteMale = snapshot.pigeons.first { it.gender == Gender.MALE && it.genetics.expressedColor == PlumageColor.WHITE }
        val blackFemale = snapshot.pigeons.first { it.gender == Gender.FEMALE && it.genetics.expressedColor == PlumageColor.BLACK }

        val pred = GeneticsEngine.predictOffspring(whiteMale, blackFemale)
        val total = pred.colorProbabilities.sumOf { it.second }
        assertEquals(100, total)
        val colors = pred.colorProbabilities.map { it.first }.toSet()
        assertTrue(colors.contains(PlumageColor.WHITE))
        assertTrue(colors.contains(PlumageColor.BLACK))
        assertTrue(colors.contains(PlumageColor.GRAY))
        assertTrue(colors.contains(PlumageColor.PIED))
    }

    @Test
    fun breedIncrementsGenerationAndAssignsParents() {
        val snapshot = WorldData.createInitialSnapshot()
        val father = snapshot.pigeons.first { it.gender == Gender.MALE }
        val mother = snapshot.pigeons.first { it.gender == Gender.FEMALE }
        val child = GeneticsEngine.breed(father, mother, breederName = "تست")

        assertEquals(maxOf(father.generation, mother.generation) + 1, child.generation)
        assertEquals(father.id, child.fatherId)
        assertEquals(mother.id, child.motherId)
        assertEquals(0, child.ageDays)
    }

    @Test
    fun worldHasAtLeastTenRivalsAndAllCoreLandmarks() {
        val snapshot = WorldData.createInitialSnapshot()
        assertTrue(snapshot.rivals.size >= 10)
        assertTrue(snapshot.wildPigeons.isNotEmpty())
        assertTrue(snapshot.marketStock.isNotEmpty())
    }
}
