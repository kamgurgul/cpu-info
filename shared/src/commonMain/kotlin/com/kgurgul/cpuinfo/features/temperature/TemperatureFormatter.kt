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

import com.kgurgul.cpuinfo.data.local.IUserPreferencesRepository
import com.kgurgul.cpuinfo.utils.round2
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TemperatureFormatter(private val userPreferencesRepository: IUserPreferencesRepository) {

    /**
     * Format temperature for current settings
     *
     * @param temp formatting temperature which will be formatted (passed in Celsius unit)
     */
    suspend fun format(temp: Float): String =
        format(temp, userPreferencesRepository.userPreferencesFlow.first().temperatureUnit)

    /** Currently selected temperature unit */
    val temperatureUnitFlow: Flow<Int>
        get() =
            userPreferencesRepository.userPreferencesFlow
                .map { it.temperatureUnit }
                .distinctUntilChanged()

    fun format(temp: Float, tempUnit: Int): String {
        return if (tempUnit == FAHRENHEIT) {
            val fahrenheit = temp * 9 / 5 + 32
            "${fahrenheit.round2()}\u00B0F"
        } else {
            return if (tempUnit == KELVIN) {
                val kelvin = temp + 273.15
                "${kelvin.round2()} K"
            } else {
                val tempFormatted = "${temp.toInt()}\u00B0C"
                tempFormatted
            }
        }
    }

    companion object {
        const val CELSIUS = 0
        const val FAHRENHEIT = 1
        const val KELVIN = 2

        /** Convert temperature from Celsius to the passed unit */
        fun convert(temp: Float, tempUnit: Int): Float =
            when (tempUnit) {
                FAHRENHEIT -> temp * 9 / 5 + 32
                KELVIN -> temp + 273.15f
                else -> temp
            }
    }
}
