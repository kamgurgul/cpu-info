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
package com.kgurgul.cpuinfo.domain.observable

import app.cash.turbine.test
import com.kgurgul.cpuinfo.data.provider.FakeTemperatureProvider
import com.kgurgul.cpuinfo.domain.model.TemperatureItem
import com.kgurgul.cpuinfo.domain.model.TemperatureSample
import com.kgurgul.cpuinfo.domain.model.TextResource
import com.kgurgul.cpuinfo.domain.observe
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.battery
import com.kgurgul.cpuinfo.shared.cpu
import com.kgurgul.cpuinfo.shared.ic_battery
import com.kgurgul.cpuinfo.shared.ic_cpu_temp
import com.kgurgul.cpuinfo.utils.CoroutineTestSuit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest

class TemperatureDataObservableTest {

    private val coroutineTestRule = CoroutineTestSuit()

    private val batteryItem =
        TemperatureItem(
            id = -1,
            icon = Res.drawable.ic_battery,
            name = TextResource.Resource(Res.string.battery),
            temperature = 30f,
        )

    private val cpuItem =
        TemperatureItem(
            id = -2,
            icon = Res.drawable.ic_cpu_temp,
            name = TextResource.Resource(Res.string.cpu),
            temperature = 40f,
        )

    private val fakeTemperatureProvider =
        FakeTemperatureProvider(sensorsFlow = flowOf(batteryItem, cpuItem))

    private val interactor =
        TemperatureDataObservable(
            dispatchersProvider = coroutineTestRule.testDispatcherProvider,
            temperatureProvider = fakeTemperatureProvider,
        )

    @BeforeTest
    fun setup() {
        coroutineTestRule.onStart()
    }

    @AfterTest
    fun tearDown() {
        coroutineTestRule.onFinished()
    }

    @Test
    fun getTemperatureDataObservable() = runTest {
        val expectedData = listOf(cpuItem, batteryItem)

        interactor.observe().test {
            assertEquals(TemperatureResult(isLoading = true, items = emptyList()), awaitItem())
            val firstResult = awaitItem()
            assertEquals(false, firstResult.isLoading)
            assertEquals(listOf(batteryItem), firstResult.items)
            assertEquals(expectedData, awaitItem().items)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun samplesAllSensorsTogether() = runTest {
        val history =
            collectHistory(
                0L to batteryItem,
                10L to cpuItem,
                3_000L to batteryItem.copy(temperature = 31f),
                3_010L to cpuItem.copy(temperature = 41f),
            )

        assertEquals(listOf(0L, 3_000L), history.map { it.timeMillis })
        assertEquals(30f, history[0][batteryItem.id])
        assertNull(history[0][cpuItem.id])
        assertEquals(31f, history[1][batteryItem.id])
        assertEquals(40f, history[1][cpuItem.id])
    }

    @Test
    fun skipsSensorsWithoutTemperature() = runTest {
        val history = collectHistory(0L to batteryItem.copy(temperature = Float.NaN))

        assertEquals(emptyList(), history)
    }

    @Test
    fun removesOutdatedSamples() = runTest {
        val minute = 60_000L
        val items = (0L..70L).map { it * minute to batteryItem }.toTypedArray()

        val history = collectHistory(*items)

        assertEquals(70 * minute, history.last().timeMillis)
        assertTrue(history.last().timeMillis - history.first().timeMillis <= 65 * minute)
        assertTrue(history.last().timeMillis - history.first().timeMillis >= 60 * minute)
    }

    @Test
    fun startsNewHistoryWhenClockIsMovedBack() = runTest {
        val history = collectHistory(100_000L to batteryItem, 5_000L to batteryItem)

        assertEquals(listOf(5_000L), history.map { it.timeMillis })
    }

    private suspend fun collectHistory(
        vararg items: Pair<Long, TemperatureItem>
    ): List<TemperatureSample> {
        var now = 0L
        val clock =
            object : Clock {
                override fun now() = Instant.fromEpochMilliseconds(now)
            }
        val provider =
            FakeTemperatureProvider(
                sensorsFlow =
                    flow {
                        items.forEach { (time, item) ->
                            now = time
                            emit(item)
                        }
                    }
            )
        return TemperatureDataObservable(
                dispatchersProvider = coroutineTestRule.testDispatcherProvider,
                temperatureProvider = provider,
                clock = clock,
            )
            .observe()
            .last()
            .history
    }
}
