// AI-generated with Claude Code (Claude Opus 5.5), 2026-11-30, reviewed by Dongkun Moon
package com.swpp.stylemate.data

import com.swpp.stylemate.ui.profile.BodyProfileViewModel
import com.swpp.stylemate.ui.profile.SetupState
import com.swpp.stylemate.ui.profile.SetupStep
import org.junit.Assert.*
import org.junit.Test

/** Issue #129: a profile the server would refuse is caught and the value is named. */
class SavableRangeTest {
    @Test fun aMeasurementOutsideTheSavableRangeIsNamedInsteadOfSaved() {
        val store = InMemoryBodyProfileStore().apply { saveOnboarding(OnboardingProgress(8, true)) }
        val model = BodyProfileViewModel(FakeBodyAnalyzer(0), store)
        model.startReanalysis()
        // What review shows after an analysis, with the thigh edited below what the server accepts.
        val reviewed = BodyProfileViewModel::class.java.getDeclaredField("_setup").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val flow = reviewed.get(model) as kotlinx.coroutines.flow.MutableStateFlow<SetupState>
        flow.value = flow.value.copy(step = SetupStep.REVIEW, lastInput = AnalysisInput(168, 44, Gender.FEMALE),
            measurements = listOf(BodyMeasurement(MeasurementType.CHEST, 80.0, Confidence.MEDIUM),
                BodyMeasurement(MeasurementType.THIGH, 45.0, Confidence.MEDIUM)))
        model.editMeasurement(MeasurementType.THIGH, 10.0)
        model.confirmProfile()
        assertNull(store.load())
        assertTrue(model.setup.value.errorMessage!!.contains("허벅지둘레"))
        assertTrue(model.setup.value.errorMessage!!.contains("15~120"))

        model.editMeasurement(MeasurementType.THIGH, 44.0)
        model.confirmProfile()
        assertEquals(44.0, store.load()!!.measurements.first { it.type == MeasurementType.THIGH }.valueCm, 0.0)
    }

    @Test fun savableRangesMatchTheServer() {
        assertEquals(15.0..120.0, MeasurementType.THIGH.savableRange)
        assertEquals(40.0..200.0, MeasurementType.CHEST.savableRange)
        assertTrue(MeasurementType.entries.all { it.savableRange.start >= 5.0 && it.savableRange.endInclusive <= 250.0 })
    }

    @Test fun extremeButRealBodiesFitTheRanges() {
        // Very thin (thigh 35, waist 55), very large (waist 170, hip 180), very short and very tall people.
        val real = mapOf(MeasurementType.THIGH to listOf(35.0, 95.0), MeasurementType.WAIST to listOf(55.0, 170.0),
            MeasurementType.HIP to listOf(70.0, 180.0), MeasurementType.CHEST to listOf(65.0, 165.0),
            MeasurementType.INSEAM to listOf(55.0, 105.0), MeasurementType.SHOULDER_WIDTH to listOf(30.0, 60.0))
        real.forEach { (type, values) -> values.forEach { assertTrue("$type $it", it in type.savableRange) } }
        assertFalse(-5.0 in MeasurementType.WAIST.savableRange)
        assertFalse(999.0 in MeasurementType.CHEST.savableRange)
    }
}
