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

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kgurgul.cpuinfo.ui.theme.CpuInfoTheme
import com.kgurgul.cpuinfo.ui.theme.spacingSmall
import com.kgurgul.cpuinfo.ui.theme.spacingXSmall
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * Progress with the optional label and range. For the accessibility services everything is
 * presented as a single element.
 *
 * @param progress value from 0 to 1 or [Float.NaN] when it is unknown, then the bar is empty
 */
@Composable
fun CpuProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
    minMaxValues: Pair<String, String>? = null,
    prefixImageRes: DrawableResource? = null,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    progressColor: Color = MaterialTheme.colorScheme.tertiaryFixed,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    progressHeight: Dp = 16.dp,
    titleTextStyle: TextStyle = MaterialTheme.typography.titleSmall,
) {
    Column(
        modifier =
            modifier.semantics(mergeDescendants = true) {
                if (!progress.isNaN()) {
                    progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                }
            }
    ) {
        if (label != null) {
            Text(text = label, style = titleTextStyle, color = textColor)
            Spacer(modifier = Modifier.requiredSize(spacingSmall))
        }
        Box(
            modifier =
                Modifier.background(color = backgroundColor, shape = MaterialTheme.shapes.small)
                    .padding(spacingXSmall)
        ) {
            var currentProgress by rememberSaveable { mutableFloatStateOf(0f) }
            val progressAnimation by
                animateFloatAsState(
                    targetValue = currentProgress,
                    animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                    label = "__progressAnimation",
                )
            Row {
                prefixImageRes?.let {
                    Icon(
                        painter = painterResource(it),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier =
                            Modifier.requiredSize(progressHeight)
                                .background(
                                    color = MaterialTheme.colorScheme.inverseSurface,
                                    shape =
                                        MaterialTheme.shapes.small.copy(
                                            topEnd = ZeroCornerSize,
                                            bottomEnd = ZeroCornerSize,
                                        ),
                                )
                                .padding(spacingSmall),
                    )
                }
                val strokeCap =
                    if (prefixImageRes != null) {
                        StrokeCap.Butt
                    } else {
                        StrokeCap.Round
                    }
                LinearProgressIndicator(
                    progress = { progressAnimation },
                    color = progressColor,
                    trackColor = Color.Unspecified,
                    strokeCap = strokeCap,
                    drawStopIndicator = {},
                    // Its semantics is changed with every frame of the animation
                    modifier =
                        Modifier.fillMaxWidth()
                            .requiredHeight(progressHeight)
                            .clearAndSetSemantics {},
                )
                LaunchedEffect(progress) {
                    currentProgress = if (progress.isNaN()) 0.0f else progress
                }
            }
        }
        minMaxValues?.let {
            Spacer(modifier = Modifier.requiredSize(spacingXSmall))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = it.first, style = MaterialTheme.typography.bodySmall, color = textColor)
                Text(
                    text = it.second,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                )
            }
        }
    }
}

@Preview
@Composable
fun CpuProgressBarPreview() {
    CpuInfoTheme {
        CpuProgressBar(
            label = "Label",
            progress = 0.1f,
            minMaxValues = "Min" to "Max",
            prefixImageRes = null,
        )
    }
}
