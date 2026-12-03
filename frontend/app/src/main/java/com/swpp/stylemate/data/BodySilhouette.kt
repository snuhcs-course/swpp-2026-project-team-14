// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-03, reviewed by Dongkun Moon
package com.swpp.stylemate.data

/**
 * 실루엣 체형 (issue #139): the outline the body makes from the front, from shoulders, chest, waist and hip.
 *
 * Unlike the 골격 타입 this is what the measurements show directly, so it is named without a share. The
 * shape compares each ratio with people of the same gender (BodyFrameModel's z-scores), so an average
 * man is not an "inverted triangle" only because men's chests are larger than their hips.
 */
enum class BodySilhouette(val label: String, val letter: String, val summary: String, val tip: String) {
    HOURGLASS("모래시계형", "X", "어깨·가슴과 엉덩이 폭이 비슷하고 허리가 들어가 있어요.",
        "허리선을 살리는 벨트·랩 스타일이 잘 어울려요."),
    TRIANGLE("삼각형", "A", "어깨·가슴보다 엉덩이·허벅지 쪽 폭이 넓어요.",
        "상의에 밝은색·디테일을 두고 하의는 어둡고 곧게 떨어지게 입어 보세요."),
    INVERTED_TRIANGLE("역삼각형", "V", "엉덩이보다 어깨·가슴 쪽 폭이 넓어요.",
        "상의는 단순하게, 하의에 와이드·플레어로 볼륨을 더하면 균형이 맞아요."),
    RECTANGLE("직사각형", "H", "어깨·허리·엉덩이 폭이 고르게 일자로 이어져요.",
        "허리를 살짝 잡아 주거나 레이어드로 굴곡을 만들어 보세요."),
    ROUND("원형", "O", "허리 둘레가 가슴·엉덩이와 비슷하거나 더 커요.",
        "V넥과 세로로 떨어지는 긴 아우터로 시선을 길게 이어 보세요."),
}

/** The shape and the front widths (cm) the card draws it from. */
data class BodySilhouetteResult(
    val shape: BodySilhouette,
    val shoulderCm: Double,
    val chestCm: Double,
    val waistCm: Double,
    val hipCm: Double,
)

internal object BodySilhouetteModel {
    /** Waist at least this share of the larger of chest and hip reads as round (no waist to speak of). */
    const val ROUND_WAIST = 0.92
    /** Upper-against-lower lead (in z) past which the body reads as a triangle either way. */
    const val SLOPE = 0.8
    /** Waist-to-hip z under which a balanced body reads as an hourglass rather than a rectangle. */
    const val WAIST_IN = -0.4
}

/**
 * Circumferences are turned into front widths by dividing by 3 (a body is wider than deep), only for
 * drawing; the shape itself uses the ratios.
 */
fun bodySilhouetteOf(chest: Double, waist: Double, hip: Double, shoulder: Double, heightCm: Int,
                     gender: Gender): BodySilhouetteResult {
    val z = BodyFrameModel.z(gender, mapOf("chest_hip" to chest / hip, "waist_hip" to waist / hip,
        "shoulder_h" to shoulder / heightCm))
    val upper = 0.7 * z.getValue("chest_hip") + 0.3 * z.getValue("shoulder_h")
    val shape = when {
        waist >= BodySilhouetteModel.ROUND_WAIST * maxOf(chest, hip) -> BodySilhouette.ROUND
        upper > BodySilhouetteModel.SLOPE -> BodySilhouette.INVERTED_TRIANGLE
        upper < -BodySilhouetteModel.SLOPE -> BodySilhouette.TRIANGLE
        z.getValue("waist_hip") < BodySilhouetteModel.WAIST_IN -> BodySilhouette.HOURGLASS
        else -> BodySilhouette.RECTANGLE
    }
    return BodySilhouetteResult(shape, shoulder, chest / 3, waist / 3, hip / 3)
}
