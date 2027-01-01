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
package com.kgurgul.cpuinfo.features.applications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.kgurgul.cpuinfo.domain.model.ExtendedApplicationData
import com.kgurgul.cpuinfo.domain.model.UninstallTarget
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.apps_move_to_trash
import com.kgurgul.cpuinfo.shared.apps_move_to_trash_confirm_message
import com.kgurgul.cpuinfo.shared.apps_show_system_apps
import com.kgurgul.cpuinfo.shared.apps_sort_order
import com.kgurgul.cpuinfo.shared.apps_uninstall
import com.kgurgul.cpuinfo.shared.apps_uninstall_confirm_message
import com.kgurgul.cpuinfo.shared.apps_uninstall_confirm_title
import com.kgurgul.cpuinfo.shared.cancel
import com.kgurgul.cpuinfo.shared.ic_cpp_logo
import com.kgurgul.cpuinfo.shared.ic_settings
import com.kgurgul.cpuinfo.shared.ic_thrash
import com.kgurgul.cpuinfo.shared.menu
import com.kgurgul.cpuinfo.shared.native_libs
import com.kgurgul.cpuinfo.shared.ok
import com.kgurgul.cpuinfo.shared.refresh
import com.kgurgul.cpuinfo.shared.settings
import com.kgurgul.cpuinfo.shared.sort_ascending
import com.kgurgul.cpuinfo.shared.sort_descending
import com.kgurgul.cpuinfo.ui.components.CpuActionToolbar
import com.kgurgul.cpuinfo.ui.components.CpuActionToolbarContentPadding
import com.kgurgul.cpuinfo.ui.components.CpuDivider
import com.kgurgul.cpuinfo.ui.components.CpuPullToRefreshBox
import com.kgurgul.cpuinfo.ui.components.CpuSnackbar
import com.kgurgul.cpuinfo.ui.components.CpuSwitchBox
import com.kgurgul.cpuinfo.ui.components.CpuToolbarSearchItem
import com.kgurgul.cpuinfo.ui.components.DraggableBox
import com.kgurgul.cpuinfo.ui.components.FilledButton
import com.kgurgul.cpuinfo.ui.components.VerticalScrollbar
import com.kgurgul.cpuinfo.ui.theme.CpuInfoTheme
import com.kgurgul.cpuinfo.ui.theme.rowActionIconSize
import com.kgurgul.cpuinfo.ui.theme.spacingMedium
import com.kgurgul.cpuinfo.ui.theme.spacingSmall
import com.kgurgul.cpuinfo.ui.theme.spacingXSmall
import com.kgurgul.cpuinfo.utils.navigation.LocalNavigationBarPadding
import com.kgurgul.cpuinfo.utils.navigation.contentPaddingWithNavigationBar
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Serializable data object ApplicationsRoute : NavKey

fun EntryProviderScope<NavKey>.applicationsScreen() {
    entry<ApplicationsRoute> { ApplicationsScreen() }
}

@Composable
fun ApplicationsScreen(viewModel: ApplicationsViewModel = koinViewModel()) {
    registerUninstallListener(onRefresh = viewModel::onRefreshApplications)
    val uiState by viewModel.uiStateFlow.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    ApplicationsScreen(
        uiState = uiState,
        onAppClicked = viewModel::onApplicationClicked,
        onRefreshApplications = viewModel::onRefreshApplications,
        onSnackbarDismissed = viewModel::onSnackbarDismissed,
        onNativeLibsDialogDismissed = viewModel::onNativeLibsDialogDismissed,
        onNativeLibNameClicked = viewModel::onNativeLibsNameClicked,
        onAppUninstallClicked = viewModel::onAppUninstallClicked,
        onDesktopAppUninstallClicked = viewModel::onDesktopAppUninstallClicked,
        onAppSettingsClicked = viewModel::onAppSettingsClicked,
        onNativeLibsClicked = viewModel::onNativeLibsClicked,
        onSystemAppsSwitched = viewModel::onSystemAppsSwitched,
        onSortOrderChange = viewModel::onSortOrderChange,
        searchQuery = searchQuery,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
    )
}

