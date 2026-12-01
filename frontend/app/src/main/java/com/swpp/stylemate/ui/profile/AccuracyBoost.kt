// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
package com.swpp.stylemate.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swpp.stylemate.data.BodyMeasurement
import com.swpp.stylemate.data.Confidence
import com.swpp.stylemate.data.DetectedClothing
import com.swpp.stylemate.data.MeasurementType

/**
 * How a tape measure cuts the error the most (issue #131). Chest, waist and hip decide fit and the body
 * shape; a photo is off by about 1 cm in fitted clothes but by several when clothing hides the body,
 * while a tape measure is within about 1 cm. Each line says where to measure.
 */
internal val TAPE_GUIDES = linkedMapOf(
    MeasurementType.CHEST to "겨드랑이 바로 아래, 가슴의 가장 높은 곳을 바닥과 수평으로 한 바퀴",
    MeasurementType.WAIST to "배꼽 위 가장 잘록한 곳을, 숨을 편하게 내쉰 상태로",
    MeasurementType.HIP to "엉덩이의 가장 튀어나온 곳을 바닥과 수평으로",
)

/** Shown while at least one of chest, waist and hip is still the photo's estimate. */
internal fun needsAccuracyBoost(measurements: List<BodyMeasurement>): Boolean =
    TAPE_GUIDES.keys.any { type -> measurements.firstOrNull { it.type == type }?.editedByUser == false }

/**
 * "정확도를 더 높이려면" on the result screen: a retake in fitted clothes when the photos showed loose
 * clothing or values had to be estimated, then the three tape-measure lines with an input button each.
 */
@Composable
fun AccuracyBoostSection(
    measurements: List<BodyMeasurement>,
    clothing: DetectedClothing,
    estimated: Boolean,
    onRetake: () -> Unit,
    onMeasure: (BodyMeasurement) -> Unit,
) {
    if (!needsAccuracyBoost(measurements)) return
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp).testTag("accuracy-boost")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("정확도를 더 높이려면", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (clothing.topLoose || clothing.bottomLoose || estimated) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("몸에 붙는 옷으로 다시 찍기", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("헐렁한 옷은 둘레를 크게 만들어요. 레깅스·반팔 티처럼 붙는 옷이면 오차가 1cm 안팎으로 줄어요.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onRetake, shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.padding(start = 8.dp).heightIn(min = 48.dp)) { Text("다시 찍기") }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("줄자로 재서 입력하기", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("핏을 가장 크게 좌우하는 세 곳이에요. 입력한 값은 추정값 대신 그대로 쓰여요.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TAPE_GUIDES.forEach { (type, guide) ->
                val measurement = measurements.firstOrNull { it.type == type } ?: return@forEach
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${type.label} ${formatCm(measurement.valueCm)}", style = MaterialTheme.typography.bodyMedium)
                            if (measurement.editedByUser) {
                                Icon(Icons.Filled.Check, contentDescription = "직접 입력함",
                                    modifier = Modifier.padding(start = 4.dp).size(16.dp))
                            } else if (measurement.confidence == Confidence.LOW) {
                                Text("  추정", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(guide, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onMeasure(measurement) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (measurement.editedByUser) "고치기" else "입력")
                    }
                }
            }
        }
    }
}
