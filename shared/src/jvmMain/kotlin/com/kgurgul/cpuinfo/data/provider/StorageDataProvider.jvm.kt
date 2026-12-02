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
package com.kgurgul.cpuinfo.data.provider

import com.kgurgul.cpuinfo.domain.model.StorageItem
import com.kgurgul.cpuinfo.domain.model.TextResource
import com.kgurgul.cpuinfo.shared.Res
import com.kgurgul.cpuinfo.shared.ic_hard_drive
import com.kgurgul.cpuinfo.utils.CpuLogger
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import oshi.SystemInfo
import oshi.software.os.OSFileStore

actual class StorageDataProvider actual constructor() : IStorageDataProvider, KoinComponent {

    private val systemInfo: SystemInfo by inject()

    actual override suspend fun getStorageInfo(): List<StorageItem> {
        val fileSystem = systemInfo.operatingSystem.fileSystem
        val localMounts = fileSystem.getFileStores(true).mapTo(HashSet()) { it.mount }
        val diskImageVolumes = getDiskImageVolumes()
        val volumes =
            fileSystem.fileStores
                .filter { it.totalSpace > 0 }
                .map { fileStore ->
                    fileStore.toVolumeInfo(
                        kind =
                            storageKind(
                                volume = fileStore.volume.orEmpty(),
                                type = fileStore.type.orEmpty(),
                                isLocal = fileStore.mount in localMounts,
                                isDiskImage =
                                    fileStore.volume.orEmpty().removePrefix("/dev/") in
                                        diskImageVolumes || fileStore.mount in diskImageVolumes,
                            )
                    )
                }
        return mergeSharedVolumes(volumes)
            .sortedWith(volumeOrder)
            .map { volume ->
                val label =
                    fileStoreLabel(
                        label = volume.label,
                        name = volume.name,
                        type = volume.type,
                        mount = volume.mount,
                    )
                StorageItem(
                    id = volume.mount.ifBlank { volume.uuid },
                    label = TextResource.Text(label.title),
                    iconDrawable = Res.drawable.ic_hard_drive,
                    storageTotal = volume.totalSpace,
                    storageUsed = volume.totalSpace - volume.usableSpace,
                    details = label.details,
                )
            }
            .distinctBy { it.id }
    }

    /**
     * Returns partition identifiers and mount points of disk images (e.g. mounted DMG files or
     * simulator runtimes on macOS), which are reported by OSHI like regular local volumes.
     */
    private fun getDiskImageVolumes(): Set<String> =
        try {
            systemInfo.hardware.diskStores
                .filter { it.model.equals(DISK_IMAGE_MODEL, ignoreCase = true) }
                .flatMap { disk -> disk.partitions }
                .flatMap { partition -> listOf(partition.identification, partition.mountPoint) }
                .filterTo(HashSet()) { it.isNotBlank() }
        } catch (e: Exception) {
            CpuLogger.w(e) { "Cannot read disk images" }
            emptySet()
        }

    private fun OSFileStore.toVolumeInfo(kind: StorageKind) =
        VolumeInfo(
            name = name.orEmpty(),
            label = label.orEmpty(),
            volume = volume.orEmpty(),
            mount = mount.orEmpty(),
            type = type.orEmpty(),
            options = options.orEmpty(),
            uuid = uuid.orEmpty(),
            totalSpace = totalSpace,
            usableSpace = usableSpace,
            kind = kind,
        )

    private companion object {
        const val DISK_IMAGE_MODEL = "Disk Image"
    }
}

/** Kinds of volumes in the order they are presented. */
internal enum class StorageKind {
    LocalDrive,
    DiskImage,
    Network,
    Virtual,
}

internal data class VolumeInfo(
    val name: String,
    val label: String,
    val volume: String,
    val mount: String,
    val type: String,
    val options: String,
    val uuid: String,
    val totalSpace: Long,
    val usableSpace: Long,
    val kind: StorageKind,
) {
    val isRoot: Boolean
        get() = mount == "/"

    /** macOS marks volumes hidden from Finder, e.g. system volumes, with the nobrowse option. */
    val isHidden: Boolean
        get() = options.split(',').any { it.trim() == "nobrowse" }

    val title: String
        get() = label.trim().ifEmpty { name.trim() }
}

private val LOOP_DEVICE = Regex("^/dev/loop\\d+$")
private val APFS_VOLUME = Regex("^/dev/(disk\\d+)s\\d+(s\\d+)?$")

internal fun storageKind(
    volume: String,
    type: String,
    isLocal: Boolean,
    isDiskImage: Boolean,
): StorageKind =
    when {
        !isLocal -> StorageKind.Network
        isDiskImage || LOOP_DEVICE.matches(volume) -> StorageKind.DiskImage
        volume.startsWith("/dev/") || volume.startsWith("\\\\?\\") -> StorageKind.LocalDrive
        type.equals("zfs", ignoreCase = true) -> StorageKind.LocalDrive
        else -> StorageKind.Virtual
    }

/**
 * Returns a key shared by volumes which use the same storage space, so they report identical usage:
 * APFS volumes of one container on macOS, or several mounts of one device (e.g. btrfs subvolumes or
 * bind mounts) on Linux.
 */
internal fun sharedStorageKey(volume: VolumeInfo): String {
    val apfsContainer = APFS_VOLUME.matchEntire(volume.volume)?.groupValues?.get(1)
    return when {
        volume.type.equals("apfs", ignoreCase = true) && apfsContainer != null ->
            "apfs:$apfsContainer:${volume.totalSpace}"
        volume.kind == StorageKind.LocalDrive && volume.volume.startsWith("/dev/") ->
            "device:${volume.volume}:${volume.totalSpace}"
        else -> "mount:${volume.mount.ifBlank { volume.uuid }}"
    }
}

/**
 * Replaces volumes sharing the same storage with a single one: the root volume if present, then one
 * visible in the file manager, then the first one by name.
 */
internal fun mergeSharedVolumes(volumes: List<VolumeInfo>): List<VolumeInfo> =
    volumes.groupBy(::sharedStorageKey).values.map { group ->
        group.minWith(
            compareBy<VolumeInfo>({ !it.isRoot }, { it.isHidden }, { it.title.lowercase() })
        )
    }

/** Local drives first with the root volume on top, then volumes visible in the file manager. */
internal val volumeOrder: Comparator<VolumeInfo> =
    compareBy(
        { it.kind },
        { !it.isRoot },
        { it.isHidden },
        { it.title.lowercase() },
        { it.mount },
    )

internal data class FileStoreLabel(val title: String, val details: String?)

/**
 * Builds a label with the volume name as the title and the remaining details (name, file system and
 * mount point) as a secondary line. OSHI often reports the same value for several fields (e.g.
 * label and name on macOS), so duplicates are skipped.
 */
internal fun fileStoreLabel(
    label: String?,
    name: String?,
    type: String?,
    mount: String?,
): FileStoreLabel {
    val title = label?.trim()?.takeIf { it.isNotEmpty() } ?: name?.trim().orEmpty()
    val details =
        listOf(name, type, mount)
            .mapNotNull { value -> value?.trim()?.takeIf { it.isNotEmpty() && it != title } }
            .distinct()
            .joinToString(separator = " • ")
            .takeIf { it.isNotEmpty() }
    return if (title.isEmpty()) {
        FileStoreLabel(title = details.orEmpty(), details = null)
    } else {
        FileStoreLabel(title = title, details = details)
    }
}
