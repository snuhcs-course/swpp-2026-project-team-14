// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-02, reviewed by Dongkun Moon
package com.swpp.stylemate.data

import kotlin.math.exp

/**
 * 골격 타입 (straight / wave / natural), as far as measurements can tell (issue #139).
 *
 * A stylist reads the frame from bone, flesh and how the body carries volume. Measurements only see the
 * last of these, so the type here is a tendency from proportions, always shown as a reference:
 * - straight: volume in the upper body and a less defined waist, small joints for the arm's size;
 * - wave: volume in the lower body, a defined waist, narrow shoulders and slim joints;
 * - natural: a large frame — wide shoulders, thick wrists for the arm, long legs.
 *
 * Each ratio is compared with people of the same gender (z-score). Means are from our synthetic bodies,
 * so they match how the app measures; spreads are the wider of those and BodyM's real people
 * (docs/body-analysis/09-body-frame.md).
 */
enum class BodyFrame(
    val label: String,
    val summary: String,
    val traits: List<String>,
    val tips: List<String>,
) {
    STRAIGHT(
        "스트레이트",
        "상체에 입체감이 있고 탄탄해 보이는 타입이에요.",
        listOf("상체 볼륨이 또렷해요", "허리선이 높은 편이에요", "팔에 비해 관절이 작아요"),
        listOf("정핏 셔츠·테일러드 재킷처럼 직선이 살아 있는 옷", "V넥·깊은 U넥으로 목선을 시원하게",
            "면·울·하이게이지 니트처럼 탄탄한 소재", "프릴이나 큰 오버핏은 부해 보일 수 있어요"),
    ),
    WAVE(
        "웨이브",
        "곡선이 부드럽고 하체 쪽에 볼륨이 있는 타입이에요.",
        listOf("허리가 잘록해요", "엉덩이·허벅지 쪽에 볼륨이 있어요", "어깨와 관절이 가는 편이에요"),
        listOf("짧은 기장·하이웨이스트로 무게 중심을 위로", "부드러운 니트·시폰·트위드",
            "페플럼·플레어처럼 곡선이 있는 디테일", "두꺼운 소재의 큰 오버핏은 몸이 묻혀 보일 수 있어요"),
    ),
    NATURAL(
        "내추럴",
        "뼈대가 또렷하고 프레임이 큰 타입이에요.",
        listOf("어깨가 넓고 각이 있어요", "팔에 비해 손목이 굵어요", "다리가 긴 편이에요"),
        listOf("오버핏·드롭숄더처럼 여유 있는 실루엣", "린넨·데님·코듀로이처럼 질감 있는 소재",
            "롱 기장과 레이어드", "몸에 붙는 얇은 옷은 골격이 강조될 수 있어요"),
    ),
}

/**
 * The most likely type, how sure the measurements are of each, a close second when it is a mix, and the
 * 실루엣 체형 from the same measurements.
 */
data class BodyFrameResult(val frame: BodyFrame, val shares: Map<BodyFrame, Double>, val second: BodyFrame?,
                           val silhouette: BodySilhouetteResult? = null) {
    val title: String get() = if (second == null) frame.label else "${frame.label} · ${second.label}"
}

internal object BodyFrameModel {
    /** Ratio → (mean, spread) for women and men. */
    private val FEMALE = mapOf(
        "chest_hip" to (0.8923 to 0.0544), "waist_hip" to (0.6904 to 0.0541), "shoulder_h" to (0.2340 to 0.0130),
        "wrist_h" to (0.0947 to 0.0078), "wrist_bicep" to (0.5796 to 0.0538), "thigh_hip" to (0.5420 to 0.0237),
        "inseam_h" to (0.4504 to 0.0200),
    )
    private val MALE = mapOf(
        "chest_hip" to (1.0227 to 0.0430), "waist_hip" to (0.8358 to 0.0568), "shoulder_h" to (0.2651 to 0.0186),
        "wrist_h" to (0.0885 to 0.0076), "wrist_bicep" to (0.5068 to 0.0396), "thigh_hip" to (0.5531 to 0.0220),
        "inseam_h" to (0.4701 to 0.0200),
    )
    /** How each ratio (in z) pushes towards each type. */
    val WEIGHTS = mapOf(
        BodyFrame.STRAIGHT to mapOf("chest_hip" to 1.0, "waist_hip" to 0.5, "wrist_bicep" to -0.7, "wrist_h" to -0.4),
        BodyFrame.WAVE to mapOf("chest_hip" to -1.0, "waist_hip" to -0.8, "thigh_hip" to 0.5, "shoulder_h" to -0.5,
            "wrist_h" to -0.4),
        BodyFrame.NATURAL to mapOf("shoulder_h" to 1.0, "wrist_h" to 0.8, "wrist_bicep" to 0.7, "inseam_h" to 0.3),
    )
    /**
     * Scores are divided by this before the shares are taken, so they read as tendencies: on our synthetic
     * bodies the leading type then has a median share of 52 % (90th percentile 76 %), not 67 % / 95 %.
     */
    const val TEMPERATURE = 2.0
    /** Under this lead over the second type, both are named ("웨이브 · 스트레이트"); about a third of bodies. */
    const val MIXED_MARGIN = 0.12

