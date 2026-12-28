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

interface IUserPreferencesRepository {

    val userPreferencesFlow: Flow<UserPreferences>

    suspend fun setApplicationsSortingOrder(isAscending: Boolean)

    suspend fun setProcessesSortingOrder(isAscending: Boolean)

    suspend fun setProcessesSortingByMemory(isByMemory: Boolean)

    suspend fun setApplicationsWithSystemApps(withSystemApps: Boolean)

    suspend fun setTemperatureUnit(temperatureUnit: Int)

    suspend fun setTemperatureChartVisible(isVisible: Boolean)

    suspend fun setTheme(theme: String)
}
