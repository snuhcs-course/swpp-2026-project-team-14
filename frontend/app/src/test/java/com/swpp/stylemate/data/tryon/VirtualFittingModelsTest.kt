package com.swpp.stylemate.data.tryon

import com.swpp.stylemate.data.AnalysisInput
import com.swpp.stylemate.data.Gender
import org.junit.Assert.*
import org.junit.Test

class VirtualFittingModelsTest {
    @Test fun catalogHasFiveCentimeterHeightsAndAnExtraSlenderBuildForWomen() {
        assertEquals(49, VirtualFittingModels.all.size)
        assertEquals(49, VirtualFittingModels.all.map { it.id }.distinct().size)
        assertTrue(VirtualFittingModels.all.filter { it.id.endsWith("_fuller") }.all { it.sourceKey.endsWith(":v2") })
        assertTrue(VirtualFittingModels.all.filterNot { it.id.endsWith("_fuller") }.all { it.sourceKey.endsWith(":v1") })
        for (gender in listOf(Gender.MALE, Gender.FEMALE)) {
            val rows = VirtualFittingModels.all.filter { it.gender == gender }
            val builds = if (gender == Gender.MALE) 3 else 4
            val heights = if (gender == Gender.MALE) 160..190 step 5 else 150..180 step 5
            assertEquals(7 * builds, rows.size)
            assertEquals(heights.toList(), rows.map { it.heightCm }.distinct())
            assertTrue(rows.groupBy { it.heightCm }.values.all { it.size == builds })
        }
    }

    @Test fun slenderFemaleFeedbackSelectsTheFortyFiveKilogramReference() {
        val selected = VirtualFittingModels.closest(AnalysisInput(168, 44, Gender.FEMALE))!!
        assertEquals("female_170_very_slim", selected.id)
        assertEquals(170, selected.heightCm)
        assertEquals(45, selected.weightKg)
        assertEquals("virtual:female_170_very_slim:v1", selected.sourceKey)
        assertEquals("tryon/models/v1/female_170_very_slim.webp", selected.assetPath)
        assertEquals("female_170_slim",
            VirtualFittingModels.closest(AnalysisInput(168, 54, Gender.FEMALE))!!.id)
    }

    @Test fun intermediateHeightsSelectTheirOwnReferences() {
        assertEquals("male_165_regular", VirtualFittingModels.closest(AnalysisInput(166, 63, Gender.MALE))!!.id)
        assertEquals("male_175_slim", VirtualFittingModels.closest(AnalysisInput(174, 59, Gender.MALE))!!.id)
        assertEquals("male_185_fuller", VirtualFittingModels.closest(AnalysisInput(184, 91, Gender.MALE))!!.id)
        assertEquals("female_155_very_slim", VirtualFittingModels.closest(AnalysisInput(155, 37, Gender.FEMALE))!!.id)
        assertEquals("female_165_regular", VirtualFittingModels.closest(AnalysisInput(164, 59, Gender.FEMALE))!!.id)
        assertEquals("female_175_fuller", VirtualFittingModels.closest(AnalysisInput(176, 80, Gender.FEMALE))!!.id)
    }

    @Test fun everyReferenceIsSelectableAndKeepsItsOwnResultCacheKey() {
        for (model in VirtualFittingModels.all) {
            assertEquals(model, VirtualFittingModels.closest(AnalysisInput(model.heightCm, model.weightKg, model.gender)))
        }
        assertEquals(49, VirtualFittingModels.all.map { it.sourceKey }.distinct().size)
        assertEquals("virtual:male_170_regular:v1",
            VirtualFittingModels.closest(AnalysisInput(170, 66, Gender.MALE))!!.sourceKey)
        assertEquals("virtual:female_170_fuller:v2",
            VirtualFittingModels.closest(AnalysisInput(170, 75, Gender.FEMALE))!!.sourceKey)
    }

    @Test fun profilesOutsideTheCatalogStillUseTheNearestEndpoint() {
        assertEquals(160, VirtualFittingModels.closest(AnalysisInput(150, 45, Gender.MALE))!!.heightCm)
        assertEquals(190, VirtualFittingModels.closest(AnalysisInput(200, 100, Gender.MALE))!!.heightCm)
        assertEquals(150, VirtualFittingModels.closest(AnalysisInput(140, 40, Gender.FEMALE))!!.heightCm)
        assertEquals(180, VirtualFittingModels.closest(AnalysisInput(190, 70, Gender.FEMALE))!!.heightCm)
    }

    @Test fun selectionUsesGenderNearestHeightAndRelativeWeight() {
        fun selected(height: Int, weight: Int, gender: Gender = Gender.MALE) =
            VirtualFittingModels.closest(AnalysisInput(height, weight, gender))!!.id
        assertEquals("male_170_fuller", selected(170, 85))
        assertEquals("male_180_fuller", selected(180, 95))
        assertEquals("male_190_regular", selected(190, 83))
        assertEquals("male_160_slim", selected(160, 50))
        assertEquals("female_160_fuller", selected(160, 73, Gender.FEMALE))
        assertEquals("female_150_regular", selected(152, 50, Gender.FEMALE))
        assertEquals("female_180_slim", selected(180, 62, Gender.FEMALE))
        assertEquals(78, VirtualFittingModels.closest(AnalysisInput(170, 85, Gender.MALE))!!.weightKg)
        assertEquals(67, VirtualFittingModels.closest(AnalysisInput(160, 73, Gender.FEMALE))!!.weightKg)
    }

    @Test fun missingOrInvalidBodyInformationDoesNotGuessAModel() {
        assertNull(VirtualFittingModels.closest(null))
        assertNull(VirtualFittingModels.closest(AnalysisInput(170, null, Gender.MALE)))
        assertNull(VirtualFittingModels.closest(AnalysisInput(170, 70, Gender.UNSPECIFIED)))
        assertNull(VirtualFittingModels.closest(AnalysisInput(0, 70, Gender.MALE)))
        assertNull(VirtualFittingModels.closest(AnalysisInput(221, 70, Gender.MALE)))
        assertNull(VirtualFittingModels.closest(AnalysisInput(170, 201, Gender.FEMALE)))
        assertNull(VirtualFittingModels.closest(AnalysisInput(170, -1, Gender.MALE)))
    }
}
