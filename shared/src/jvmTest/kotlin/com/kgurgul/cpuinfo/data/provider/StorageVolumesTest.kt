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

import kotlin.test.Test
import kotlin.test.assertEquals

class StorageVolumesTest {

    @Test
    fun classifiesVolumes() {
        assertEquals(StorageKind.LocalDrive, kind(volume = "/dev/disk3s3s1", type = "apfs"))
        assertEquals(StorageKind.LocalDrive, kind(volume = "/dev/nvme0n1p2", type = "ext4"))
        assertEquals(StorageKind.LocalDrive, kind(volume = "\\\\?\\Volume{1234}\\", type = "NTFS"))
        assertEquals(StorageKind.LocalDrive, kind(volume = "rpool/ROOT/ubuntu", type = "zfs"))
        assertEquals(
            StorageKind.DiskImage,
            kind(volume = "/dev/disk5s1", type = "apfs", isDiskImage = true),
        )
        assertEquals(StorageKind.DiskImage, kind(volume = "/dev/loop3", type = "squashfs"))
        assertEquals(
            StorageKind.Network,
            kind(volume = "//server/share", type = "smbfs", isLocal = false),
        )
        assertEquals(StorageKind.Virtual, kind(volume = "devices", type = "devicefs"))
        assertEquals(StorageKind.Virtual, kind(volume = "tmpfs", type = "tmpfs"))
    }

    @Test
    fun mergesApfsVolumesOfOneContainerAndSortsLocalDrivesFirst() {
        val volumes =
            listOf(
                macVolume("Macintosh HD", "/dev/disk3s3s1", "/", MAIN, browsable = true),
                macVolume("VM", "/dev/disk3s6", "/System/Volumes/VM", MAIN),
                macVolume("Preboot", "/dev/disk3s4", "/System/Volumes/Preboot", MAIN),
                macVolume("Update", "/dev/disk3s2", "/System/Volumes/Update", MAIN),
                macVolume("xART", "/dev/disk1s2", "/System/Volumes/xarts", SYSTEM),
                macVolume("iSCPreboot", "/dev/disk1s1", "/System/Volumes/iSCPreboot", SYSTEM),
                macVolume("Hardware", "/dev/disk1s3", "/System/Volumes/Hardware", SYSTEM),
                macVolume("Macintosh HD - Data", "/dev/disk3s1", "/System/Volumes/Data", MAIN),
                macVolume("Recovery", "/dev/disk3s5", "/Volumes/Recovery", MAIN),
                macVolume(
                    "iOS 27.2 Simulator",
                    "/dev/disk7s1",
                    "/private/var/run/mnt/iOS_27_2",
                    total = 19_069_403_136,
                    kind = StorageKind.DiskImage,
                ),
                macVolume(
                    "iOS 26.5 Simulator",
                    "/dev/disk11s1",
                    "/Library/Developer/CoreSimulator/Volumes/iOS_23F77",
                    total = 18_083_741_696,
                    kind = StorageKind.DiskImage,
                ),
                macVolume(
                    "DeviceFS",
                    "devices -- file:///Users/user/Library/Containers/CoreDevice/Data/",
                    "/Users/user/Library/Developer/CoreDevice/DeviceFS",
                    total = 1_099_511_627_776,
                    type = "devicefs",
                    kind = StorageKind.Virtual,
                ),
                macVolume(
                    "Backup",
                    "/dev/disk20s1",
                    "/Volumes/Backup",
                    2_000_000,
                    browsable = true,
                ),
            )

        val result = mergeSharedVolumes(volumes).sortedWith(volumeOrder).map { it.title }

        assertEquals(
            listOf(
                "Macintosh HD",
                "Backup",
                "Hardware",
                "iOS 26.5 Simulator",
                "iOS 27.2 Simulator",
                "DeviceFS",
            ),
            result,
        )
    }

    @Test
    fun mergesMountsOfOneDevice() {
        val volumes =
            listOf(
                linuxVolume(volume = "/dev/nvme0n1p2", mount = "/home", type = "btrfs"),
                linuxVolume(volume = "/dev/nvme0n1p2", mount = "/", type = "btrfs"),
                linuxVolume(volume = "/dev/nvme0n1p1", mount = "/boot", type = "vfat"),
            )

        val result = mergeSharedVolumes(volumes).sortedWith(volumeOrder).map { it.mount }

        assertEquals(listOf("/", "/boot"), result)
    }

    @Test
    fun keepsPartitionsOfOneDiskSeparate() {
        val volumes =
            listOf(
                macVolume("First", "/dev/disk4s1", "/Volumes/First", 100, type = "exfat"),
                macVolume("Second", "/dev/disk4s2", "/Volumes/Second", 100, type = "hfs"),
            )

        assertEquals(2, mergeSharedVolumes(volumes).size)
    }

    private fun kind(
        volume: String,
        type: String,
        isLocal: Boolean = true,
        isDiskImage: Boolean = false,
    ) = storageKind(volume = volume, type = type, isLocal = isLocal, isDiskImage = isDiskImage)

    private fun macVolume(
        name: String,
        volume: String,
        mount: String,
        total: Long,
        browsable: Boolean = false,
        type: String = "apfs",
        kind: StorageKind = StorageKind.LocalDrive,
    ) =
        VolumeInfo(
            name = name,
            label = name,
            volume = volume,
            mount = mount,
            type = type,
            options = if (browsable) "rw,local,journaled" else "rw,local,journaled,nobrowse",
            uuid = "",
            totalSpace = total,
            usableSpace = total / 20,
            kind = kind,
        )

    private fun linuxVolume(volume: String, mount: String, type: String) =
        VolumeInfo(
            name = volume,
            label = "",
            volume = volume,
            mount = mount,
            type = type,
            options = "rw,relatime",
            uuid = "",
            totalSpace = 1_000,
            usableSpace = 400,
            kind = StorageKind.LocalDrive,
        )

    private companion object {
        const val MAIN = 494_384_795_648
        const val SYSTEM = 524_288_000L
    }
}