@Composable
fun ApplicationsScreen(
    uiState: ApplicationsViewModel.UiState,
    onAppClicked: (packageName: String) -> Unit,
    onRefreshApplications: () -> Unit,
    onSnackbarDismissed: () -> Unit,
    onNativeLibsDialogDismissed: () -> Unit,
    onNativeLibNameClicked: (nativeLibraryName: String) -> Unit,
    onAppUninstallClicked: (id: String) -> Unit,
    onDesktopAppUninstallClicked: (target: UninstallTarget) -> Unit,
    onAppSettingsClicked: (id: String) -> Unit,
    onNativeLibsClicked: (libs: List<String>) -> Unit,
    onSystemAppsSwitched: (enabled: Boolean) -> Unit,
    onSortOrderChange: (ascending: Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
) {
    var showSearch by rememberSaveable { mutableStateOf(searchQuery.isNotEmpty()) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val snackbarMessageString = uiState.snackbarMessage?.let { stringResource(it) }
    LaunchedEffect(snackbarMessageString) {
        scope.launch {
            if (snackbarMessageString != null) {
                val result = snackbarHostState.showSnackbar(snackbarMessageString)
                if (result == SnackbarResult.Dismissed) {
                    onSnackbarDismissed()
                }
            }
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
    ) { innerPaddingModifier ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPaddingModifier)) {
            CpuPullToRefreshBox(
                isRefreshing = uiState.isLoading,
                onRefresh = onRefreshApplications,
                enabled = !uiState.hasManualRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                ApplicationsList(
                    appList = uiState.applications,
                    uninstallingTargets = uiState.uninstallingTargets,
                    hasExpandedAppManagement = uiState.hasExpandedAppManagement,
                    onAppClicked = onAppClicked,
                    onAppUninstallClicked = onAppUninstallClicked,
                    onDesktopAppUninstallClicked = onDesktopAppUninstallClicked,
                    onAppSettingsClicked = onAppSettingsClicked,
                    onNativeLibsClicked = onNativeLibsClicked,
                )
            }
            ApplicationsToolbar(
                showSearch = showSearch,
                searchQuery = searchQuery,
                onSearchQueryChanged = onSearchQueryChanged,
                onSearchClicked = { showSearch = true },
                onSearchClosed = { showSearch = false },
                withSystemApps = uiState.withSystemApps,
                onSystemAppsSwitched = onSystemAppsSwitched,
                isSortAscending = uiState.isSortAscending,
                onSortOrderChange = onSortOrderChange,
                hasSystemAppsFiltering = uiState.hasSystemAppsFiltering,
                hasManualRefresh = uiState.hasManualRefresh,
                onRefresh = onRefreshApplications,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
        NativeLibsDialog(
            isVisible = uiState.isDialogVisible,
            nativeLibs = uiState.nativeLibs,
            onDismissRequest = onNativeLibsDialogDismissed,
            onNativeLibNameClicked = onNativeLibNameClicked,
        )
    }
}

@Composable
private fun ApplicationsToolbar(
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onSearchClicked: () -> Unit,
    onSearchClosed: () -> Unit,
    withSystemApps: Boolean,
    onSystemAppsSwitched: (enabled: Boolean) -> Unit,
    isSortAscending: Boolean,
    onSortOrderChange: (ascending: Boolean) -> Unit,
    hasSystemAppsFiltering: Boolean,
    hasManualRefresh: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    CpuActionToolbar(modifier = modifier) {
        CpuToolbarSearchItem(
            showSearch = showSearch,
            searchQuery = searchQuery,
            onSearchQueryChanged = onSearchQueryChanged,
            onSearchClicked = onSearchClicked,
            onSearchClosed = onSearchClosed,
        )
        if (hasManualRefresh) {
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.refresh),
                )
            }
        }
        Box {
            IconButton(onClick = { showMenu = !showMenu }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(Res.string.menu),
                )
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                if (hasSystemAppsFiltering) {
                    DropdownMenuItem(
                        text = {
                            CpuSwitchBox(
                                text = stringResource(Res.string.apps_show_system_apps),
                                isChecked = withSystemApps,
                            )
                        },
                        onClick = { onSystemAppsSwitched(!withSystemApps) },
                        modifier =
                            Modifier.semantics {
                                role = Role.Switch
                                toggleableState = ToggleableState(withSystemApps)
                            },
                    )
                }
                val sortOrder =
                    stringResource(
                        if (isSortAscending) Res.string.sort_ascending
                        else Res.string.sort_descending
                    )
                DropdownMenuItem(
                    modifier = Modifier.semantics { stateDescription = sortOrder },
                    text = {
                        Text(
                            text = stringResource(Res.string.apps_sort_order),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    onClick = {
                        onSortOrderChange(!isSortAscending)
                        showMenu = false
                    },
                    trailingIcon = {
                        val icon =
                            if (isSortAscending) {
                                Icons.Default.KeyboardArrowDown
                            } else {
                                Icons.Default.KeyboardArrowUp
                            }
                        Icon(imageVector = icon, contentDescription = null)
                    },
                )
            }
        }
    }
}

@Composable
private fun ApplicationsList(
    appList: ImmutableList<ExtendedApplicationData>,
    uninstallingTargets: Set<UninstallTarget>,
    hasExpandedAppManagement: Boolean,
    onAppClicked: (packageName: String) -> Unit,
    onAppUninstallClicked: (id: String) -> Unit,
    onDesktopAppUninstallClicked: (target: UninstallTarget) -> Unit,
    onAppSettingsClicked: (id: String) -> Unit,
    onNativeLibsClicked: (libs: List<String>) -> Unit,
) {
    var appToUninstall: ExtendedApplicationData? by remember { mutableStateOf(null) }
    Box(modifier = Modifier.fillMaxSize()) {
        val listState = rememberLazyListState()
        var revealedCardId: String? by rememberSaveable { mutableStateOf(null) }
        val density = LocalDensity.current
        LazyColumn(
            state = listState,
            contentPadding =
                contentPaddingWithNavigationBar(additionalTop = CpuActionToolbarContentPadding),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(items = appList, key = { _, item -> item.packageName }) { index, item ->
                val isRevealed by remember { derivedStateOf { revealedCardId == item.packageName } }
                DraggableBox(
                    isRevealed = isRevealed,
                    onExpand = { revealedCardId = item.packageName },
                    onCollapse = {
                        if (revealedCardId == item.packageName) {
                            revealedCardId = null
                        }
                    },
                    actionRowOffset = with(density) { rowActionIconSize.toPx() * 2 },
                    actionRow = {
                        // Until it is revealed it's covered by the content
                        Row(
                            modifier =
                                if (isRevealed) Modifier else Modifier.clearAndSetSemantics {}
                        ) {
                            IconButton(
                                modifier = Modifier.requiredSize(rowActionIconSize),
                                onClick = { onAppSettingsClicked(item.packageName) },
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_settings),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    contentDescription = stringResource(Res.string.settings),
                                )
                            }
                            IconButton(
                                modifier = Modifier.requiredSize(rowActionIconSize),
                                onClick = { onAppUninstallClicked(item.packageName) },
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_thrash),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    contentDescription = stringResource(Res.string.apps_uninstall),
                                )
                            }
                        }
                    },
                    content = {
                        ApplicationItem(
                            appData = item,
                            isUninstalling = item.uninstallTarget in uninstallingTargets,
                            onAppClicked = onAppClicked,
                            onNativeLibsClicked = onNativeLibsClicked,
                            onUninstallClicked = { appToUninstall = item },
                            modifier =
                                if (hasExpandedAppManagement) {
                                    Modifier.applicationActions(
                                        onSettingsClicked = {
                                            onAppSettingsClicked(item.packageName)
                                        },
                                        onUninstallClicked = {
                                            onAppUninstallClicked(item.packageName)
                                        },
                                    )
                                } else {
                                    Modifier
                                },
                        )
                    },
                    enabled = hasExpandedAppManagement,
                    modifier = Modifier.animateItem(),
                )
                if (index < appList.lastIndex) {
                    CpuDivider(modifier = Modifier.padding(horizontal = spacingSmall))
                }
            }
        }
        VerticalScrollbar(
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            scrollState = listState,
        )
    }
    UninstallConfirmationDialog(
        appToUninstall = appToUninstall,
        onDismiss = { appToUninstall = null },
        onConfirm = { app ->
            app.uninstallTarget?.let { onDesktopAppUninstallClicked(it) }
            appToUninstall = null
        },
    )
}

