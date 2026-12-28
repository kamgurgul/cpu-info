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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.kgurgul.cpuinfo.data.local.FakeUserPreferencesRepository
import com.kgurgul.cpuinfo.domain.model.TemperatureItem
import com.kgurgul.cpuinfo.domain.model.TextResource
import com.kgurgul.cpuinfo.domain.model.asString
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.floating_monitor_open
import com.kgurgul.cpuinfo.shared.ic_battery
import com.kgurgul.cpuinfo.shared.ic_cpu_temp
import com.kgurgul.cpuinfo.shared.no_temp_data
import com.kgurgul.cpuinfo.shared.no_temp_data_admin_required
import com.kgurgul.cpuinfo.shared.temp_admin_required_snackbar
import com.kgurgul.cpuinfo.shared.temp_chart_show
import com.kgurgul.cpuinfo.ui.components.CpuActionToolbar
import com.kgurgul.cpuinfo.ui.components.CpuActionToolbarContentPadding
import com.kgurgul.cpuinfo.ui.components.CpuPullToRefreshBox
import com.kgurgul.cpuinfo.ui.components.CpuSnackbar
import com.kgurgul.cpuinfo.ui.components.CpuToolbarToggleItem
import com.kgurgul.cpuinfo.ui.components.VerticalScrollbar
import com.kgurgul.cpuinfo.ui.theme.CpuInfoTheme
import com.kgurgul.cpuinfo.ui.theme.spacingMedium
import com.kgurgul.cpuinfo.ui.theme.spacingSmall
import com.kgurgul.cpuinfo.utils.LocalFloatingMonitorLauncher
import com.kgurgul.cpuinfo.utils.navigation.LocalNavigationBarPadding
import com.kgurgul.cpuinfo.utils.navigation.contentPaddingWithNavigationBar
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Serializable data object TemperaturesRoute : NavKey

fun EntryProviderScope<NavKey>.temperaturesScreen() {
    entry<TemperaturesRoute> { TemperatureScreen() }
}

@Composable
fun TemperatureScreen(viewModel: TemperatureViewModel = koinViewModel()) {
    val uiState by viewModel.uiStateFlow.collectAsStateWithLifecycle()
    TemperatureScreen(
        uiState = uiState,
        onChartVisibilityChange = viewModel::onChartVisibilityChange,
        onChartRangeChange = viewModel::onChartRangeChange,
        onChartSensorClick = viewModel::onChartSensorClick,
    )
}

@Composable
fun TemperatureScreen(
    uiState: TemperatureViewModel.UiState,
    onChartVisibilityChange: (isVisible: Boolean) -> Unit,
    onChartRangeChange: (TemperatureChartRange) -> Unit,
    onChartSensorClick: (id: Int) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val floatingMonitorLauncher = LocalFloatingMonitorLauncher.current
    // Some platforms don't provide temperatures which can be presented on the chart
    val isChartAvailable = uiState.chartState.sensors.isNotEmpty()
    val isToolbarVisible = isChartAvailable || floatingMonitorLauncher != null
    val adminRequiredMessage = stringResource(Res.string.temp_admin_required_snackbar)
    LaunchedEffect(uiState.isAdminRequired) {
        if (uiState.isAdminRequired) {
            snackbarHostState.showSnackbar(adminRequiredMessage)
        }
    }
    Scaffold(
        contentWindowInsets =
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalNavigationBarPadding.current),
            ) { data ->
                CpuSnackbar(data)
            }
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            CpuPullToRefreshBox(
                isRefreshing = uiState.isLoading,
                onRefresh = {},
                enabled = false,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (!uiState.isLoading && uiState.temperatureItems.isEmpty()) {
                    EmptyTemperatureList(isAdminRequired = uiState.isAdminRequired)
                } else if (uiState.temperatureItems.isNotEmpty()) {
                    TemperatureList(
                        temperatureItems = uiState.temperatureItems,
                        temperatureFormatter = uiState.temperatureFormatter,
                        temperatureUnit = uiState.temperatureUnit,
                        chartState = uiState.chartState,
                        isChartVisible = uiState.isChartVisible && isChartAvailable,
                        additionalTopPadding =
                            if (isToolbarVisible) CpuActionToolbarContentPadding else 0.dp,
                        onChartRangeChange = onChartRangeChange,
                        onChartSensorClick = onChartSensorClick,
                    )
                }
            }
            if (isToolbarVisible) {
                TemperatureToolbar(
                    isChartAvailable = isChartAvailable,
                    isChartVisible = uiState.isChartVisible,
                    onChartVisibilityChange = onChartVisibilityChange,
                    floatingMonitorLauncher = floatingMonitorLauncher,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
    }
}

