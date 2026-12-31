package dev.frakw.ftmsbridge.metrics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Fills the height it is given. The limits stand to the left, so charts below each other share one time axis. */
@Composable
internal fun MetricChart(
    series: MetricSeries,
    startedAtMillis: Long,
    endedAtMillis: Long,
    minimum: Double,
    lineColor: Color,
    speak: (Double) -> String,
    modifier: Modifier = Modifier,
    showEndTime: Boolean = true,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val durationMillis = (endedAtMillis - startedAtMillis).coerceAtLeast(1L)
    val maximum = ceil(series.maximum).coerceAtLeast(minimum + 1)
    val description = chartDescription(series, startedAtMillis, startedAtMillis + durationMillis, speak)
    val labelWidth = 28.dp * LocalDensity.current.fontScale
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.width(labelWidth).fillMaxHeight().padding(end = 6.dp), Arrangement.SpaceBetween, Alignment.End) {
                Text(maximum.roundToInt().toString(), style = MaterialTheme.typography.labelSmall)
                Text(minimum.roundToInt().toString(), style = MaterialTheme.typography.labelSmall)
            }
            Canvas(Modifier.weight(1f).fillMaxHeight()) {
                drawSeries(series.points, startedAtMillis, durationMillis, minimum, maximum, lineColor, gridColor)
            }
        }
        if (showEndTime) {
            Text(
                formatElapsed(durationMillis),
                modifier = Modifier.align(Alignment.End).testTag(METRIC_CHART_END_TIME_TAG),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

/** Draws the line between a grid line for [minimum] at the bottom and one for [maximum] at the top. */
internal fun DrawScope.drawSeries(
    points: List<MetricPoint>,
    startedAtMillis: Long,
    durationMillis: Long,
    minimum: Double,
    maximum: Double,
    lineColor: Color,
    gridColor: Color,
) {
    drawLine(gridColor, Offset.Zero, Offset(size.width, 0f))
    drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height))
    fun offset(point: MetricPoint) = Offset(
        ((point.timestampMillis - startedAtMillis).toDouble() / durationMillis).coerceIn(0.0, 1.0).toFloat() * size.width,
        size.height - ((point.value - minimum) / (maximum - minimum)).coerceIn(0.0, 1.0).toFloat() * size.height,
    )
    if (points.size == 1) {
        drawCircle(lineColor, 3.dp.toPx(), offset(points.single()))
    } else if (points.isNotEmpty()) {
        val path = Path()
        points.forEachIndexed { index, point ->
            val position = offset(point)
            if (index == 0) path.moveTo(position.x, position.y) else path.lineTo(position.x, position.y)
        }
        drawPath(path, lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Tells the course of the line in three steps, for people who cannot see it. */
@Composable
internal fun chartDescription(series: MetricSeries, startMillis: Long, endMillis: Long, speak: (Double) -> String): String {
    val duration = rememberSpokenUnits().duration((endMillis - startMillis) / 1_000)
    val (first, middle, last) = series.thirds(startMillis, endMillis)?.map(speak) ?: return stringResource(R.string.chart_description_short, duration)
    return stringResource(R.string.chart_description, duration, first, middle, last)
}

/** The average of each third of the time span, or null if one of them has no data. */
internal fun MetricSeries.thirds(startMillis: Long, endMillis: Long): List<Double>? {
    val third = (endMillis - startMillis) / 3.0
    if (third <= 0) return null
    val parts = points.groupBy { ((it.timestampMillis - startMillis) / third).toInt().coerceIn(0, 2) }
    return (0..2).map { part -> parts[part]?.map(MetricPoint::value)?.average() ?: return null }
}

internal const val METRIC_CHART_END_TIME_TAG = "metric_chart_end_time"
