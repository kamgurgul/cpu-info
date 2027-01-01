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
package com.kgurgul.cpuinfo.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.kgurgul.cpuinfo.domain.model.ExtendedApplicationData
import com.kgurgul.cpuinfo.features.applications.ApplicationsScreen
import com.kgurgul.cpuinfo.features.applications.ApplicationsViewModel
import com.kgurgul.cpuinfo.features.information.base.ExpandableInformationRow
import com.kgurgul.cpuinfo.features.information.base.InformationRow
import com.kgurgul.cpuinfo.features.settings.SettingsScreen
import com.kgurgul.cpuinfo.features.settings.SettingsViewModel
import com.kgurgul.cpuinfo.ui.components.CpuProgressBar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalTestApi::class)
class AccessibilityTest {

    @Test
    fun informationRowIsSingleElement() = runComposeUiTest {
        setContent { InformationRow(title = "Cores", value = "8", isLastItem = false) }

        onNodeWithText("Cores").assertTextEquals("Cores", "8").assert(isHeading().not())
    }

    @Test
    fun informationRowWithoutValueIsHeading() = runComposeUiTest {
        setContent { InformationRow(title = "Battery", value = "", isLastItem = false) }

        onNodeWithText("Battery").assert(isHeading())
    }

    @Test
    fun expandableRowReportsItsState() = runComposeUiTest {
        var clicks = 0
        setContent {
            ExpandableInformationRow(
                title = "Features",
                value = "",
                isExpanded = false,
                isLastItem = true,
                onClick = { clicks++ },
            )
        }

        onNodeWithText("Features")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Collapse))
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun progressBarIsSingleElementWithTargetValue() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { CpuProgressBar(progress = .5f, label = "CPU 0", minMaxValues = "0" to "2") }

        // Animation didn't start, but its final value is already available
        onNodeWithText("CPU 0")
            .assertTextEquals("CPU 0", "0", "2")
            .assert(hasProgressBarRangeInfo(ProgressBarRangeInfo(.5f, 0f..1f)))
    }

    @Test
    fun applicationActionsAreAvailableWithoutSwipe() = runComposeUiTest {
        val clicked = mutableListOf<String>()
        setContent {
            Applications(
                onAppSettingsClicked = { clicked += "settings $it" },
                onAppUninstallClicked = { clicked += "uninstall $it" },
            )
        }

        val actions =
            onNodeWithText(application.name)
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
        assertEquals(listOf("Settings", "Uninstall"), actions.map { it.label })
        val results = runOnIdle { actions.map { it.action() } }
        assertEquals(listOf(true, true), results)
        assertEquals(
            listOf("settings ${application.packageName}", "uninstall ${application.packageName}"),
            clicked,
        )
        // Buttons covered by the collapsed row
        onNodeWithContentDescription("Uninstall").assertDoesNotExist()
    }

    @Test
    fun applicationsMenuItemsReportTheirState() = runComposeUiTest {
        setContent { Applications() }
        onNodeWithContentDescription("Menu").performClick()

        onNodeWithText("Show system apps")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ToggleableState,
                    ToggleableState.On,
                )
            )
        onNodeWithText("Sort order")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Ascending"))
    }

    @Test
    fun settingsDialogOptionsAreRadioButtons() = runComposeUiTest {
        setContent {
            SettingsScreen(
                uiState = SettingsViewModel.UiState(),
                onTemperatureOptionClicked = {},
                onThemeOptionClicked = {},
                onLicensesClicked = {},
            )
        }
        onNodeWithText("General").assert(isHeading())
        onNodeWithText("Temperature unit").performClick()

        onNodeWithText("\u00B0F")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    private val application =
        ExtendedApplicationData(
            name = "Test app",
            packageName = "com.test.app",
            versionName = "1.0.0",
            nativeLibs = emptyList(),
            hasNativeLibs = false,
            appIconUri = "",
        )

    @Composable
    private fun Applications(
        onAppSettingsClicked: (String) -> Unit = {},
        onAppUninstallClicked: (String) -> Unit = {},
    ) {
        ApplicationsScreen(
            uiState =
                ApplicationsViewModel.UiState(
                    isLoading = false,
                    withSystemApps = true,
                    hasSystemAppsFiltering = true,
                    hasExpandedAppManagement = true,
                    isSortAscending = true,
                    applications = persistentListOf(application),
                ),
            onAppClicked = {},
            onRefreshApplications = {},
            onSnackbarDismissed = {},
            onNativeLibsDialogDismissed = {},
            onNativeLibNameClicked = {},
            onAppSettingsClicked = onAppSettingsClicked,
            onAppUninstallClicked = onAppUninstallClicked,
            onDesktopAppUninstallClicked = {},
            onNativeLibsClicked = {},
            onSystemAppsSwitched = {},
            onSortOrderChange = {},
            searchQuery = "",
            onSearchQueryChanged = {},
        )
    }
}
