/*
 * Copyright KG Soft
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.kgurgul.cpuinfo.features.temperature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kgurgul.cpuinfo.data.local.FakeUserPreferencesRepository
import com.kgurgul.cpuinfo.domain.model.TemperatureItem
import com.kgurgul.cpuinfo.domain.model.TemperatureSample
import com.kgurgul.cpuinfo.domain.model.TextResource
import com.kgurgul.cpuinfo.domain.model.asString
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.ic_battery
import com.kgurgul.cpuinfo.shared.ic_cpu_temp
import com.kgurgul.cpuinfo.shared.temp_chart
import com.kgurgul.cpuinfo.shared.temp_chart_minutes
import com.kgurgul.cpuinfo.shared.temp_chart_now
import com.kgurgul.cpuinfo.ui.theme.CpuInfoTheme
import com.kgurgul.cpuinfo.ui.theme.spacingMedium
import com.kgurgul.cpuinfo.ui.theme.spacingSmall
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

/** Line colors verified for color vision deficiency and contrast on [chartSurfaceColor]. */
private val lightLineColors = listOf(Color(0xFF1B64BE), Color(0xFFD4500F), Color(0xFF00856B))
private val darkLineColors = listOf(Color(0xFF338CED), Color(0xFFE76624), Color(0xFF00A888))

private val chartSurfaceColor
    @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh

@Composable
internal fun temperatureLineColor(colorIndex: Int): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return (if (isDark) darkLineColors else lightLineColors)[colorIndex]
}

