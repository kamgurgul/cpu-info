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
package com.kgurgul.cpuinfo

import android.app.Application
import androidx.compose.foundation.AndroidComposeFoundationFlags
import androidx.compose.foundation.ExperimentalFoundationApi
import com.kgurgul.cpuinfo.appinitializers.AppInitializerComponent
import com.kgurgul.cpuinfo.di.androidModule
import com.kgurgul.cpuinfo.di.appModule
import com.kgurgul.cpuinfo.di.sharedModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class CpuInfoApp : Application() {

    override fun onCreate() {
        super.onCreate()
        disableLateFrameDetection()
        startKoin {
            androidContext(this@CpuInfoApp)
            modules(androidModule, sharedModule, appModule)
        }
        AppInitializerComponent().init(this)
    }

    /**
     * With the late frame detection from Compose Foundation 1.13 idle time isn't unlimited anymore,
     * so a prefetch request which never fits in the remaining frame time is rescheduled with every
     * vsync. It wakes up the main thread all the time on an idle screen, e.g. after a swipe between
     * the info pages.
     */
    @OptIn(ExperimentalFoundationApi::class)
    private fun disableLateFrameDetection() {
        AndroidComposeFoundationFlags.isPrefetchSchedulerLateFrameDetectionEnabled = false
    }
}