    fun z(gender: Gender, ratios: Map<String, Double>): Map<String, Double> = ratios.mapValues { (key, value) ->
        val zs = when (gender) {
            Gender.FEMALE -> listOf(FEMALE)
            Gender.MALE -> listOf(MALE)
            Gender.UNSPECIFIED -> listOf(FEMALE, MALE)
        }.map { table -> table.getValue(key).let { (mean, sd) -> (value - mean) / sd } }
        zs.average()
    }
}

/** Needed: chest, waist, hip, shoulder width and wrist. Bicep, thigh and inseam add to it when present. */
private val FRAME_INPUTS = listOf(MeasurementType.CHEST, MeasurementType.WAIST, MeasurementType.HIP,
    MeasurementType.SHOULDER_WIDTH, MeasurementType.WRIST, MeasurementType.BICEP, MeasurementType.THIGH,
    MeasurementType.INSEAM)

/**
 * The frame type, or null when a needed measurement is missing or loose clothing distorted it (and the
 * user did not type it in), as for the other insights.
 */
fun bodyFrameOf(measurements: List<BodyMeasurement>, heightCm: Int, gender: Gender,
                clothing: DetectedClothing = DetectedClothing()): BodyFrameResult? {
    val values = FRAME_INPUTS.mapNotNull { type ->
        measurements.firstOrNull { it.type == type }
            ?.takeIf { !clothing.affects(type) || it.editedByUser }
            ?.let { type to it.valueCm }
    }.toMap()
    val chest = values[MeasurementType.CHEST] ?: return null
    val waist = values[MeasurementType.WAIST] ?: return null
    val hip = values[MeasurementType.HIP] ?: return null
    val shoulder = values[MeasurementType.SHOULDER_WIDTH] ?: return null
    val wrist = values[MeasurementType.WRIST] ?: return null
    val height = heightCm.toDouble()
    val ratios = buildMap {
        put("chest_hip", chest / hip); put("waist_hip", waist / hip); put("shoulder_h", shoulder / height)
        put("wrist_h", wrist / height)
        values[MeasurementType.BICEP]?.let { put("wrist_bicep", wrist / it) }
        values[MeasurementType.THIGH]?.let { put("thigh_hip", it / hip) }
        values[MeasurementType.INSEAM]?.let { put("inseam_h", it / height) }
    }
    val z = BodyFrameModel.z(gender, ratios)
    val scores = BodyFrameModel.WEIGHTS.mapValues { (_, weights) ->
        weights.entries.sumOf { (key, weight) -> weight * (z[key] ?: 0.0) }
    }
    val total = scores.values.sumOf { exp(it / BodyFrameModel.TEMPERATURE) }
    val shares = scores.mapValues { exp(it.value / BodyFrameModel.TEMPERATURE) / total }
    val ranked = shares.entries.sortedByDescending { it.value }
    val second = ranked[1].key.takeIf { ranked[0].value - ranked[1].value < BodyFrameModel.MIXED_MARGIN }
    return BodyFrameResult(ranked[0].key, shares, second, bodySilhouetteOf(chest, waist, hip, shoulder, heightCm, gender))
}

fun bodyFrameOf(profile: BodyProfile): BodyFrameResult? =
    bodyFrameOf(profile.measurements, profile.input.heightCm, profile.input.gender, profile.clothing)
