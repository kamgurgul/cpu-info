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
package com.kgurgul.cpuinfo.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val md_theme_light_primary = Color(0xFFE3ECF8)
val md_theme_light_onPrimary = Color(0xFF0F1B2D)
val md_theme_light_primaryContainer = Color(0xFFC5D6FF)
val md_theme_light_onPrimaryContainer = Color(0xFF001945)
val md_theme_light_secondary = Color(0xFF1A56DB)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFC5D6FF)
val md_theme_light_onSecondaryContainer = Color(0xFF001945)
val md_theme_light_tertiary = Color(0xFFD84315)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFFFFDAD6)
val md_theme_light_onTertiaryContainer = Color(0xFF410003)
val md_theme_light_tertiaryFixed = Color(0xFFD84315)
val md_theme_light_onTertiaryFixed = Color(0xFFFFFFFF)
val md_theme_light_error = Color(0xFFBA1A1A)
val md_theme_light_errorContainer = Color(0xFFFFDAD6)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_onErrorContainer = Color(0xFF410002)
val md_theme_light_background = Color(0xFFFDFBFF)
val md_theme_light_onBackground = Color(0xFF181C20)
val md_theme_light_surface = Color(0xFFFDFBFF)
val md_theme_light_onSurface = Color(0xFF181C20)
val md_theme_light_surfaceVariant = Color(0xFFE3E5EA)
val md_theme_light_onSurfaceVariant = Color(0xFF3A4046)
val md_theme_light_outline = Color(0xFF6A7177)
val md_theme_light_inverseOnSurface = Color(0xFFEFF1F6)
val md_theme_light_inverseSurface = Color(0xFF2D3135)
val md_theme_light_inversePrimary = Color(0xFFAEC6FF)
val md_theme_light_shadow = Color(0xFF000000)
val md_theme_light_surfaceTint = Color(0xFF0058CA)
val md_theme_light_outlineVariant = Color(0xFFD0D4DA)
val md_theme_light_scrim = Color(0xFF000000)
val surfaceDimLight = Color(0xFFD8DADF)
val surfaceBrightLight = Color(0xFFFDFBFF)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF5F6F8)
val surfaceContainerLight = Color(0xFFEFF1F4)
val surfaceContainerHighLight = Color(0xFFE7E9EE)
val surfaceContainerHighestLight = Color(0xFFDFE2E8)

val md_theme_dark_primary = Color(0xFF1E2430)
val md_theme_dark_onPrimary = Color(0xFFFFFFFF)
val md_theme_dark_primaryContainer = Color(0xFFAAAAAA)
val md_theme_dark_onPrimaryContainer = Color(0xFFFFFFFF)
val md_theme_dark_secondary = Color(0xFF1E65F3)
val md_theme_dark_onSecondary = Color(0xFFFFFFFF)
val md_theme_dark_secondaryContainer = Color(0xFF00429B)
val md_theme_dark_onSecondaryContainer = Color(0xFFD9E2FF)
val md_theme_dark_tertiary = Color(0xFFD32F2F)
val md_theme_dark_onTertiary = Color(0xFF680008)
val md_theme_dark_tertiaryContainer = Color(0xFF930010)
val md_theme_dark_onTertiaryContainer = Color(0xFFFFDAD6)
val md_theme_dark_tertiaryFixed = Color(0xFFD32F2F)
val md_theme_dark_onTertiaryFixed = Color(0xFFE4E5E7)
val md_theme_dark_error = Color(0xFFFFB4AB)
val md_theme_dark_errorContainer = Color(0xFF93000A)
val md_theme_dark_onError = Color(0xFF690005)
val md_theme_dark_onErrorContainer = Color(0xFFFFDAD6)
val md_theme_dark_background = Color(0xFF191C1D)
val md_theme_dark_onBackground = Color(0xFFE1E3E3)
val md_theme_dark_surface = Color(0xFF191C1D)
val md_theme_dark_onSurface = Color(0xFFE1E3E3)
val md_theme_dark_surfaceVariant = Color(0xFFE4E5E7)
val md_theme_dark_onSurfaceVariant = Color(0xFFBFC8CA)
val md_theme_dark_outline = Color(0xFF899294)
val md_theme_dark_inverseOnSurface = Color(0xFFEFF1F1)
val md_theme_dark_inverseSurface = Color(0xFF2E3132)
val md_theme_dark_inversePrimary = Color(0xFF006874)
val md_theme_dark_shadow = Color(0xFF000000)
val md_theme_dark_surfaceTint = Color(0xFF1976D2)
val md_theme_dark_outlineVariant = Color(0xE63F484A)
val md_theme_dark_scrim = Color(0xFF000000)
val surfaceDimDark = Color(0xFF0E1415)
val surfaceBrightDark = Color(0xFF343A3B)
val surfaceContainerLowestDark = Color(0xFF090F10)
val surfaceContainerLowDark = Color(0xFF171D1E)
val surfaceContainerDark = Color(0xFF1B2122)
val surfaceContainerHighDark = Color(0xFF252B2C)
val surfaceContainerHighestDark = Color(0xFF303637)

private val accentTextLight = Color(0xFFBF360C)
private val accentTextDark = Color(0xFFEF5350)

/**
 * Accent color for the texts. [ColorScheme.tertiaryFixed] is meant for the filled elements and its
 * contrast on [ColorScheme.surface] is too low (below 4.5:1) for the text.
 */
val ColorScheme.accentText: Color
    get() = if (surface.luminance() < 0.5f) accentTextDark else accentTextLight

val seed = Color(0xFF1C1C1C)

val lightPrimary = Color(0xE3, 0xEC, 0xF8)
val darkPrimary = Color(0x1E, 0x24, 0x30)
