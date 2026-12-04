// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-03, reviewed by Dongkun Moon
package com.swpp.stylemate.data

import org.junit.Assert.*
import org.junit.Test

/** 실루엣 체형 from chest, waist, hip and shoulder width (issue #139). */
class BodySilhouetteTest {
    private fun shape(chest: Double, waist: Double, hip: Double, shoulder: Double, height: Int = 162,
                      gender: Gender = Gender.FEMALE) = bodySilhouetteOf(chest, waist, hip, shoulder, height, gender).shape

    @Test fun balancedWithADefinedWaistIsAnHourglass() =
        assertEquals(BodySilhouette.HOURGLASS, shape(chest = 88.0, waist = 60.0, hip = 96.0, shoulder = 38.0))

    @Test fun balancedWithAStraightWaistIsARectangle() =
        assertEquals(BodySilhouette.RECTANGLE, shape(chest = 86.0, waist = 70.0, hip = 96.0, shoulder = 38.0))

    @Test fun widerHipsAreATriangle() =
        assertEquals(BodySilhouette.TRIANGLE, shape(chest = 80.0, waist = 64.0, hip = 102.0, shoulder = 35.0))

    @Test fun widerChestAndShouldersAreAnInvertedTriangle() =
        assertEquals(BodySilhouette.INVERTED_TRIANGLE, shape(chest = 96.0, waist = 68.0, hip = 92.0, shoulder = 41.0))

    @Test fun aWaistAsLargeAsChestAndHipIsRound() =
        assertEquals(BodySilhouette.ROUND, shape(chest = 104.0, waist = 102.0, hip = 106.0, shoulder = 40.0))

    @Test fun anAverageManIsNotAnInvertedTriangleOnlyForBeingAMan() {
        // close to the male means: chest a little larger than hip, as for most men
        assertEquals(BodySilhouette.RECTANGLE, shape(chest = 97.0, waist = 79.5, hip = 95.0, shoulder = 46.0,
            height = 174, gender = Gender.MALE))
    }

    @Test fun theFrameResultCarriesTheSilhouette() {
        val body = listOf(
            MeasurementType.CHEST to 80.0, MeasurementType.WAIST to 64.0, MeasurementType.HIP to 102.0,
            MeasurementType.SHOULDER_WIDTH to 35.0, MeasurementType.WRIST to 14.5,
        ).map { (type, value) -> BodyMeasurement(type, value, Confidence.MEDIUM) }
        val silhouette = bodyFrameOf(body, 160, Gender.FEMALE)!!.silhouette!!
        assertEquals(BodySilhouette.TRIANGLE, silhouette.shape)
        assertEquals(102.0 / 3, silhouette.hipCm, 1e-9)
    }
}
