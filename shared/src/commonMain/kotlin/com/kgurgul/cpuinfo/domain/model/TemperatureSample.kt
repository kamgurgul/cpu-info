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
package com.kgurgul.cpuinfo.domain.model

/**
 * Temperatures (in Celsius) of all sensors at a given time. Values are kept in primitive arrays
 * because devices can expose dozens of sensors and samples are collected for a long time.
 */
class TemperatureSample
private constructor(
    val timeMillis: Long,
    private val sensorIds: IntArray,
    private val temperatures: FloatArray,
) {

    constructor(
        timeMillis: Long,
        items: List<TemperatureItem>,
    ) : this(
        timeMillis = timeMillis,
        sensorIds = IntArray(items.size) { items[it].id },
        temperatures = FloatArray(items.size) { items[it].temperature },
    )

    /** Returns temperature of the sensor or null when it wasn't available. */
    operator fun get(sensorId: Int): Float? {
        val index = sensorIds.indexOf(sensorId)
        return if (index >= 0) temperatures[index] else null
    }
}
