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
package com.kgurgul.cpuinfo.domain.model

import org.jetbrains.compose.resources.DrawableResource

data class StorageItem(
    val id: String,
    val label: TextResource,
    val iconDrawable: DrawableResource,
    val storageTotal: Long,
    val storageUsed: Long,
    /** Optional secondary information about the volume, e.g. its file system and mount point. */
    val details: String? = null,
    /**
     * Part of [storageUsed] which isn't available for user data, e.g. system partitions. Null when
     * it is unknown.
     */
    val storageSystem: Long? = null,
) {
    val storageAvailable: Long?
        get() =
            if (storageTotal > 0 && storageUsed in 0..storageTotal) storageTotal - storageUsed
            else null

    /** [storageSystem] or null when it is empty or inconsistent with the other values. */
    val storageSystemUsed: Long?
        get() = storageSystem?.takeIf { storageAvailable != null && it in 1..storageUsed }
}
