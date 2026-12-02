// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-02, reviewed by Dongkun Moon
package com.swpp.stylemate.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.swpp.stylemate.data.BodyFrame
import com.swpp.stylemate.data.BodyFrameResult
import com.swpp.stylemate.data.BodySilhouette
import com.swpp.stylemate.data.BodySilhouetteResult
import com.swpp.stylemate.ui.components.SectionTitle
import com.swpp.stylemate.ui.theme.StyleMateTheme
import kotlin.math.roundToInt

/**
 * 골격 타입 card (issue #139): the type in large type, how the measurements split between the three
 * types as one bar, what points to it, and what to wear. It always says it is a tendency from
 * measurements, not a stylist's diagnosis.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyFrameSection(result: BodyFrameResult?) {
    if (result == null) return
    SectionTitle("골격 타입", "치수로 본 경향")
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(result.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(if (result.second == null) result.frame.summary
                    else "${withAnd(result.frame.label)} ${result.second.label}의 특징이 함께 보여요. ${result.frame.summary}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ShareBar(result)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                result.frame.traits.forEach { trait ->
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Text(trait, Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            result.silhouette?.let { SilhouetteRow(it) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("이렇게 입으면 잘 어울려요", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                result.frame.tips.forEachIndexed { index, tip ->
                    val caution = index == result.frame.tips.lastIndex
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.padding(top = 7.dp).size(5.dp).clip(CircleShape).background(
                            if (caution) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface))
                        Text(tip, style = MaterialTheme.typography.bodyMedium,
                            color = if (caution) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Text("골격 타입은 원래 뼈와 살의 질감까지 보고 판단해요. 여기서는 치수 비율로 본 경향이라 참고로만 봐 주세요.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Spacer(Modifier.height(8.dp))
}

/** One bar split by share, the leading type in ink and the others in two greys, with a legend below. */
@Composable
private fun ShareBar(result: BodyFrameResult) {
    val ranked = result.shares.entries.sortedByDescending { it.value }
    val colors = listOf(MaterialTheme.colorScheme.onSurface, Color(0xFF9E9E9E), Color(0xFFDADADA))
    val description = ranked.joinToString(", ") { "${it.key.label} ${percent(it.value)}%" }
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))) {
            ranked.forEachIndexed { index, (_, share) ->
                Box(Modifier.weight(share.toFloat().coerceAtLeast(.02f)).fillMaxHeight().background(colors[index]))
                if (index < ranked.lastIndex) Spacer(Modifier.width(2.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            BodyFrame.entries.forEach { frame ->
                val index = ranked.indexOfFirst { it.key == frame }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(colors[index]))
                    Text("${frame.label} ${percent(result.shares.getValue(frame))}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (frame == result.frame) FontWeight.Bold else FontWeight.Normal,
                        color = if (frame == result.frame) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** 실루엣 체형: the user's own front outline next to the shape's name, what it means and one tip. */
@Composable
private fun SilhouetteRow(silhouette: BodySilhouetteResult) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f),
        modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            SilhouetteFigure(silhouette, Modifier.size(width = 52.dp, height = 84.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("실루엣", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${silhouette.shape.label} (${silhouette.shape.letter}자형)",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(silhouette.shape.summary, style = MaterialTheme.typography.bodySmall)
                Text(silhouette.shape.tip, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Shoulder, chest, waist and hip widths joined into one outline, scaled so the widest fills the box. It is
 * drawn from the user's numbers, so two hourglasses do not look the same.
 */
@Composable
private fun SilhouetteFigure(silhouette: BodySilhouetteResult, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.semantics { contentDescription = "${silhouette.shape.label} 실루엣" }) {
        val widest = maxOf(silhouette.shoulderCm, silhouette.chestCm, silhouette.waistCm, silhouette.hipCm)
        fun half(cm: Double) = (size.width / 2) * (cm / widest).toFloat()
        val cx = size.width / 2
        // shoulder, chest, waist, hip, then the thighs narrowing towards the hem of the box
        val rows = listOf(0.20f to half(silhouette.shoulderCm), 0.34f to half(silhouette.chestCm),
            0.54f to half(silhouette.waistCm), 0.74f to half(silhouette.hipCm), 1f to half(silhouette.hipCm) * .72f)
            .map { (y, w) -> y * size.height to w }
        // Each side is a smooth curve through the measured widths (Catmull-Rom), so the outline keeps its
        // real proportions; the shoulder line and the hem stay straight.
        val left = rows.map { (y, w) -> Offset(cx - w, y) }
        val right = rows.map { (y, w) -> Offset(cx + w, y) }.reversed()
        fun Path.through(points: List<Offset>) {
            for (i in 0 until points.lastIndex) {
                val before = points[maxOf(i - 1, 0)]
                val from = points[i]
                val to = points[i + 1]
                val after = points[minOf(i + 2, points.lastIndex)]
                cubicTo(from.x + (to.x - before.x) / 6, from.y + (to.y - before.y) / 6,
                    to.x - (after.x - from.x) / 6, to.y - (after.y - from.y) / 6, to.x, to.y)
            }
        }
        val outline = Path().apply {
            moveTo(left.first().x, left.first().y)
            through(left)
            lineTo(right.first().x, right.first().y)
            through(right)
            close()
        }
        drawPath(outline, ink.copy(alpha = .10f))
        drawPath(outline, ink, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(ink, radius = size.height * .07f, center = Offset(cx, size.height * .09f),
            style = Stroke(width = 1.5.dp.toPx()))
    }
}

private fun percent(share: Double): Int = (share * 100).roundToInt()

/** "웨이브와", "내추럴과": the particle follows whether the last syllable ends in a consonant. */
internal fun withAnd(word: String): String {
    val last = word.lastOrNull() ?: return word
    val batchim = last in '가'..'힣' && (last - '가') % 28 != 0
    return word + if (batchim) "과" else "와"
}

@Preview(showBackground = true)
@Composable
private fun BodyFramePreview() {
    StyleMateTheme {
        Column(Modifier.padding(20.dp)) {
            BodyFrameSection(BodyFrameResult(BodyFrame.WAVE,
                mapOf(BodyFrame.WAVE to .58, BodyFrame.STRAIGHT to .27, BodyFrame.NATURAL to .15), null,
                BodySilhouetteResult(BodySilhouette.HOURGLASS, 37.0, 29.0, 21.0, 32.0)))
        }
    }
}
