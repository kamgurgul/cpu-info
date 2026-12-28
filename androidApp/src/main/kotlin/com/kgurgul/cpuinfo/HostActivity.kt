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

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.kgurgul.cpuinfo.features.HostScreen
import com.kgurgul.cpuinfo.features.HostViewModel
import com.kgurgul.cpuinfo.features.findHostDeepLinkRoute
import com.kgurgul.cpuinfo.features.monitor.FloatingMonitorActivity
import com.kgurgul.cpuinfo.features.rememberHostNavigationState
import com.kgurgul.cpuinfo.ui.shouldUseDarkTheme
import com.kgurgul.cpuinfo.ui.theme.CpuInfoTheme
import com.kgurgul.cpuinfo.ui.theme.darkPrimary
import com.kgurgul.cpuinfo.ui.theme.lightPrimary
import com.kgurgul.cpuinfo.utils.AndroidShortcutManager
import com.kgurgul.cpuinfo.utils.LocalFloatingMonitorLauncher
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class HostActivity : ComponentActivity() {

    private val viewModel: HostViewModel by viewModel()
    private val androidShortcutManager: AndroidShortcutManager by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        var uiState: HostViewModel.UiState by mutableStateOf(HostViewModel.UiState())
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiStateFlow.onEach { uiState = it }.collect()
            }
        }
        splashScreen.setKeepOnScreenCondition { uiState.isLoading }

        enableEdgeToEdge()

        val floatingMonitorLauncher: (() -> Unit)? =
            if (FloatingMonitorActivity.isSupported(this)) {
                { startActivity(Intent(this, FloatingMonitorActivity::class.java)) }
            } else {
                null
            }

        setContent {
            val darkTheme = shouldUseDarkTheme(uiState)
            DisposableEffect(darkTheme) {
                val statusBarStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                val systemBarStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(darkPrimary.toArgb())
                    } else {
                        SystemBarStyle.light(lightPrimary.toArgb(), darkPrimary.toArgb())
                    }
                enableEdgeToEdge(
                    statusBarStyle = statusBarStyle,
                    navigationBarStyle = systemBarStyle,
                )
                onDispose {}
            }
            LaunchedEffect(uiState.isApplicationSectionVisible) {
                androidShortcutManager.createShortcuts(uiState.isApplicationSectionVisible)
            }
            val navigationState =
                rememberHostNavigationState(
                    initialRoute = remember { findHostDeepLinkRoute(intent?.dataString) }
                )
            CpuInfoTheme(useDarkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalFloatingMonitorLauncher provides floatingMonitorLauncher
                ) {
                    HostScreen(viewModel = viewModel, navigationState = navigationState)
                }
            }
        }
    }
}