/** Alternative for the swipe gesture, which isn't available for the accessibility services. */
@Composable
private fun Modifier.applicationActions(
    onSettingsClicked: () -> Unit,
    onUninstallClicked: () -> Unit,
): Modifier {
    val settingsLabel = stringResource(Res.string.settings)
    val uninstallLabel = stringResource(Res.string.apps_uninstall)
    return semantics {
        customActions =
            listOf(
                CustomAccessibilityAction(settingsLabel) {
                    onSettingsClicked()
                    true
                },
                CustomAccessibilityAction(uninstallLabel) {
                    onUninstallClicked()
                    true
                },
            )
    }
}

@Composable
private fun ApplicationItem(
    appData: ExtendedApplicationData,
    isUninstalling: Boolean,
    onAppClicked: (packageName: String) -> Unit,
    onNativeLibsClicked: (libs: List<String>) -> Unit,
    onUninstallClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val platformContext = LocalPlatformContext.current
    val iconRequest =
        remember(platformContext, appData.appIconUri) {
            ImageRequest.Builder(platformContext).data(appData.appIconUri).crossfade(true).build()
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .background(color = MaterialTheme.colorScheme.background)
                .clickable(onClick = dropUnlessResumed { onAppClicked(appData.packageName) })
                .padding(spacingSmall),
    ) {
        AsyncImage(
            model = iconRequest,
            contentDescription = null,
            modifier = Modifier.size(50.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            SelectionContainer {
                Column(modifier = Modifier.padding(horizontal = spacingXSmall)) {
                    Text(
                        text = appData.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = appData.displayIdentifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = appData.versionName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
        if (appData.hasNativeLibs) {
            Spacer(modifier = Modifier.size(spacingXSmall))
            IconButton(
                onClick = { onNativeLibsClicked(appData.nativeLibs) },
                modifier = Modifier.requiredSize(rowActionIconSize),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_cpp_logo),
                    contentDescription = stringResource(Res.string.native_libs),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(spacingSmall),
                )
            }
        }
        if (appData.hasUninstaller) {
            Spacer(modifier = Modifier.size(spacingXSmall))
            IconButton(
                onClick = onUninstallClicked,
                enabled = !isUninstalling,
                modifier = Modifier.requiredSize(rowActionIconSize),
            ) {
                if (isUninstalling) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.tertiaryFixed,
                    )
                } else {
                    Icon(
                        painter = painterResource(Res.drawable.ic_thrash),
                        contentDescription =
                            stringResource(
                                if (appData.uninstallTarget is UninstallTarget.MacBundle)
                                    Res.string.apps_move_to_trash
                                else Res.string.apps_uninstall
                            ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(spacingSmall),
                    )
                }
            }
        }
    }
}

@Composable
private fun NativeLibsDialog(
    isVisible: Boolean,
    nativeLibs: ImmutableList<String>,
    onDismissRequest: () -> Unit,
    onNativeLibNameClicked: (nativeLibraryName: String) -> Unit,
) {
    if (isVisible) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(text = stringResource(Res.string.native_libs)) },
            text = {
                LazyColumn {
                    items(nativeLibs) { item ->
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clickable(
                                        onClick = dropUnlessResumed { onNativeLibNameClicked(item) }
                                    )
                                    .padding(vertical = spacingMedium),
                        )
                    }
                }
            },
            confirmButton = {
                FilledButton(
                    text = stringResource(Res.string.ok),
                    onClick = onDismissRequest,
                )
            },
        )
    }
}

