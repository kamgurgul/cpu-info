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
package com.kgurgul.cpuinfo.data.provider

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.TriggerEvent
import android.hardware.TriggerEventListener
import android.os.Handler
import android.os.HandlerThread
import com.kgurgul.cpuinfo.domain.model.SensorData
import com.kgurgul.cpuinfo.domain.model.TextResource
import com.kgurgul.cpuinfo.utils.round1
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

actual class SensorsInfoProvider actual constructor() : KoinComponent {

    private val sensorManager: SensorManager by inject()

    companion object {
        private const val GOOGLE_GYRO_TEMPERATURE_SENSOR_TYPE = 65538
        private const val GOOGLE_PRESSURE_TEMPERATURE_SENSOR_TYPE = 65539
        private const val REFRESH_DELAY = 250L
    }

    actual fun getSensorData(): Flow<List<SensorData>> = callbackFlow {
        val sensorList = sensorManager.getSensorList(Sensor.TYPE_ALL)
        val initialData = sensorList.map {
            SensorData(id = it.getUniqueId(), name = TextResource.Text(it.name), value = " ")
        }
        trySend(initialData)

        // There are hundreds of events per second, so listeners are only storing the latest values
        val latestValues: MutableMap<Sensor, FloatArray> = ConcurrentHashMap()
        val sensorListener =
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    latestValues[event.sensor] = event.values.clone()
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    // Not used
                }
            }
        val triggerListener =
            object : TriggerEventListener() {
                override fun onTrigger(event: TriggerEvent) {
                    latestValues[event.sensor] = event.values.clone()
                }
            }

        // Without a handler all events are delivered on the main thread
        val sensorsThread = HandlerThread("SensorsInfo").apply { start() }
        val sensorsHandler = Handler(sensorsThread.looper)
        for (sensor in sensorList) {
            if (sensor.reportingMode == Sensor.REPORTING_MODE_ONE_SHOT) {
                sensorManager.requestTriggerSensor(triggerListener, sensor)
            } else {
                sensorManager.registerListener(
                    sensorListener,
                    sensor,
                    SensorManager.SENSOR_DELAY_NORMAL,
                    sensorsHandler,
                )
            }
        }

        launch {
            while (true) {
                delay(REFRESH_DELAY.milliseconds)
                val updatedSensors =
                    latestValues.keys.mapNotNull { sensor ->
                        latestValues.remove(sensor)?.let { values ->
                            SensorData(
                                id = sensor.getUniqueId(),
                                name = TextResource.Text(sensor.name),
                                value = getSensorData(sensor.type, values),
                            )
                        }
                    }
                if (updatedSensors.isNotEmpty()) {
                    send(updatedSensors)
                }
            }
        }

        awaitClose {
            sensorManager.unregisterListener(sensorListener)
            sensorManager.cancelTriggerSensor(triggerListener, null)
            sensorsThread.quitSafely()
        }
    }

    private fun Sensor.getUniqueId(): String {
        return "${this.type}-${this.name}-${this.version}-${this.version}"
    }

    /** Detect sensor type for passed [SensorEvent] and format it to the correct unit */
    @Suppress("DEPRECATION")
    private fun getSensorData(sensorType: Int, values: FloatArray): String {
        var data = " "

        when (sensorType) {
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_GRAVITY,
            Sensor.TYPE_LINEAR_ACCELERATION ->
                data =
                    "X=${values[0].round1()}m/s²  Y=${
                    values[1].round1()
                }m/s²  Z=${values[2].round1()}m/s²"

            Sensor.TYPE_GYROSCOPE ->
                data =
                    "X=${values[0].round1()}rad/s  Y=${
                    values[1].round1()
                }rad/s  Z=${values[2].round1()}rad/s"

            Sensor.TYPE_ROTATION_VECTOR ->
                data =
                    "X=${values[0].round1()}  Y=${
                    values[1].round1()
                }  Z=${values[2].round1()}"

            Sensor.TYPE_MAGNETIC_FIELD ->
                data =
                    "X=${values[0].round1()}μT  Y=${
                    values[1].round1()
                }μT  Z=${values[2].round1()}μT"

            Sensor.TYPE_ORIENTATION ->
                data =
                    "Azimuth=${values[0].round1()}°  Pitch=${
                    values[1].round1()
                }°  Roll=${values[2].round1()}°"

            Sensor.TYPE_PROXIMITY -> data = "Distance=${values[0].round1()}cm"

            Sensor.TYPE_AMBIENT_TEMPERATURE,
            GOOGLE_GYRO_TEMPERATURE_SENSOR_TYPE,
            GOOGLE_PRESSURE_TEMPERATURE_SENSOR_TYPE -> data = "Temperature=${values[0].round1()}°C"

            Sensor.TYPE_LIGHT -> data = "Illuminance=${values[0].round1()}lx"

            Sensor.TYPE_PRESSURE -> data = "Air pressure=${values[0].round1()}hPa"

            Sensor.TYPE_RELATIVE_HUMIDITY -> data = "Relative humidity=${values[0].round1()}%"

            Sensor.TYPE_TEMPERATURE -> data = "Device temperature=${values[0].round1()}°C"

            Sensor.TYPE_GYROSCOPE_UNCALIBRATED ->
                data =
                    "X=${values[0].round1()}rad/s  Y=${
                    values[1].round1()
                }rad/s  Z=${
                    values[2].round1()
                }rad/s\nEstimated drift: X=${
                    values[3].round1()
                }rad/s  Y=${
                    values[4].round1()
                }rad/s  Z=${
                    values[5].round1()
                }rad/s"

            Sensor.TYPE_GAME_ROTATION_VECTOR ->
                data =
                    "X=${values[0].round1()}  Y=${
                    values[1].round1()
                }  Z=${values[2].round1()}"

            Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED ->
                data =
                    "X=${values[0].round1()}μT  Y=${
                    values[1].round1()
                }μT  Z=${
                    values[2].round1()
                }μT\nIron bias: X=${
                    values[3].round1()
                }μT  Y=${
                    values[4].round1()
                }μT  Z=${
                    values[5].round1()
                }μT"

            Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR ->
                data =
                    "X=${values[0].round1()}  Y=${
                    values[1].round1()
                }  Z=${values[2].round1()}"
        }

        return data
    }
}
