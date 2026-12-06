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
package com.kgurgul.cpuinfo.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kgurgul.cpuinfo.features.applications.ApplicationsScreenTestData
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.search
import com.kgurgul.cpuinfo.shared.search_clear
import com.kgurgul.cpuinfo.shared.search_close
import org.jetbrains.compose.resources.stringResource

/**
 * @param searchQuery initial query. Afterwards the field owns its text and reports every change via
 *   [onSearchQueryChanged].
 */
@Composable
fun CpuSearchTextField(
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onSearchClosed: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIconAlpha: Float = 1f,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchState = rememberObservedTextFieldState(searchQuery, onSearchQueryChanged)

    val onSearchExplicitlyTriggered: () -> Unit = { keyboardController?.hide() }

    CpuTextField(
        state = searchState,
        colors =
            TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.onSurface,
            ),
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(Res.string.search),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
        },
        trailingIcon = {
            val hasQuery = searchState.text.isNotEmpty()
            IconButton(
                onClick = {
                    if (hasQuery) {
                        searchState.clearText()
                    } else {
                        onSearchClosed()
                    }
                },
                enabled = trailingIconAlpha > 0.5f,
                modifier = Modifier.size(40.dp).graphicsLayer { alpha = trailingIconAlpha },
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription =
                        if (hasQuery) {
                            stringResource(Res.string.search_clear)
                        } else {
                            stringResource(Res.string.search_close)
                        },
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        inputTransformation = NoLineBreaksInputTransformation,
        modifier =
            modifier
                .fillMaxWidth()
                .height(40.dp)
                .focusRequester(focusRequester)
                .onKeyEvent {
                    if (it.key == Key.Enter) {
                        if (searchState.text.isBlank()) return@onKeyEvent false
                        onSearchExplicitlyTriggered()
                        true
                    } else {
                        false
                    }
                }
                .testTag(ApplicationsScreenTestData.SEARCH_TEST_TAG),
        shape = RoundedCornerShape(32.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { if (searchState.text.isNotBlank()) onSearchExplicitlyTriggered() },
        lineLimits = TextFieldLineLimits.SingleLine,
        minHeight = 40.dp,
    )
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}
