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
package com.kgurgul.cpuinfo.utils

import java.text.Collator
import java.text.Normalizer
import java.util.Locale
import okio.Path
import okio.Path.Companion.toPath

/** Creating a collator is expensive and it is needed for every comparison during the sorting. */
private class LocaleCollator(val locale: Locale) {
    val collator: Collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
}

// Collator is not thread safe
private val threadLocalCollator = ThreadLocal<LocaleCollator>()

actual fun smartCompare(a: String, b: String): Int {
    val locale = Locale.getDefault()
    val localeCollator =
        threadLocalCollator.get()?.takeIf { it.locale == locale }
            ?: LocaleCollator(locale).also { threadLocalCollator.set(it) }
    return localeCollator.collator.compare(a.lowercase(), b.lowercase())
}

actual fun String.normalize(): String {
    return Normalizer.normalize(this, Normalizer.Form.NFD)
}

fun getAppConfigPath(appName: String): String {
    val os = System.getProperty("os.name").lowercase()
    val appNamePath = appName.toPath()
    val configPath =
        when {
            os.startsWith("windows") -> {
                val dir = getLocalAppDataPath() ?: "/".toPath()
                dir / appNamePath
            }

            os.contains("os x") -> {
                getHomePath() / "Library/Preferences".toPath() / appNamePath
            }

            else -> {
                val dir = getXdgConfigPath() ?: (getHomePath() / ".config".toPath())
                dir / appNamePath
            }
        }
    return configPath.toString()
}

private fun getHomePath() = System.getProperty("user.home").toPath()

private fun getXdgConfigPath() = System.getenv("XDG_CONFIG_HOME")?.toPath()

private fun getLocalAppDataPath() = System.getenv("LOCALAPPDATA")?.toPath()

fun getCachePath(): Path {
    val osName = System.getProperty("os.name").lowercase()
    return when {
        osName.contains("mac") -> getHomePath() / "Library/Caches/CPU-Info".toPath()
        osName.contains("windows") ->
            (getLocalAppDataPath() ?: getHomePath()) / "CPU-Info/cache".toPath()
        else -> getHomePath() / ".cache/CPU-Info".toPath()
    }
}
