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

import app.cash.turbine.test
import com.kgurgul.cpuinfo.data.TestData
import com.kgurgul.cpuinfo.data.local.FakeUserPreferencesRepository
import com.kgurgul.cpuinfo.data.provider.FakeTemperatureProvider
import com.kgurgul.cpuinfo.domain.observable.TemperatureDataObservable
import com.kgurgul.cpuinfo.utils.CoroutineTestSuit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class TemperatureViewModelTest {

    private val coroutineTestRule = CoroutineTestSuit()

    private val temperatureData = TestData.temperatureData
    private val userPreferencesFlow = MutableStateFlow(TestData.userPreferences)
    private val fakeUserPreferencesRepository =
        FakeUserPreferencesRepository(preferencesFlow = userPreferencesFlow)
    private val fakeTemperatureProvider =
        FakeTemperatureProvider(sensorsFlow = flowOf(temperatureData.first()))
    private val temperatureFormatter = TemperatureFormatter(fakeUserPreferencesRepository)
    private val temperatureDataObservable =
        TemperatureDataObservable(
            dispatchersProvider = coroutineTestRule.testDispatcherProvider,
            temperatureProvider = fakeTemperatureProvider,
        )

    private lateinit var viewModel: TemperatureViewModel

    @BeforeTest
    fun setup() {
        coroutineTestRule.onStart()
        viewModel =
            TemperatureViewModel(
                temperatureFormatter = temperatureFormatter,
                temperatureDataObservable = temperatureDataObservable,
                userPreferencesRepository = fakeUserPreferencesRepository,
            )
    }

    @AfterTest
    fun tearDown() {
        coroutineTestRule.onFinished()
    }

    @Test
    fun initialUiState() = runTest {
        viewModel.uiStateFlow.test {
            // Due to fast test dispatchers, we may see the final loaded state directly
            val state = awaitItem()
            assertEquals(false, state.isLoading)
            assertEquals(temperatureData.toImmutableList(), state.temperatureItems)
            assertEquals(fakeTemperatureProvider.adminRequired, state.isAdminRequired)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun presentsFirstSensorOnChartByDefault() = runTest {
        viewModel.uiStateFlow.test {
            val chartState = awaitItem().chartState
            assertEquals(
                listOf(TemperatureChartSensor(id = temperatureData.first().id, colorIndex = 0)),
                chartState.sensors.toList(),
            )
            assertEquals(1, chartState.samples.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun chartVisibilityComesFromPreferences() = runTest {
        viewModel.uiStateFlow.test {
            assertEquals(false, awaitItem().isChartVisible)
            userPreferencesFlow.value =
                TestData.userPreferences.copy(isTemperatureChartVisible = true)
            assertEquals(true, awaitItem().isChartVisible)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onChartVisibilityChange() = runTest {
        viewModel.onChartVisibilityChange(true)

        assertTrue(fakeUserPreferencesRepository.isSetTemperatureChartVisibleCalled)
    }

    @Test
    fun onChartRangeChange() = runTest {
        viewModel.uiStateFlow.test {
            awaitItem()
            viewModel.onChartRangeChange(TemperatureChartRange.ONE_HOUR)
            assertEquals(TemperatureChartRange.ONE_HOUR, awaitItem().chartState.range)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
