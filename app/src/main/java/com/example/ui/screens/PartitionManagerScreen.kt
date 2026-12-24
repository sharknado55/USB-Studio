package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.model.FileSystemType
import com.example.model.PartitionScheme
import com.example.model.UsbDriveDevice
import com.example.model.UsbPartition
import com.example.ui.Danger
import com.example.ui.Purple
import com.example.ui.components.Appear
import com.example.ui.components.Caption
import com.example.ui.components.Confirm
import com.example.ui.components.ConfirmCard
import com.example.ui.components.Entry
import com.example.ui.components.GrantUsb
import com.example.ui.components.Line
import com.example.ui.components.NamedChoice
import com.example.ui.components.NoDrive
import com.example.ui.components.Notice
import com.example.ui.components.Over
import com.example.ui.components.Panel
import com.example.ui.components.Pick
import com.example.ui.components.Screen
import com.example.ui.components.Sheet
import com.example.util.formatBytes
import dev.sharknado55.serenitykit.Group
import dev.sharknado55.serenitykit.Ink
import dev.sharknado55.serenitykit.Pill
import dev.sharknado55.serenitykit.Sign
import dev.sharknado55.serenitykit.Slider
import dev.sharknado55.serenitykit.Toggle
import dev.sharknado55.serenitykit.Type
import dev.sharknado55.serenitykit.Words

@Composable
fun PartitionManagerScreen(
    drive: UsbDriveDevice?,
    stagedScheme: PartitionScheme,
    stagedPartitions: List<UsbPartition>,
    hasUncommittedChanges: Boolean,
    onSelectScheme: (PartitionScheme) -> Unit,
    onCreatePartition: (unallocatedId: String, label: String, fs: FileSystemType, sizeMb: Long, bootable: Boolean) -> Unit,
    onDeletePartition: (String) -> Unit,
    onToggleBootFlag: (String) -> Unit,
    onResetChanges: () -> Unit,
    onCommitTable: () -> Unit,
    onMountSafVolume: () -> Unit,
    onScanUsbBus: () -> Unit,
    onBackToDrives: () -> Unit,
    onRequestUsbPermission: (UsbDriveDevice) -> Unit,
    isCurrentTab: Boolean,
) {
    BackHandler(isCurrentTab) { onBackToDrives() }
    if (drive == null) return NoDrive("partition_manager_empty_state", "Partitions", onMountSafVolume, onScanUsbBus)

    var filling by remember(drive.id) { mutableStateOf<UsbPartition?>(null) }
    // Whatever is asked about can't change behind the question: then it closes.
    var asking by remember(drive, stagedScheme, stagedPartitions) { mutableStateOf(false) }
    val volumes = stagedPartitions.filter { it.fileSystem != FileSystemType.UNALLOCATED }

    Screen(
        "partition_manager_screen", "Partitions",
        listOfNotNull(drive.name, formatBytes(drive.totalBytes).takeIf { drive.totalBytes > 0L }, if (volumes.size == 1) "1 volume" else "${volumes.size} volumes").joinToString(),
    ) {
        if (drive.supportsRawBlockIo && !drive.hasUsbPermission) item(key = "grant") {
            GrantUsb("Allow direct USB access to read and write the partition table of ${drive.name}.", "part_grant_usb_permission_button") { onRequestUsbPermission(drive) }
        } else if (!drive.supportsRawBlockIo) item(key = "direct") {
            Notice(Sign.Info, "Applying needs a direct USB connection", "The partition table lies in the first sectors of the drive. Folder access can't change it. Connect the drive over USB.")
        }
        item(key = "map") {
            Column {
                Appear(hasUncommittedChanges) {
                    Panel {
                        Line(Sign.Info, "Changes not written yet", "Nothing on the drive changes until you apply the new ${stagedScheme.name} table.")
                        Row(Modifier.padding(8.dp), Arrangement.spacedBy(10.dp)) {
                            Pill("Reset", Modifier.weight(1f).testTag("discard_partition_changes_button"), plain = true, onTap = onResetChanges)
                            Pill("Apply changes", Modifier.weight(1.45f).testTag("commit_partition_table_button"), strong = true, tint = Danger) { asking = true }
                        }
                    }
                }
                Group {
                    Map(stagedPartitions)
                    Caption("Partition scheme: GPT for modern UEFI, MBR for older BIOS")
                    NamedChoice("Partition scheme", "part_scheme", PartitionScheme.entries.map { it.name }, stagedScheme.ordinal) { onSelectScheme(PartitionScheme.entries[it]) }
                }
            }
        }
        items(stagedPartitions, key = { it.id }) { part ->
            Part(part, { filling = part }, { onToggleBootFlag(part.id) }) { onDeletePartition(part.id) }
        }
    }

    ConfirmCard(remember(asking) {
        if (!asking) null else Confirm(
            "Write the new partition table?",
            "Deleted partitions and their files are lost",
            "New partitions are formatted. This cannot be undone.",
            listOf(
                "Drive" to drive.name,
                "Capacity" to if (drive.totalBytes > 0L) formatBytes(drive.totalBytes) else "Unknown",
                "Serial" to drive.serialNumber,
                "Scheme" to "${drive.partitionScheme.name} to ${stagedScheme.name}",
                "Partitions" to volumes.joinToString { "${it.label} (${formatBytes(it.sizeBytes)})" }.ifEmpty { "None" },
            ),
            "Write table", "confirm_partition_commit_button",
        ) { asking = false; onCommitTable() }
    }) { asking = false }

    Over(filling, { filling = null }) { free ->
        NewPartition(free, { filling = null }) { label, fs, sizeMb, boot -> filling = null; onCreatePartition(free.id, label, fs, sizeMb, boot) }
    }
}

