// AI-generated with Claude Code (Claude Opus 5.5), 2026-11-30, reviewed by Dongkun Moon
package com.swpp.stylemate.data

import com.swpp.stylemate.ui.profile.BodyProfileViewModel
import com.swpp.stylemate.ui.profile.SetupState
import com.swpp.stylemate.ui.profile.SetupStep
import org.junit.Assert.*
import org.junit.Test

/** Issue #129: gender, height and weight come first, and a profile the server would refuse is caught. */
class BodyBasicsStepTest {
    @Test fun basicsNeedGenderHeightAndWeight() {
        assertFalse(SetupState(heightText = "158", weightText = "50").basicsComplete)
        assertFalse(SetupState(gender = Gender.FEMALE, heightText = "158").basicsComplete)
        assertFalse(SetupState(gender = Gender.FEMALE, heightText = "90", weightText = "50").basicsComplete)
        assertTrue(SetupState(gender = Gender.FEMALE, heightText = "158", weightText = "50").basicsComplete)
    }

    @Test fun onboardingOpensTheBasicsBeforeThePhotos() {
        val store = InMemoryBodyProfileStore().apply { saveOnboarding(OnboardingProgress(3, false, "{}")) }
        val model = BodyProfileViewModel(FakeBodyAnalyzer(0), store)
        model.confirmOnboardingStyles()
        assertEquals(4, model.onboarding.value.step)
        assertEquals(SetupStep.BASICS, model.setup.value.step)

        model.confirmBasics()
        assertEquals("incomplete basics stay on the basics", SetupStep.BASICS, model.setup.value.step)
        model.setGender(Gender.FEMALE); model.setHeight("158"); model.setWeight("50")
        model.confirmBasics()
        assertEquals(SetupStep.INPUT, model.setup.value.step)
        model.backToBasics()
        assertEquals(SetupStep.BASICS, model.setup.value.step)
    }

    @Test fun aRestoredPhotoStepWithoutBasicsGoesBackToTheBasics() {
        val store = InMemoryBodyProfileStore().apply {
            saveOnboarding(OnboardingProgress(4, false, """{"height":"170","weight":"","gender":"UNSPECIFIED"}"""))
        }
        assertEquals(SetupStep.BASICS, BodyProfileViewModel(FakeBodyAnalyzer(0), store).setup.value.step)
        val complete = InMemoryBodyProfileStore().apply {
            saveOnboarding(OnboardingProgress(4, false, """{"height":"170","weight":"60","gender":"MALE"}"""))
        }
        assertEquals(SetupStep.INPUT, BodyProfileViewModel(FakeBodyAnalyzer(0), complete).setup.value.step)
    }

    @Test fun reanalysisFromMyStartsWithTheBasicsPrefilled() {
        val store = InMemoryBodyProfileStore().apply {
            save(BodyProfile(AnalysisInput(172, 65, Gender.MALE), emptyList(), PreferredFit.REGULAR, emptyList()))
            saveOnboarding(OnboardingProgress(8, true))
        }
        val model = BodyProfileViewModel(FakeBodyAnalyzer(0), store)
        model.startReanalysis()
        val state = model.setup.value
        assertEquals(SetupStep.BASICS, state.step)
        assertEquals(Triple("172", "65", Gender.MALE), Triple(state.heightText, state.weightText, state.gender))
        model.confirmBasics(SetupStep.GUIDE)
        assertEquals(SetupStep.GUIDE, model.setup.value.step)
    }

    @Test fun aMeasurementOutsideTheSavableRangeIsNamedInsteadOfSaved() {
        val store = InMemoryBodyProfileStore().apply { saveOnboarding(OnboardingProgress(8, true)) }
        val model = BodyProfileViewModel(FakeBodyAnalyzer(0), store)
        model.startReanalysis()
        model.setGender(Gender.FEMALE); model.setHeight("168"); model.setWeight("44")
        // What review shows after an analysis, with the thigh edited below what the server accepts.
        val input = AnalysisInput(168, 44, Gender.FEMALE)
        val reviewed = BodyProfileViewModel::class.java.getDeclaredField("_setup").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val flow = reviewed.get(model) as kotlinx.coroutines.flow.MutableStateFlow<SetupState>
        flow.value = flow.value.copy(step = SetupStep.REVIEW, lastInput = input, measurements = listOf(
            BodyMeasurement(MeasurementType.CHEST, 80.0, Confidence.MEDIUM),
            BodyMeasurement(MeasurementType.THIGH, 45.0, Confidence.MEDIUM),
        ))
        model.editMeasurement(MeasurementType.THIGH, 25.0)
        model.confirmProfile()
        assertNull(store.load())
        assertTrue(model.setup.value.errorMessage!!.contains("허벅지둘레"))
        assertTrue(model.setup.value.errorMessage!!.contains("30~100"))

        model.editMeasurement(MeasurementType.THIGH, 44.0)
        model.confirmProfile()
        assertEquals(44.0, store.load()!!.measurements.first { it.type == MeasurementType.THIGH }.valueCm, 0.0)
    }

    @Test fun savableRangesMatchTheServer() {
        assertEquals(30.0..100.0, MeasurementType.THIGH.savableRange)
        assertEquals(50.0..180.0, MeasurementType.CHEST.savableRange)
        assertTrue(MeasurementType.entries.all { it.savableRange.start >= 5.0 && it.savableRange.endInclusive <= 250.0 })
    }
}
