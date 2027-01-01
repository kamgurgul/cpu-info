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

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kgurgul.cpuinfo.features.information.HIDDEN_PAGE_PAUSE_DELAY
import com.kgurgul.cpuinfo.features.information.InfoPage
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class InfoPageTest {

    @Test
    fun hiddenPageIsPausedAfterDelay() = runComposeUiTest {
        val parentLifecycleOwner =
            object : LifecycleOwner {
                override val lifecycle = LifecycleRegistry.createUnsafe(this)
            }
        val pagerState = PagerState { 2 }
        val pageLifecycles = mutableMapOf<Int, Lifecycle>()
        fun assertStates(vararg expected: Lifecycle.State) = runOnIdle {
            assertEquals(expected.toList(), listOf(0, 1).map { pageLifecycles[it]?.currentState })
        }
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides parentLifecycleOwner) {
                // Hidden page is always composed, like the prefetched ones
                HorizontalPager(state = pagerState, beyondViewportPageCount = 1) { page ->
                    InfoPage(pagerState = pagerState, page = page) {
                        pageLifecycles[page] = LocalLifecycleOwner.current.lifecycle
                    }
                }
            }
        }
        runOnIdle { parentLifecycleOwner.lifecycle.currentState = Lifecycle.State.RESUMED }

        // Both pages are able to load their data
        assertStates(Lifecycle.State.RESUMED, Lifecycle.State.RESUMED)
        mainClock.advanceTimeBy(HIDDEN_PAGE_PAUSE_DELAY)
        assertStates(Lifecycle.State.RESUMED, Lifecycle.State.CREATED)

        runOnIdle { pagerState.requestScrollToPage(1) }
        assertStates(Lifecycle.State.RESUMED, Lifecycle.State.RESUMED)
        mainClock.advanceTimeBy(HIDDEN_PAGE_PAUSE_DELAY)
        assertStates(Lifecycle.State.CREATED, Lifecycle.State.RESUMED)
    }
}