/** Card with the temperatures history of the selected sensors. */
@Composable
internal fun TemperatureChartCard(
    chartState: TemperatureChartState,
    temperatureItems: ImmutableList<TemperatureItem>,
    temperatureFormatter: TemperatureFormatter,
    temperatureUnit: Int,
    onRangeChange: (TemperatureChartRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val data =
        remember(chartState, temperatureUnit) {
            createTemperatureChartData(chartState, temperatureUnit)
        }
    var highlightedTime by remember { mutableStateOf<Long?>(null) }
    val highlightedSample = highlightedTime?.let { time ->
        data?.samples?.minByOrNull { abs(it.timeMillis - time) }
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = chartSurfaceColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(spacingSmall),
            modifier = Modifier.padding(spacingMedium),
        ) {
            Text(
                text = stringResource(Res.string.temp_chart),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            ChartRangePicker(selectedRange = chartState.range, onRangeChange = onRangeChange)
            chartState.sensors.forEach { sensor ->
                val item = temperatureItems.firstOrNull { it.id == sensor.id }
                if (item != null) {
                    val temperature =
                        if (highlightedSample != null) highlightedSample[sensor.id]
                        else item.temperature
                    ChartLegendItem(
                        name = item.name.asString(),
                        value =
                            temperature?.let { temperatureFormatter.format(it, temperatureUnit) }
                                ?: "-",
                        color = temperatureLineColor(sensor.colorIndex),
                    )
                }
            }
            ChartPlot(
                data = data,
                description =
                    chartDescription(
                        chartState = chartState,
                        data = data,
                        temperatureItems = temperatureItems,
                        temperatureFormatter = temperatureFormatter,
                        temperatureUnit = temperatureUnit,
                    ),
                highlightedSample = highlightedSample,
                onHighlightedTimeChange = { highlightedTime = it },
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ChartTimeLabel(
                    text =
                        "-" +
                            stringResource(Res.string.temp_chart_minutes, chartState.range.minutes)
                )
                ChartTimeLabel(
                    text =
                        if (data != null && highlightedSample != null) {
                            formatElapsedTime(data.endMillis - highlightedSample.timeMillis)
                        } else {
                            stringResource(Res.string.temp_chart_now)
                        }
                )
            }
        }
    }
}

@Composable
private fun ChartRangePicker(
    selectedRange: TemperatureChartRange,
    onRangeChange: (TemperatureChartRange) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TemperatureChartRange.entries.forEachIndexed { index, range ->
            SegmentedButton(
                selected = range == selectedRange,
                onClick = { onRangeChange(range) },
                shape =
                    SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = TemperatureChartRange.entries.size,
                    ),
                icon = {},
                label = {
                    Text(
                        text = stringResource(Res.string.temp_chart_minutes, range.minutes),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

@Composable
private fun ChartLegendItem(name: String, value: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacingSmall),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Box(modifier = Modifier.size(width = 16.dp, height = 3.dp).background(color, CircleShape))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ChartTimeLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Text alternative of the plot with the range of the temperatures for every presented sensor. */
@Composable
private fun chartDescription(
    chartState: TemperatureChartState,
    data: TemperatureChartData?,
    temperatureItems: ImmutableList<TemperatureItem>,
    temperatureFormatter: TemperatureFormatter,
    temperatureUnit: Int,
): String {
    val title = stringResource(Res.string.temp_chart)
    val ranges =
        remember(chartState, data, temperatureUnit) {
            chartState.sensors.mapNotNull { sensor ->
                val temperatures = data?.samples?.mapNotNull { it[sensor.id] }.orEmpty()
                if (temperatures.isEmpty()) return@mapNotNull null
                val min = temperatureFormatter.format(temperatures.min(), temperatureUnit)
                val max = temperatureFormatter.format(temperatures.max(), temperatureUnit)
                sensor.id to "$min - $max"
            }
        }
    val sensorDescriptions = ranges.mapNotNull { (id, range) ->
        temperatureItems.firstOrNull { it.id == id }?.let { "${it.name.asString()}: $range" }
    }
    return (listOf(title) + sensorDescriptions).joinToString(separator = ", ")
}

@Composable
private fun ChartPlot(
    data: TemperatureChartData?,
    description: String,
    highlightedSample: TemperatureSample?,
    onHighlightedTimeChange: (Long?) -> Unit,
) {
    if (data == null) {
        Spacer(modifier = Modifier.fillMaxWidth().height(plotHeight))
        return
    }
    val currentData by rememberUpdatedState(data)
    val textMeasurer = rememberTextMeasurer()
    val tickStyle =
        MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val tickLabels =
        remember(data.ticks, tickStyle, textMeasurer) {
            data.ticks.map { textMeasurer.measure("${it.roundToInt()}\u00B0", tickStyle) }
        }
    val labelsWidth = tickLabels.maxOf { it.size.width }
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val crosshairColor = MaterialTheme.colorScheme.outline
    val surfaceColor = chartSurfaceColor
    val lineColors = data.lines.map { temperatureLineColor(it.colorIndex) }
    Spacer(
        modifier =
            Modifier.fillMaxWidth()
                .height(plotHeight)
                .semantics { contentDescription = description }
                .pointerInput(labelsWidth) {
                    val plotStart = labelsWidth + spacingSmall.toPx()
                    awaitPointerEventScope {
                        while (true) {
                            // Final pass is used to not highlight values when the list is scrolled
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            val change = event.changes.first()
                            val isHighlighted =
                                event.type != PointerEventType.Exit &&
                                    !change.isConsumed &&
                                    (change.pressed || change.type == PointerType.Mouse)
                            if (isHighlighted) {
                                val fraction =
                                    (change.position.x - plotStart) / (size.width - plotStart)
                                val timeRange = currentData.endMillis - currentData.startMillis
                                val offset = timeRange * fraction.coerceIn(0f, 1f).toDouble()
                                onHighlightedTimeChange(currentData.startMillis + offset.toLong())
                            } else {
                                onHighlightedTimeChange(null)
                            }
                        }
                    }
                }
                .drawWithCache {
                    val labelHeight = tickLabels.maxOf { it.size.height }
                    val plotStart = labelsWidth + spacingSmall.toPx()
                    val plotTop = labelHeight / 2f
                    val plotSize = Size(size.width - plotStart, size.height - labelHeight)
                    val minTemperature = data.ticks.first()
                    val temperatureRange = data.ticks.last() - minTemperature
                    val timeRange = (data.endMillis - data.startMillis).toFloat()

                    fun x(timeMillis: Long) =
                        plotStart + (timeMillis - data.startMillis) / timeRange * plotSize.width

                    fun y(temperature: Float) =
                        plotTop +
                            (1 - (temperature - minTemperature) / temperatureRange) *
                                plotSize.height

                    val paths =
                        data.lines.map { line ->
                            Path().apply {
                                line.segments.forEach { segment ->
                                    segment.forEachIndexed { index, point ->
                                        val pointX = x(point.timeMillis)
                                        val pointY = y(point.temperature)
                                        if (index == 0) moveTo(pointX, pointY)
                                        else lineTo(pointX, pointY)
                                    }
                                }
                            }
                        }
                    val lineStroke =
                        Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val markerRadius = 4.dp.toPx()
                    val markerRingRadius = markerRadius + 2.dp.toPx()

                    onDrawBehind {
                        data.ticks.forEachIndexed { index, tick ->
                            val label = tickLabels[index]
                            val tickY = y(tick)
                            drawLine(
                                color = gridColor,
                                start = Offset(plotStart, tickY),
                                end = Offset(size.width, tickY),
                                strokeWidth = 1.dp.toPx(),
                            )
                            drawText(
                                textLayoutResult = label,
                                topLeft =
                                    Offset(
                                        x = (labelsWidth - label.size.width).toFloat(),
                                        y = tickY - label.size.height / 2f,
                                    ),
                            )
                        }
                        if (highlightedSample != null) {
                            val crosshairX = x(highlightedSample.timeMillis)
                            drawLine(
                                color = crosshairColor,
                                start = Offset(crosshairX, plotTop),
                                end = Offset(crosshairX, plotTop + plotSize.height),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                        paths.forEachIndexed { index, path ->
                            drawPath(path = path, color = lineColors[index], style = lineStroke)
                        }
                        // Mark the highlighted or the latest value of every line
                        val markerTime = highlightedSample?.timeMillis ?: data.endMillis
                        data.lines.forEachIndexed { index, line ->
                            val point =
                                line.segments.firstNotNullOfOrNull { segment ->
                                    segment.firstOrNull { it.timeMillis == markerTime }
                                }
                            if (point != null) {
                                val center = Offset(x(point.timeMillis), y(point.temperature))
                                drawCircle(surfaceColor, markerRingRadius, center)
                                drawCircle(lineColors[index], markerRadius, center)
                            }
                        }
                    }
                }
    )
}

/** Formats time before the latest sample, e.g. "-2:05". */
internal fun formatElapsedTime(millis: Long): String {
    val seconds = millis / 1000
    return "-${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

private val plotHeight = 160.dp

@Preview
@Composable
fun TemperatureChartCardPreview() {
    val items =
        persistentListOf(
            TemperatureItem(
                id = 0,
                icon = Res.drawable.ic_cpu_temp,
                name = TextResource.Text("CPU"),
                temperature = 48f,
            ),
            TemperatureItem(
                id = 1,
                icon = Res.drawable.ic_battery,
                name = TextResource.Text("Battery"),
                temperature = 33f,
            ),
        )
    CpuInfoTheme {
        TemperatureChartCard(
            chartState =
                TemperatureChartState(
                    sensors =
                        persistentListOf(
                            TemperatureChartSensor(id = 0, colorIndex = 0),
                            TemperatureChartSensor(id = 1, colorIndex = 1),
                        ),
                    samples =
                        List(80) { index ->
                                TemperatureSample(
                                    timeMillis = index * 3_000L,
                                    items =
                                        listOf(
                                            items[0].copy(temperature = 42f + index % 7),
                                            items[1].copy(temperature = 30f + index / 25),
                                        ),
                                )
                            }
                            .toImmutableList(),
                ),
            temperatureItems = items,
            temperatureFormatter = TemperatureFormatter(FakeUserPreferencesRepository()),
            temperatureUnit = TemperatureFormatter.CELSIUS,
            onRangeChange = {},
        )
    }
}