@Composable
private fun UninstallConfirmationDialog(
    appToUninstall: ExtendedApplicationData?,
    onDismiss: () -> Unit,
    onConfirm: (ExtendedApplicationData) -> Unit,
) {
    if (appToUninstall != null) {
        val isTrash = appToUninstall.uninstallTarget is UninstallTarget.MacBundle
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                    text =
                        stringResource(
                            if (isTrash) Res.string.apps_move_to_trash
                            else Res.string.apps_uninstall_confirm_title
                        )
                )
            },
            text = {
                Text(
                    text =
                        stringResource(
                            if (isTrash) Res.string.apps_move_to_trash_confirm_message
                            else Res.string.apps_uninstall_confirm_message,
                            appToUninstall.name,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                FilledButton(
                    text =
                        stringResource(
                            if (isTrash) Res.string.apps_move_to_trash
                            else Res.string.apps_uninstall
                        ),
                    onClick = { onConfirm(appToUninstall) },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    elevation = ButtonDefaults.elevatedButtonElevation(),
                )
            },
            dismissButton = {
                FilledButton(
                    text = stringResource(Res.string.cancel),
                    onClick = onDismiss,
                    elevation = ButtonDefaults.elevatedButtonElevation(),
                )
            },
        )
    }
}

object ApplicationsScreenTestData {
    const val SEARCH_TEST_TAG = "searchTextField"
}

@Composable expect fun registerUninstallListener(onRefresh: () -> Unit)

@Preview
@Composable
private fun ApplicationsScreenPreview() {
    CpuInfoTheme {
        ApplicationsScreen(
            uiState =
                ApplicationsViewModel.UiState(
                    applications = persistentListOf(previewAppData1, previewAppData2)
                ),
            onAppClicked = {},
            onRefreshApplications = {},
            onSnackbarDismissed = {},
            onNativeLibsDialogDismissed = {},
            onNativeLibNameClicked = {},
            onAppSettingsClicked = {},
            onAppUninstallClicked = {},
            onDesktopAppUninstallClicked = {},
            onNativeLibsClicked = {},
            onSystemAppsSwitched = {},
            onSortOrderChange = {},
            searchQuery = "",
            onSearchQueryChanged = {},
        )
    }
}

private val previewAppData1 =
    ExtendedApplicationData(
        name = "Cpu Info",
        packageName = "com.kgurgul.cpuinfo",
        versionName = "1.0.0",
        nativeLibs = emptyList(),
        hasNativeLibs = false,
        appIconUri = "https://avatars.githubusercontent.com/u/6407041?s=32&v=4",
    )

private val previewAppData2 =
    ExtendedApplicationData(
        name = "Cpu Info1 Cpu Info1 Cpu Info1 Cpu Info1",
        packageName = "com.kgurgul.cpuinfo1com.kgurgul.cpuinfo1com.kgurgul.cpuinfo1",
        versionName = "1.0.0",
        nativeLibs = emptyList(),
        hasNativeLibs = true,
        appIconUri = "https://avatars.githubusercontent.com/u/6407041?s=32&v=4",
    )
