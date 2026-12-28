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

import com.kgurgul.cpuinfo.domain.model.TemperatureSample
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

enum class TemperatureChartRange(val minutes: Int) {
    ONE_MINUTE(1),
    FIVE_MINUTES(5),
    FIFTEEN_MINUTES(15),
    ONE_HOUR(60);

    val millis: Long
        get() = minutes * 60_000L
}

/**
 * Sensor presented on the chart. [colorIndex] is assigned once, so the line keeps its color when
 * other sensors are added or removed.
 */
data class TemperatureChartSensor(val id: Int, val colorIndex: Int)

data class TemperatureChartState(
    val range: TemperatureChartRange = TemperatureChartRange.FIVE_MINUTES,
    val sensors: ImmutableList<TemperatureChartSensor> = persistentListOf(),
    val samples: ImmutableList<TemperatureSample> = persistentListOf(),
)

internal const val MAX_CHART_SENSORS = 3

/**
 * Adds or removes the sensor. The oldest one is replaced when the chart is full and the last one is
 * never removed, so there is always something to present.
 */
internal fun List<TemperatureChartSensor>.toggle(id: Int): ImmutableList<TemperatureChartSensor> {
    val isSelected = any { it.id == id }
    return when {
        isSelected && size == 1 -> this
        isSelected -> filterNot { it.id == id }
        size >= MAX_CHART_SENSORS -> drop(1) + TemperatureChartSensor(id, first().colorIndex)
        else -> {
            val freeColorIndex =
                (0 until MAX_CHART_SENSORS).first { i -> none { it.colorIndex == i } }
            this + TemperatureChartSensor(id, freeColorIndex)
        }
    }.toImmutableList()
}

/** Data prepared for drawing. All temperatures are already converted to the selected unit. */
internal class TemperatureChartData(
    val startMillis: Long,
    val endMillis: Long,
    val ticks: List<Float>,
    val samples: List<TemperatureSample>,
    val lines: List<Line>,
) {

    /** [segments] are separated by the periods in which temperatures weren't collected. */
    class Line(val colorIndex: Int, val segments: List<List<Point>>)

    class Point(val timeMillis: Long, val temperature: Float)
}

internal fun createTemperatureChartData(
    state: TemperatureChartState,
    temperatureUnit: Int,
): TemperatureChartData? {
    val endMillis = state.samples.lastOrNull()?.timeMillis ?: return null
    val startMillis = endMillis - state.range.millis
    val samples = state.samples.filter { it.timeMillis >= startMillis }
    val lines =
        state.sensors.map { sensor ->
            val segments = mutableListOf<MutableList<TemperatureChartData.Point>>()
            samples.forEach { sample ->
                val temperature = sample[sensor.id] ?: return@forEach
                val point =
                    TemperatureChartData.Point(
                        timeMillis = sample.timeMillis,
                        temperature = TemperatureFormatter.convert(temperature, temperatureUnit),
                    )
                val previousTime = segments.lastOrNull()?.last()?.timeMillis
                if (previousTime == null || point.timeMillis - previousTime > MAX_SAMPLES_GAP) {
                    segments.add(mutableListOf(point))
                } else {
                    segments.last().add(point)
                }
            }
            TemperatureChartData.Line(colorIndex = sensor.colorIndex, segments = segments)
        }
    val temperatures = lines.flatMap { line -> line.segments.flatten().map { it.temperature } }
    if (temperatures.isEmpty()) return null
    return TemperatureChartData(
        startMillis = startMillis,
        endMillis = endMillis,
        ticks = createTicks(min = temperatures.min(), max = temperatures.max()),
        samples = samples,
        lines = lines,
    )
}

/**
 * Returns 3-5 round values which cover the whole range. The range is never too narrow, otherwise
 * insignificant changes would look like the big ones.
 */
internal fun createTicks(min: Float, max: Float): List<Float> {
    val padding = ((MIN_TICKS_RANGE - (max - min)) / 2).coerceAtLeast(0f)
    val step = TICK_STEPS.first { step ->
        ceil((max + padding) / step) - floor((min - padding) / step) <= MAX_TICK_INTERVALS ||
            step == TICK_STEPS.last()
    }
    val first = floor((min - padding) / step).toInt()
    val last = ceil((max + padding) / step).toInt()
    return (first..last).map { it * step }
}

/** Sensors are read every 3 seconds, longer gaps mean that the screen wasn't visible. */
private const val MAX_SAMPLES_GAP = 15_000L
private const val MIN_TICKS_RANGE = 4f
private const val MAX_TICK_INTERVALS = 4
private val TICK_STEPS = listOf(1f, 2f, 5f, 10f, 20f, 50f, 100f)
