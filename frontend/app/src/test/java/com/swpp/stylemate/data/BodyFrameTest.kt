// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-02, reviewed by Dongkun Moon
package com.swpp.stylemate.data

import com.swpp.stylemate.ui.profile.withAnd
import org.junit.Assert.*
import org.junit.Test

/** 골격 타입 from measurements (issue #139). */
class BodyFrameTest {
    private fun body(chest: Double, waist: Double, hip: Double, shoulder: Double, wrist: Double, bicep: Double,
                     thigh: Double, inseam: Double, edited: Boolean = false) = listOf(
        MeasurementType.CHEST to chest, MeasurementType.WAIST to waist, MeasurementType.HIP to hip,
        MeasurementType.SHOULDER_WIDTH to shoulder, MeasurementType.WRIST to wrist, MeasurementType.BICEP to bicep,
        MeasurementType.THIGH to thigh, MeasurementType.INSEAM to inseam,
    ).map { (type, value) -> BodyMeasurement(type, value, Confidence.MEDIUM, editedByUser = edited) }

    @Test fun upperBodyVolumeAndSmallJointsReadAsStraight() {
        val result = bodyFrameOf(body(92.0, 70.0, 94.0, 37.0, 14.2, 28.0, 51.0, 72.0), 162, Gender.FEMALE)!!
        assertEquals(BodyFrame.STRAIGHT, result.frame)
    }

    @Test fun lowerBodyVolumeAndADefinedWaistReadAsWave() {
        val result = bodyFrameOf(body(80.0, 60.0, 96.0, 35.0, 14.5, 24.5, 55.0, 72.0), 160, Gender.FEMALE)!!
        assertEquals(BodyFrame.WAVE, result.frame)
    }

    @Test fun wideShouldersThickWristsAndLongLegsReadAsNatural() {
        val result = bodyFrameOf(body(86.0, 64.0, 92.0, 42.0, 17.0, 26.0, 50.0, 79.0), 168, Gender.FEMALE)!!
        assertEquals(BodyFrame.NATURAL, result.frame)
    }

    @Test fun sharesAddUpAndAnEvenBodyIsAMix() {
        // close to the female means on every ratio
        val result = bodyFrameOf(body(85.7, 66.3, 96.0, 37.4, 15.2, 26.2, 52.0, 72.1), 160, Gender.FEMALE)!!
        assertEquals(1.0, result.shares.values.sum(), 1e-9)
        assertNotNull(result.second)
        assertTrue(result.title.contains(" · "))
    }

    @Test fun missingOrLooseClothingMeasurementsGiveNoType() {
        val full = body(80.0, 60.0, 96.0, 35.0, 14.5, 24.5, 55.0, 72.0)
        assertNull(bodyFrameOf(full.filter { it.type != MeasurementType.WRIST }, 160, Gender.FEMALE))
        assertNull(bodyFrameOf(full, 160, Gender.FEMALE, DetectedClothing(topLoose = true)))
        // values the user typed in count even under a loose top
        val typed = body(80.0, 60.0, 96.0, 35.0, 14.5, 24.5, 55.0, 72.0, edited = true)
        assertEquals(BodyFrame.WAVE, bodyFrameOf(typed, 160, Gender.FEMALE, DetectedClothing(topLoose = true))?.frame)
    }

    @Test fun optionalMeasurementsCanBeMissingAndGenderMayBeUnknown() {
        val core = body(80.0, 60.0, 96.0, 35.0, 14.5, 24.5, 55.0, 72.0)
            .filter { it.type !in setOf(MeasurementType.BICEP, MeasurementType.THIGH, MeasurementType.INSEAM) }
        assertNotNull(bodyFrameOf(core, 160, Gender.FEMALE))
        assertNotNull(bodyFrameOf(core, 160, Gender.UNSPECIFIED))
    }

    @Test fun theConnectingParticleFollowsTheLastSyllable() {
        assertEquals("웨이브와", withAnd("웨이브"))
        assertEquals("내추럴과", withAnd("내추럴"))
        assertEquals("스트레이트와", withAnd("스트레이트"))
    }
}