@Composable
private fun TemperatureToolbar(
    isChartAvailable: Boolean,
    isChartVisible: Boolean,
    onChartVisibilityChange: (isVisible: Boolean) -> Unit,
    floatingMonitorLauncher: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    CpuActionToolbar(modifier = modifier) {
        if (isChartAvailable) {
            CpuToolbarToggleItem(
                checked = isChartVisible,
                onCheckedChange = onChartVisibilityChange,
                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                contentDescription = stringResource(Res.string.temp_chart_show),
            )
        }
        if (floatingMonitorLauncher != null) {
            IconButton(onClick = floatingMonitorLauncher) {
                Icon(
                    imageVector = Icons.Default.PictureInPictureAlt,
                    contentDescription = stringResource(Res.string.floating_monitor_open),
                )
            }
        }
    }
}

@Composable
private fun TemperatureList(
    temperatureItems: ImmutableList<TemperatureItem>,
    temperatureFormatter: TemperatureFormatter,
    temperatureUnit: Int,
    chartState: TemperatureChartState,
    isChartVisible: Boolean,
    additionalTopPadding: Dp,
    onChartRangeChange: (TemperatureChartRange) -> Unit,
    onChartSensorClick: (id: Int) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            contentPadding = contentPaddingWithNavigationBar(additionalTop = additionalTopPadding),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (isChartVisible) {
                item(key = "chart") {
                    TemperatureChartCard(
                        chartState = chartState,
                        temperatureItems = temperatureItems,
                        temperatureFormatter = temperatureFormatter,
                        temperatureUnit = temperatureUnit,
                        onRangeChange = onChartRangeChange,
                        modifier = Modifier.padding(spacingSmall),
                    )
                }
            }
            items(items = temperatureItems, key = { item -> item.id }) { item ->
                TemperatureItem(
                    item = item,
                    temperatureFormatter = temperatureFormatter,
                    isChartVisible = isChartVisible,
                    chartSensor = chartState.sensors.firstOrNull { it.id == item.id },
                    onClick = { onChartSensorClick(item.id) },
                )
            }
        }
        VerticalScrollbar(
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            scrollState = listState,
        )
    }
}

@Composable
private fun TemperatureItem(
    item: TemperatureItem,
    temperatureFormatter: TemperatureFormatter,
    isChartVisible: Boolean,
    chartSensor: TemperatureChartSensor?,
    onClick: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val hasTemperature = !item.temperature.isNaN()
    val isSelectable = isChartVisible && hasTemperature
    val selectionModifier =
        if (isSelectable) {
            Modifier.toggleable(
                value = chartSensor != null,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            )
        } else {
            Modifier
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = selectionModifier.height(IntrinsicSize.Min).padding(spacingMedium),
    ) {
        Icon(
            painter = painterResource(item.icon),
            tint = MaterialTheme.colorScheme.onBackground,
            contentDescription = null,
            modifier = Modifier.requiredSize(60.dp),
        )
        Spacer(modifier = Modifier.requiredSize(spacingSmall))
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.name.asString(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.requiredSize(spacingSmall))
            if (hasTemperature) {
                var formattedTemp by remember { mutableStateOf("") }
                LaunchedEffect(item.temperature) {
                    coroutineScope.launch {
                        formattedTemp = temperatureFormatter.format(item.temperature)
                    }
                }
                Text(
                    text = formattedTemp,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        if (isSelectable) {
            ChartSensorIndicator(chartSensor = chartSensor)
        }
    }
}

/** Presents whether the sensor is on the chart and which line belongs to it. */
@Composable
private fun ChartSensorIndicator(chartSensor: TemperatureChartSensor?) {
    val indicatorModifier =
        if (chartSensor != null) {
            Modifier.background(temperatureLineColor(chartSensor.colorIndex), CircleShape)
        } else {
            Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
        }
    Box(modifier = Modifier.padding(spacingSmall).size(16.dp).then(indicatorModifier))
}

@Composable
private fun EmptyTemperatureList(isAdminRequired: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().padding(spacingMedium),
    ) {
        Text(
            text =
                stringResource(
                    if (isAdminRequired) {
                        Res.string.no_temp_data_admin_required
                    } else {
                        Res.string.no_temp_data
                    }
                ),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
fun TemperatureScreenPreview() {
    CpuInfoTheme {
        TemperatureScreen(
            onChartVisibilityChange = {},
            onChartRangeChange = {},
            onChartSensorClick = {},
            uiState =
                TemperatureViewModel.UiState(
                    temperatureFormatter = TemperatureFormatter(FakeUserPreferencesRepository()),
                    isLoading = false,
                    temperatureItems =
                        persistentListOf(
                            TemperatureItem(
                                id = 0,
                                icon = Res.drawable.ic_cpu_temp,
                                name = TextResource.Text("CPU"),
                                temperature = 30f,
                            ),
                            TemperatureItem(
                                id = 1,
                                icon = Res.drawable.ic_battery,
                                name = TextResource.Text("Battery"),
                                temperature = 30f,
                            ),
                        ),
                ),
        )
    }
}
