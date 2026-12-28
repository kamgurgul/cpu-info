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
package com.kgurgul.cpuinfo.data.local

import com.kgurgul.cpuinfo.data.local.model.UserPreferences
import kotlinx.coroutines.flow.Flow

class UserPreferencesRepository(private val dataStore: IDataStore) : IUserPreferencesRepository {

    override val userPreferencesFlow: Flow<UserPreferences>
        get() = dataStore.preferenceFlow

    override suspend fun setApplicationsSortingOrder(isAscending: Boolean) {
        dataStore.setValue(UserPreferences.KEY_SORTING_APPS, isAscending)
    }

    override suspend fun setProcessesSortingOrder(isAscending: Boolean) {
        dataStore.setValue(UserPreferences.KEY_SORTING_PROCESSES, isAscending)
    }

    override suspend fun setProcessesSortingByMemory(isByMemory: Boolean) {
        dataStore.setValue(UserPreferences.KEY_SORTING_PROCESSES_BY_MEMORY, isByMemory)
    }

    override suspend fun setApplicationsWithSystemApps(withSystemApps: Boolean) {
        dataStore.setValue(UserPreferences.KEY_WITH_SYSTEM_APPS, withSystemApps)
    }

    override suspend fun setTemperatureUnit(temperatureUnit: Int) {
        dataStore.setValue(UserPreferences.KEY_TEMPERATURE_UNIT, temperatureUnit)
    }

    override suspend fun setTemperatureChartVisible(isVisible: Boolean) {
        dataStore.setValue(UserPreferences.KEY_TEMPERATURE_CHART_VISIBLE, isVisible)
    }

    override suspend fun setTheme(theme: String) {
        dataStore.setValue(UserPreferences.KEY_THEME, theme)
    }
}
