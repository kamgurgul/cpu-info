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

import com.kgurgul.cpuinfo.data.TestData
import com.kgurgul.cpuinfo.domain.model.TemperatureSample
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

class TemperatureChartStateTest {

    @Test
    fun keepsColorsOfTheOtherSensors() {
        val sensors = listOf(sensor(1, 0), sensor(2, 1), sensor(3, 2))

        val withoutFirst = sensors.toggle(1)

        assertEquals(listOf(sensor(2, 1), sensor(3, 2)), withoutFirst.toList())
        assertEquals(listOf(sensor(2, 1), sensor(3, 2), sensor(4, 0)), withoutFirst.toggle(4))
    }

    @Test
    fun replacesTheOldestSensorWhenChartIsFull() {
        val sensors = listOf(sensor(1, 0), sensor(2, 1), sensor(3, 2))

        assertEquals(listOf(sensor(2, 1), sensor(3, 2), sensor(4, 0)), sensors.toggle(4))
    }

    @Test
    fun keepsTheLastSensor() {
        assertEquals(listOf(sensor(1, 0)), listOf(sensor(1, 0)).toggle(1))
    }

    @Test
    fun returnsNoDataWithoutSamples() {
        assertNull(createTemperatureChartData(TemperatureChartState(), CELSIUS))
    }

    @Test
    fun limitsSamplesToTheSelectedRange() {
        val data =
            assertNotNull(
                createTemperatureChartData(
                    chartState(0L to 20f, 60_000L to 30f, 63_000L to 31f, 120_000L to 40f),
                    CELSIUS,
                )
            )

        assertEquals(60_000L, data.startMillis)
        assertEquals(120_000L, data.endMillis)
        assertEquals(listOf(60_000L, 63_000L, 120_000L), data.samples.map { it.timeMillis })
    }

    @Test
    fun splitsLineWhenSamplesWereNotCollected() {
        val data =
            assertNotNull(
                createTemperatureChartData(
                    chartState(0L to 30f, 3_000L to 30f, 40_000L to 35f, 43_000L to 35f),
                    CELSIUS,
                )
            )

        val segments = data.lines.single().segments
        assertEquals(
            listOf(listOf(0L, 3_000L), listOf(40_000L, 43_000L)),
            segments.map { segment -> segment.map { it.timeMillis } },
        )
    }

    @Test
    fun convertsTemperaturesToTheSelectedUnit() {
        val data =
            assertNotNull(
                createTemperatureChartData(
                    chartState(0L to 30f),
                    TemperatureFormatter.FAHRENHEIT,
                )
            )

        assertEquals(86f, data.lines.single().segments.single().single().temperature)
    }

    @Test
    fun createsRoundTicksForTheWholeRange() {
        assertEquals(listOf(28f, 29f, 30f, 31f, 32f), createTicks(min = 30f, max = 30f))
        assertEquals(listOf(30f, 35f, 40f, 45f), createTicks(min = 31f, max = 44f))
        assertEquals(listOf(-10f, 0f, 10f, 20f, 30f), createTicks(min = -5f, max = 21f))
    }

    @Test
    fun formatsElapsedTime() {
        assertEquals("-0:00", formatElapsedTime(0))
        assertEquals("-2:05", formatElapsedTime(125_000))
        assertEquals("-60:00", formatElapsedTime(3_600_000))
    }

    private fun sensor(id: Int, colorIndex: Int) = TemperatureChartSensor(id, colorIndex)

    private fun chartState(vararg temperatures: Pair<Long, Float>): TemperatureChartState {
        val item = TestData.temperatureData.first()
        return TemperatureChartState(
            range = TemperatureChartRange.ONE_MINUTE,
            sensors = persistentListOf(sensor(item.id, 0)),
            samples =
                temperatures
                    .map { (time, temperature) ->
                        TemperatureSample(time, listOf(item.copy(temperature = temperature)))
                    }
                    .toImmutableList(),
        )
    }

    private companion object {
        const val CELSIUS = TemperatureFormatter.CELSIUS
    }
}
