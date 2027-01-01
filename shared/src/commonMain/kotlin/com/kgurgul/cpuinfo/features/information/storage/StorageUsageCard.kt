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

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kgurgul.cpuinfo.domain.model.StorageItem
import com.kgurgul.cpuinfo.domain.model.TextResource
import com.kgurgul.cpuinfo.domain.model.asString
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.baseline_folder_special_24
import com.kgurgul.cpuinfo.shared.baseline_sd_storage_24
import com.kgurgul.cpuinfo.shared.ic_hard_drive
import com.kgurgul.cpuinfo.shared.storage_available
import com.kgurgul.cpuinfo.shared.storage_system
import com.kgurgul.cpuinfo.shared.storage_total
import com.kgurgul.cpuinfo.shared.storage_usage_unavailable
import com.kgurgul.cpuinfo.shared.storage_used
import com.kgurgul.cpuinfo.ui.theme.CpuInfoTheme
import com.kgurgul.cpuinfo.ui.theme.spacingMedium
import com.kgurgul.cpuinfo.ui.theme.spacingSmall
import com.kgurgul.cpuinfo.ui.theme.spacingXSmall
import com.kgurgul.cpuinfo.utils.Utils
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Fraction of used space from which a volume is highlighted as almost full. */
internal const val ALMOST_FULL_THRESHOLD = 0.9f

/**
 * Card presenting a single storage volume: its name and details, used space as a percentage and a
 * bar, and a breakdown of system (when known), used, available and total space.
 */
@Composable
fun StorageUsageCard(storageItem: StorageItem, modifier: Modifier = Modifier) {
    val available = storageItem.storageAvailable
    val usedFraction = storageItem.usedFraction()
    val usedColor =
        if (usedFraction != null && usedFraction >= ALMOST_FULL_THRESHOLD) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.secondary
        }
    val availableColor = usedColor.copy(alpha = 0.24f)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        // Keeps the usage at the bottom, so it stays aligned when the card is stretched in a row
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(spacingMedium),
        ) {
            StorageHeader(storageItem = storageItem, hasUsage = usedFraction != null)
            Column(
                verticalArrangement = Arrangement.spacedBy(spacingSmall),
                modifier = Modifier.padding(top = spacingMedium),
            ) {
                if (usedFraction != null && available != null) {
                    val system = storageItem.storageSystemUsed
                    val systemColor = MaterialTheme.colorScheme.outline
                    StorageProgressBar(
                        progress = usedFraction,
                        systemProgress = storageItem.systemFraction(),
                        usedColor = usedColor,
                        systemColor = systemColor,
                        availableColor = availableColor,
                    )
                    val stats = buildList {
                        if (system != null) {
                            add(Triple(Res.string.storage_system, system, systemColor))
                        }
                        val used = storageItem.storageUsed - (system ?: 0)
                        add(Triple(Res.string.storage_used, used, usedColor))
                        add(Triple(Res.string.storage_available, available, availableColor))
                        add(Triple(Res.string.storage_total, storageItem.storageTotal, null))
                    }
                    // Four values don't fit in a single row on the narrow screens
                    stats.chunked(if (stats.size > 3) 2 else 3).forEach { rowStats ->
                        Row(horizontalArrangement = Arrangement.spacedBy(spacingSmall)) {
                            rowStats.forEach { (label, bytes, indicatorColor) ->
                                StorageStat(
                                    label = stringResource(label),
                                    value = Utils.humanReadableByteCount(bytes),
                                    indicatorColor = indicatorColor,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(Res.string.storage_usage_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageHeader(storageItem: StorageItem, hasUsage: Boolean) {
    val title = storageItem.label.asString().trim()
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(spacingMedium),
    ) {
        Icon(
            painter = painterResource(storageItem.iconDrawable),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier =
                Modifier.size(40.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                    )
                    .padding(spacingSmall),
        )
        Column(modifier = Modifier.weight(1f)) {
            if (title.isNotEmpty()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            storageItem.details?.let { details ->
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (hasUsage) {
            Text(
                text = formatUsedPercent(storageItem.storageUsed, storageItem.storageTotal),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun StorageProgressBar(
    progress: Float,
    systemProgress: Float,
    usedColor: Color,
    systemColor: Color,
    availableColor: Color,
) {
    val gapColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val animatedProgress by
        animateFloatAsState(
            targetValue = progress,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
            label = "__storageProgress",
        )
    LinearProgressIndicator(
        progress = { animatedProgress },
        color = usedColor,
        trackColor = availableColor,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
        modifier =
            // The same value is already presented as a text
            Modifier.fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .clearAndSetSemantics {}
                .drawWithContent {
                    drawContent()
                    if (systemProgress > 0f) {
                        // System space is a part of the used one, so it covers the start of the bar
                        val systemWidth = size.width * systemProgress
                        val gapWidth = 2.dp.toPx()
                        val isRtl = layoutDirection == LayoutDirection.Rtl
                        val systemStart = if (isRtl) size.width - systemWidth else 0f
                        val gapStart = if (isRtl) systemStart - gapWidth else systemWidth
                        drawRect(
                            color = systemColor,
                            topLeft = Offset(systemStart, 0f),
                            size = Size(systemWidth, size.height),
                        )
                        drawRect(
                            color = gapColor,
                            topLeft = Offset(gapStart, 0f),
                            size = Size(gapWidth, size.height),
                        )
                    }
                },
    )
}

@Composable
private fun StorageStat(
    label: String,
    value: String,
    indicatorColor: Color?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacingXSmall),
        ) {
            if (indicatorColor != null) {
                Box(modifier = Modifier.size(8.dp).background(indicatorColor, CircleShape))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Returns used space as a fraction of the total space or null when the usage is unknown. */
internal fun StorageItem.usedFraction(): Float? =
    if (storageAvailable == null) null else (storageUsed.toDouble() / storageTotal).toFloat()

/** Returns system space as a fraction of the total space or 0 when it is unknown. */
internal fun StorageItem.systemFraction(): Float =
    storageSystemUsed?.let { (it.toDouble() / storageTotal).toFloat() } ?: 0f

@Preview
@Composable
fun StorageUsageCardPreview() {
    CpuInfoTheme {
        Column(verticalArrangement = Arrangement.spacedBy(spacingSmall)) {
            StorageUsageCard(
                storageItem =
                    StorageItem(
                        id = "0",
                        label = TextResource.Text("Hardware"),
                        iconDrawable = Res.drawable.ic_hard_drive,
                        storageTotal = 500_000_000,
                        storageUsed = 20_180_000,
                        details = "apfs • /System/Volumes/Hardware",
                    )
            )
            StorageUsageCard(
                storageItem =
                    StorageItem(
                        id = "1",
                        label = TextResource.Text("Internal"),
                        iconDrawable = Res.drawable.baseline_folder_special_24,
                        storageTotal = 128_000_000_000,
                        storageUsed = 121_000_000_000,
                        storageSystem = 17_000_000_000,
                    )
            )
            StorageUsageCard(
                storageItem =
                    StorageItem(
                        id = "2",
                        label = TextResource.Text("SD card"),
                        iconDrawable = Res.drawable.baseline_sd_storage_24,
                        storageTotal = -1,
                        storageUsed = -1,
                    )
            )
        }
    }
}
