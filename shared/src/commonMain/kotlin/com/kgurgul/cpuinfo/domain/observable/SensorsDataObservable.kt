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

import com.kgurgul.cpuinfo.data.provider.SensorsInfoProvider
import com.kgurgul.cpuinfo.domain.ImmutableInteractor
import com.kgurgul.cpuinfo.domain.model.SensorData
import com.kgurgul.cpuinfo.utils.IDispatchersProvider
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.transform

class SensorsDataObservable(
    private val dispatchersProvider: IDispatchersProvider,
    private val sensorsInfoProvider: SensorsInfoProvider,
) : ImmutableInteractor<Unit, List<SensorData>>() {

    override val dispatcher: CoroutineDispatcher
        get() = dispatchersProvider.default

    override fun createObservable(params: Unit): Flow<List<SensorData>> {
        return sensorsInfoProvider.getSensorData().accumulateSensors()
    }
}

/**
 * Merges updates of the single sensors into the full list. Every sensor reports its values on its
 * own a few times per second, so the merged list is emitted at most once per
 * [SENSORS_REFRESH_DELAY] and always with the latest values.
 */
internal fun Flow<List<SensorData>>.accumulateSensors(): Flow<List<SensorData>> =
    runningReduce { current, updates ->
        current.update(updates)
    }
    .conflate()
    .transform {
        emit(it)
        delay(SENSORS_REFRESH_DELAY.milliseconds)
    }
    .onStart { emit(emptyList()) }

private fun List<SensorData>.update(updates: List<SensorData>): List<SensorData> {
    val result = toMutableList()
    updates.forEach { updatedSensor ->
        val index = result.indexOfFirst { it.id == updatedSensor.id }
        if (index != -1) {
            result[index] = updatedSensor
        } else {
            result.add(updatedSensor)
        }
    }
    return result
}

internal const val SENSORS_REFRESH_DELAY = 250L
