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

import android.app.PictureInPictureParams
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgurgul.cpuinfo.features.HostViewModel
import com.kgurgul.cpuinfo.ui.shouldUseDarkTheme
import com.kgurgul.cpuinfo.ui.theme.CpuInfoTheme
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Presents the most important values in the picture-in-picture window. It has its own task, so the
 * main app can still be used when the window is visible.
 */
@RequiresApi(Build.VERSION_CODES.O)
class FloatingMonitorActivity : ComponentActivity() {

    private val hostViewModel: HostViewModel by viewModel()
    private val viewModel: FloatingMonitorViewModel by viewModel()

    private var isPictureInPictureRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val hostUiState by hostViewModel.uiStateFlow.collectAsStateWithLifecycle()
            val uiState by viewModel.uiStateFlow.collectAsStateWithLifecycle()
            CpuInfoTheme(useDarkTheme = shouldUseDarkTheme(hostUiState)) {
                FloatingMonitorScreen(uiState = uiState)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isPictureInPictureRequested) {
            isPictureInPictureRequested = true
            val params = PictureInPictureParams.Builder().setAspectRatio(ASPECT_RATIO).build()
            if (!enterPictureInPictureMode(params)) {
                openPictureInPictureSettings()
                finish()
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (!isInPictureInPictureMode) {
            // Activity is already stopped when the window was closed and not expanded
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                // Launcher intent brings the existing task of the app to the front, if there is any
                packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
            }
            finish()
        }
    }

    /** Picture-in-picture is enabled by default but user can turn it off for the app. */
    private fun openPictureInPictureSettings() {
        try {
            startActivity(
                Intent(ACTION_PICTURE_IN_PICTURE_SETTINGS, "package:$packageName".toUri())
            )
        } catch (_: ActivityNotFoundException) {
            // There is no other place in which it can be enabled
        }
    }

    companion object {
        private const val ACTION_PICTURE_IN_PICTURE_SETTINGS =
            "android.settings.PICTURE_IN_PICTURE_SETTINGS"
        private val ASPECT_RATIO = Rational(4, 3)

        fun isSupported(context: Context): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
}
