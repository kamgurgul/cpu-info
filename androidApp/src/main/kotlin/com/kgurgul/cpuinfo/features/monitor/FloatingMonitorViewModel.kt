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
package com.kgurgul.cpuinfo.features.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kgurgul.cpuinfo.domain.model.CpuData
import com.kgurgul.cpuinfo.domain.model.TemperatureItem
import com.kgurgul.cpuinfo.domain.observable.CpuDataObservable
import com.kgurgul.cpuinfo.domain.observable.RamDataObservable
import com.kgurgul.cpuinfo.domain.observable.TemperatureDataObservable
import com.kgurgul.cpuinfo.domain.observe
import com.kgurgul.cpuinfo.features.temperature.TemperatureFormatter
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.ic_battery
import com.kgurgul.cpuinfo.shared.ic_cpu_temp
import com.kgurgul.cpuinfo.utils.formatHz
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

class FloatingMonitorViewModel(
    cpuDataObservable: CpuDataObservable,
    ramDataObservable: RamDataObservable,
    temperatureDataObservable: TemperatureDataObservable,
    temperatureFormatter: TemperatureFormatter,
) : ViewModel() {

    val uiStateFlow =
        combine(
                cpuDataObservable.observe(),
                ramDataObservable.observe(),
                temperatureDataObservable.observe(),
                temperatureFormatter.temperatureUnitFlow.onStart {
                    emit(TemperatureFormatter.CELSIUS)
                },
            ) { cpuData, ramData, temperatures, temperatureUnit ->
                UiState(
                    cpuFrequency = cpuData.averageFrequency()?.let(::formatHz),
                    ramUsage = "${100 - ramData.availablePercentage}%",
                    cpuTemperature =
                        temperatures.items
                            .filter { it.icon == Res.drawable.ic_cpu_temp }
                            .maxTemperature()
                            ?.let { temperatureFormatter.format(it, temperatureUnit) },
                    batteryTemperature =
                        temperatures.items
                            .filter { it.icon == Res.drawable.ic_battery }
                            .maxTemperature()
                            ?.let { temperatureFormatter.format(it, temperatureUnit) },
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    /** Stopped cores report -1, so they are skipped. */
    private fun CpuData.averageFrequency(): Long? =
        frequencies
            .map { it.current }
            .filter { it > 0 }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toLong()

    private fun List<TemperatureItem>.maxTemperature(): Float? = map {
        it.temperature
    }
        .filterNot { it.isNaN() }
        .maxOrNull()

    /** Values which cannot be read on the current device are null. */
    data class UiState(
        val cpuFrequency: String? = null,
        val ramUsage: String? = null,
        val cpuTemperature: String? = null,
        val batteryTemperature: String? = null,
    )
}