/** How the drive is divided, and what the colours stand for. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Map(parts: List<UsbPartition>) {
    val all = parts.sumOf { it.sizeBytes }.coerceAtLeast(1L).toFloat()
    Row(Modifier.fillMaxWidth().padding(10.dp, 10.dp, 10.dp, 6.dp).height(22.dp), Arrangement.spacedBy(4.dp)) {
        // Small ones stay wide enough to be seen.
        parts.forEach { Box(Modifier.weight((it.sizeBytes / all).coerceIn(0.06f, 1f)).fillMaxHeight().background(colour(it.fileSystem), CircleShape)) }
    }
    FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), Arrangement.spacedBy(18.dp), Arrangement.spacedBy(6.dp)) {
        parts.forEach { part ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(colour(part.fileSystem), CircleShape))
                Words(if (part.fileSystem == FileSystemType.UNALLOCATED) "Free" else part.label, Type.small, lines = 1)
                Words(formatBytes(part.sizeBytes), Type.small, color = Ink.soft, lines = 1)
            }
        }
    }
}

@Composable
private fun Part(part: UsbPartition, onFill: () -> Unit, onBoot: () -> Unit, onDelete: () -> Unit) {
    val free = part.fileSystem == FileSystemType.UNALLOCATED
    Panel(Modifier.testTag("partition_card_${part.index}")) {
        Line(
            null, if (free) "Free space" else part.label,
            if (free) formatBytes(part.sizeBytes) else "${part.fileSystem.label}, ${formatBytes(part.sizeBytes)}" + if (part.isBootable) ", bootable" else "",
        ) {
            Words("${part.index}", Type.small, color = Ink.soft)
            Box(Modifier.size(12.dp).background(colour(part.fileSystem), CircleShape))
        }
        Row(Modifier.padding(8.dp, 0.dp, 8.dp, 8.dp), Arrangement.spacedBy(10.dp)) {
            if (free) Pill("Create partition here", Modifier.weight(1f).testTag("allocate_part_${part.index}"), strong = true, onTap = onFill)
            else {
                Pill(if (part.isBootable) "Clear boot" else "Set boot", Modifier.weight(1f).testTag("toggle_boot_part_${part.index}"), plain = true, onTap = onBoot)
                Pill("Delete", Modifier.weight(1f).testTag("delete_part_${part.index}"), plain = true, onTap = onDelete)
            }
        }
    }
}

@Composable
private fun NewPartition(free: UsbPartition, onClose: () -> Unit, onCreate: (label: String, fs: FileSystemType, sizeMb: Long, bootable: Boolean) -> Unit) {
    // Free space is the sector count; never offer more than that.
    val most = (free.sectorCount * 512L / (1024L * 1024L)).coerceAtLeast(34L)
    var label by remember { mutableStateOf("") }
    var fs by remember { mutableStateOf(FileSystemType.FAT32) }
    var share by remember { mutableIntStateOf(100) }
    var bootable by remember { mutableStateOf(false) }
    fun megabytes(percent: Int) = (most * (percent / 100f)).toLong().coerceIn(34L, most)

    Sheet("New partition", "new_partition_dialog", foot = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill("Cancel", Modifier.weight(1f), onTap = onClose)
            Pill("Create", Modifier.weight(1f).testTag("confirm_new_partition_button"), strong = true) { onCreate(label, fs, megabytes(share), bootable) }
        }
    }) {
        Words("${formatBytes(free.sizeBytes)} free", Type.small, color = Ink.soft)
        Entry("Volume name", label, "DATA_VOL", "new_partition_label_input", capitals = KeyboardCapitalization.Characters) { label = it.take(11).uppercase() }
        Slider("Size", share, 10..100, "%", { formatBytes(megabytes(it) * 1024L * 1024L) }) { share = it }
        Caption("File system")
        // Only file systems with a complete, mountable writer are offered.
        FileSystemType.entries.filter { it.canFormat }.forEach { Pick(it.label, it.maxFileSizeLabel, it == fs, "new_partition_fs_${it.label}") { fs = it } }
        Toggle("Bootable", "", bootable) { bootable = it }
    }
}

private fun colour(fs: FileSystemType) = when (fs) {
    FileSystemType.FAT32 -> Purple
    FileSystemType.EXFAT -> Color(0xFF8FB4FF)
    FileSystemType.EXT4 -> Color(0xFF7FE0D0)
    FileSystemType.NTFS -> Color(0xFFFFC9A3)
    FileSystemType.ISO9660 -> Color(0xFFFF9EC4)
    FileSystemType.UNALLOCATED -> Color.White.copy(alpha = 0.3f)
}
