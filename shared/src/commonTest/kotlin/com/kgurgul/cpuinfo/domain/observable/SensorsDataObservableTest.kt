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

import com.kgurgul.cpuinfo.domain.model.SensorData
import com.kgurgul.cpuinfo.domain.model.TextResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class SensorsDataObservableTest {

    @Test
    fun updatesAreMergedInOrder() = runTest {
        val result = flow {
            emit(listOf(sensor("a", " "), sensor("b", " ")))
            delay(SENSORS_REFRESH_DELAY.milliseconds * 2)
            emit(listOf(sensor("b", "1")))
            delay(SENSORS_REFRESH_DELAY.milliseconds * 2)
            emit(listOf(sensor("c", "2")))
        }
            .accumulateSensors()
            .toList()

        assertEquals(
            listOf(
                emptyList(),
                listOf(sensor("a", " "), sensor("b", " ")),
                listOf(sensor("a", " "), sensor("b", "1")),
                listOf(sensor("a", " "), sensor("b", "1"), sensor("c", "2")),
            ),
            result,
        )
    }

    @Test
    fun frequentUpdatesAreConflatedWithoutLosingValues() = runTest {
        val updatesCount = 100
        val result = flow {
            emit(listOf(sensor("a", " "), sensor("b", " ")))
            repeat(updatesCount) {
                delay(9.milliseconds)
                emit(listOf(sensor(if (it % 2 == 0) "a" else "b", "$it")))
            }
        }
            .accumulateSensors()
            .toList()

        // Empty and initial lists are emitted immediately, then 900 ms of the updates
        assertEquals(6, result.size)
        assertEquals(listOf(sensor("a", "98"), sensor("b", "99")), result.last())
    }

    @Test
    fun emptyListIsEmittedWithoutSensors() = runTest {
        assertEquals(
            listOf(emptyList()),
            emptyFlow<List<SensorData>>().accumulateSensors().toList(),
        )
    }

    private fun sensor(id: String, value: String) =
        SensorData(id = id, name = TextResource.Text(id), value = value)
}
