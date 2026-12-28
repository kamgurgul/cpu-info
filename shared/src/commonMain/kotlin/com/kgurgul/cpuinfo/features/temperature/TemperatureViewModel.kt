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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kgurgul.cpuinfo.data.local.IUserPreferencesRepository
import com.kgurgul.cpuinfo.domain.model.TemperatureItem
import com.kgurgul.cpuinfo.domain.observable.TemperatureDataObservable
import com.kgurgul.cpuinfo.domain.observe
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TemperatureViewModel(
    temperatureFormatter: TemperatureFormatter,
    temperatureDataObservable: TemperatureDataObservable,
    private val userPreferencesRepository: IUserPreferencesRepository,
) : ViewModel() {

    private val chartRangeFlow = MutableStateFlow(TemperatureChartRange.FIVE_MINUTES)
    private val chartSensorsFlow =
        MutableStateFlow<ImmutableList<TemperatureChartSensor>>(persistentListOf())

    val uiStateFlow =
        combine(
                temperatureDataObservable.observe(),
                temperatureDataObservable.isAdminRequiredFlow(),
                userPreferencesRepository.userPreferencesFlow,
                chartRangeFlow,
                chartSensorsFlow,
            ) { temperatureResult, isAdminRequired, userPreferences, chartRange, chartSensors ->
                UiState(
                    temperatureFormatter = temperatureFormatter,
                    isLoading = temperatureResult.isLoading,
                    temperatureItems = temperatureResult.items.toImmutableList(),
                    isAdminRequired = isAdminRequired,
                    temperatureUnit = userPreferences.temperatureUnit,
                    isChartVisible = userPreferences.isTemperatureChartVisible,
                    chartState =
                        TemperatureChartState(
                            range = chartRange,
                            sensors =
                                chartSensors
                                    .ifEmpty { getDefaultSensors(temperatureResult.items) }
                                    .toImmutableList(),
                            samples = temperatureResult.history,
                        ),
                )
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                UiState(temperatureFormatter = temperatureFormatter),
            )

    fun onChartVisibilityChange(isVisible: Boolean) {
        viewModelScope.launch { userPreferencesRepository.setTemperatureChartVisible(isVisible) }
    }

    fun onChartRangeChange(range: TemperatureChartRange) {
        chartRangeFlow.value = range
    }

    fun onChartSensorClick(id: Int) {
        chartSensorsFlow.value = uiStateFlow.value.chartState.sensors.toggle(id)
    }

    private fun getDefaultSensors(items: List<TemperatureItem>): List<TemperatureChartSensor> =
        items
            .firstOrNull { !it.temperature.isNaN() }
            ?.let { listOf(TemperatureChartSensor(id = it.id, colorIndex = 0)) }
            .orEmpty()

    data class UiState(
        val temperatureFormatter: TemperatureFormatter,
        val isLoading: Boolean = true,
        val temperatureItems: ImmutableList<TemperatureItem> = persistentListOf(),
        val isAdminRequired: Boolean = false,
        val temperatureUnit: Int = TemperatureFormatter.CELSIUS,
        val isChartVisible: Boolean = false,
        val chartState: TemperatureChartState = TemperatureChartState(),
    )
}
