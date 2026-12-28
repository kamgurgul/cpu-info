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
package com.kgurgul.cpuinfo.features.processes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kgurgul.cpuinfo.data.local.IUserPreferencesRepository
import com.kgurgul.cpuinfo.domain.model.ProcessItem
import com.kgurgul.cpuinfo.domain.model.sortOrderFromBoolean
import com.kgurgul.cpuinfo.domain.observable.ProcessesDataObservable
import com.kgurgul.cpuinfo.domain.result.FilterProcessesInteractor
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProcessesViewModel(
    processesDataObservable: ProcessesDataObservable,
    private val savedStateHandle: SavedStateHandle,
    private val userPreferencesRepository: IUserPreferencesRepository,
    private val filterProcessesInteractor: FilterProcessesInteractor,
) : ViewModel() {

    val searchQuery = savedStateHandle.getStateFlow(key = SEARCH_QUERY_KEY, initialValue = "")
    private val debouncedSearchQueryFlow = searchQuery.mapLatest { query ->
        if (query.isNotEmpty()) {
            delay(SEARCH_DEBOUNCE.milliseconds)
        }
        query
    }
    val uiStateFlow =
        userPreferencesRepository.userPreferencesFlow
            .flatMapLatest { userPreferences ->
                val isSortAscending = userPreferences.isProcessesSortingAscending
                val isSortByMemory = userPreferences.isProcessesSortingByMemory
                combine(
                    processesDataObservable.observe(
                        ProcessesDataObservable.Params(
                            sortOrder = sortOrderFromBoolean(isSortAscending),
                            sortByMemory = isSortByMemory,
                        )
                    ),
                    debouncedSearchQueryFlow,
                ) { processes, searchQuery ->
                    val filteredProcesses =
                        if (searchQuery.isEmpty()) {
                            processes
                        } else {
                            filterProcessesInteractor(
                                FilterProcessesInteractor.Params(
                                    processes = processes,
                                    searchQuery = searchQuery,
                                )
                            )
                        }
                    UiState(
                        isLoading = false,
                        processes = filteredProcesses.toImmutableList(),
                        isSortAscending = isSortAscending,
                        isSortByMemory = isSortByMemory,
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun onSortOrderChange(isAscending: Boolean) {
        viewModelScope.launch { userPreferencesRepository.setProcessesSortingOrder(isAscending) }
    }

    fun onSortByMemoryChange(isByMemory: Boolean) {
        viewModelScope.launch {
            // Start from the most useful order: the biggest processes or the alphabetical one
            userPreferencesRepository.setProcessesSortingOrder(isAscending = !isByMemory)
            userPreferencesRepository.setProcessesSortingByMemory(isByMemory)
        }
    }

    fun onSearchQueryChanged(query: String) {
        savedStateHandle[SEARCH_QUERY_KEY] = query
    }

    data class UiState(
        val isLoading: Boolean = true,
        val processes: ImmutableList<ProcessItem> = persistentListOf(),
        val isSortAscending: Boolean = true,
        val isSortByMemory: Boolean = false,
    )
}

private const val SEARCH_QUERY_KEY = "searchQuery"
private const val SEARCH_DEBOUNCE = 300L
