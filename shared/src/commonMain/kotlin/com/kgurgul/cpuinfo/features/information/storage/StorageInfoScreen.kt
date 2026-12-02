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
package com.kgurgul.cpuinfo.features.information.storage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgurgul.cpuinfo.domain.model.StorageItem
import com.kgurgul.cpuinfo.domain.model.TextResource
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.baseline_folder_special_24
import com.kgurgul.cpuinfo.ui.components.CpuPullToRefreshBox
import com.kgurgul.cpuinfo.ui.components.VerticalScrollbar
import com.kgurgul.cpuinfo.ui.theme.CpuInfoTheme
import com.kgurgul.cpuinfo.ui.theme.spacingSmall
import com.kgurgul.cpuinfo.utils.navigation.contentPaddingWithNavigationBar
import kotlinx.collections.immutable.persistentListOf
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StorageInfoScreen(viewModel: StorageInfoViewModel = koinViewModel()) {
    registerStorageMountingListener(viewModel::onRefreshStorage)
    val uiState by viewModel.uiStateFlow.collectAsStateWithLifecycle()
    StorageInfoScreen(uiState = uiState)
}

@Composable
fun StorageInfoScreen(uiState: StorageInfoViewModel.UiState) {
    CpuPullToRefreshBox(
        isRefreshing = uiState.isInitializing,
        onRefresh = {},
        enabled = false,
        modifier = Modifier.fillMaxSize(),
    ) {
        val listState = rememberLazyListState()
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // Cards are laid out in rows, so cards in one row can share the height of the tallest
            // one. The row width is reduced by the horizontal content padding on both sides.
            val rowWidth = maxWidth - spacingSmall * 2
            val columns =
                ((rowWidth + spacingSmall) / (minCardWidth + spacingSmall)).toInt().coerceAtLeast(1)
            val rows =
                remember(uiState.storageItems, columns) { uiState.storageItems.chunked(columns) }
            LazyColumn(
                contentPadding = contentPaddingWithNavigationBar(spacingSmall),
                verticalArrangement = Arrangement.spacedBy(spacingSmall),
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(rows, key = { row -> row.joinToString(separator = "|") { it.id } }) { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacingSmall),
                        modifier = Modifier.height(IntrinsicSize.Max),
                    ) {
                        row.forEach { storageItem ->
                            StorageUsageCard(
                                storageItem = storageItem,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
        VerticalScrollbar(
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            scrollState = listState,
        )
    }
}

private val minCardWidth = 320.dp

@Composable expect fun registerStorageMountingListener(onRefresh: () -> Unit)

@Preview
@Composable
fun StorageInfoScreenPreview() {
    CpuInfoTheme {
        StorageInfoScreen(
            uiState =
                StorageInfoViewModel.UiState(
                    storageItems =
                        persistentListOf(
                            StorageItem(
                                id = "0",
                                label = TextResource.Text("Internal"),
                                iconDrawable = Res.drawable.baseline_folder_special_24,
                                storageTotal = 100,
                                storageUsed = 50,
                                details = "apfs • /",
                            )
                        )
                )
        )
    }
}
