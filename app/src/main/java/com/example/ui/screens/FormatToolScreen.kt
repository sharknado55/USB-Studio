package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.model.FileSystemType
import com.example.model.FormatOperationStatus
import com.example.model.PartitionScheme
import com.example.model.UsbDriveDevice
import com.example.ui.components.Appear
import com.example.ui.components.Caption
import com.example.ui.components.Confirm
import com.example.ui.components.ConfirmCard
import com.example.ui.components.Entry
import com.example.ui.components.GrantUsb
import com.example.ui.components.MainPill
import com.example.ui.components.NamedChoice
import com.example.ui.components.NoDrive
import com.example.ui.components.Notice
import com.example.ui.components.Pick
import com.example.ui.components.Progress
import com.example.ui.components.Screen
import com.example.ui.components.WarnSign
import com.example.ui.components.Warning
import com.example.util.formatBytes
import dev.sharknado55.serenitykit.Group
import dev.sharknado55.serenitykit.Sign
import dev.sharknado55.serenitykit.Toggle

@Composable
fun FormatToolScreen(
    drive: UsbDriveDevice?,
    volumeLabel: String,
    selectedFileSystem: FileSystemType,
    selectedScheme: PartitionScheme,
    quickFormat: Boolean,
    wipeFullDrive: Boolean,
    targetPartitionId: String?,
    formatStatus: FormatOperationStatus,
    onUpdateConfig: (
        label: String?,
        fs: FileSystemType?,
        cluster: Int?,
        scheme: PartitionScheme?,
        quick: Boolean?,
        wipeFull: Boolean?,
        partId: String?
    ) -> Unit,
    onExecuteFormat: () -> Unit,
    onMountSafVolume: () -> Unit,
    onScanUsbBus: () -> Unit,
    onBackToDrives: () -> Unit,
    onRequestUsbPermission: (UsbDriveDevice) -> Unit,
    isCurrentTab: Boolean,
) {
    BackHandler(isCurrentTab) { onBackToDrives() }
    if (drive == null) return NoDrive("format_tool_empty_state", "Format", onMountSafVolume, onScanUsbBus)

    val raw = drive.supportsRawBlockIo
    val system = selectedFileSystem.label
    // Whatever is asked about can't change behind the question: then it closes.
    var asking by remember(drive, volumeLabel, selectedFileSystem, selectedScheme, wipeFullDrive, targetPartitionId) { mutableStateOf(false) }

    Screen("format_tool_screen", "Format", if (drive.totalBytes > 0L) "${drive.name}, ${formatBytes(drive.totalBytes)}" else drive.name) {
        if (raw && !drive.hasUsbPermission) item(key = "grant") {
            GrantUsb("Allow direct USB access, so USB Studio can write a new partition table and a $system file system to ${drive.name}.", "format_grant_usb_permission_button") { onRequestUsbPermission(drive) }
        } else if (!raw) item(key = "folder") {
            Notice(Sign.Info, "Opened with folder access", "This way all files and folders on ${drive.name} can be erased, but the partition table and the file system stay as they are. Connect the drive over USB for a full format.")
        }
        if (raw) {
            item(key = "name") {
                Entry("Volume name", volumeLabel, "VOLUME_NAME", "format_label_input", capitals = KeyboardCapitalization.Characters) {
                    onUpdateConfig(it.take(11).uppercase(), null, null, null, null, null, null)
                }
            }
            item(key = "how") {
                Group {
                    Caption("File system")
                    // Only file systems with a complete, mountable writer are offered.
                    FileSystemType.entries.filter { it.canFormat }.forEach { fs ->
                        Pick(fs.label, "${fs.maxFileSizeLabel}. ${fs.description}", fs == selectedFileSystem, "fs_chip_${fs.label}") {
                            onUpdateConfig(null, fs, null, null, null, null, null)
                        }
                    }
                    Caption("Partition scheme: GPT for modern UEFI, MBR for older BIOS")
                    NamedChoice("Partition scheme", "scheme_choice", PartitionScheme.entries.map { it.name }, selectedScheme.ordinal) {
                        onUpdateConfig(null, null, null, PartitionScheme.entries[it], null, null, null)
                    }
                    Toggle(
                        "Quick format",
                        if (quickFormat) "Clears the partition table and writes a fresh file system"
                        else "First overwrites the MBR, GPT, backup GPT and FAT header sectors with zeros",
                        quickFormat,
                    ) { onUpdateConfig(null, null, null, null, it, null, null) }
                }
            }
        }
        item(key = "format") {
            Column {
                Appear(formatStatus.errorMessage != null) { Notice(WarnSign, "Format failed", formatStatus.errorMessage.orEmpty()) }
                Appear(formatStatus.isRunning || formatStatus.completedVolumeUuid != null) {
                    Progress(if (formatStatus.isRunning) "Formatting" else "Complete", formatStatus.stepDescription, "${(formatStatus.progress * 100).toInt()}%", formatStatus.progress)
                }
                Warning(
                    "All data on ${drive.name} will be erased",
                    if (raw) "Back up important files before formatting as $system." else "All files and folders in this volume will be permanently deleted.",
                    Modifier.padding(bottom = 12.dp),
                )
                MainPill(
                    if (raw) "Format as $system" else "Erase all files", "arm_format_button",
                    enabled = !formatStatus.isRunning && (!raw || drive.hasUsbPermission), red = true,
                ) { asking = true }
            }
        }
    }

    val target = drive.partitions.find { it.id == targetPartitionId }
    val whole = !raw || wipeFullDrive || target == null
    ConfirmCard(remember(asking) {
        if (!asking) null else Confirm(
            if (raw) "Format this drive?" else "Erase all files?",
            when {
                !raw -> "Every file and folder in this volume will be deleted"
                whole -> "Every partition and file on this drive will be erased"
                else -> "Everything in partition '${target?.label}' will be erased"
            },
            if (whole) "This cannot be undone." else "Other partitions are kept. This cannot be undone.",
            buildList {
                add("Drive" to drive.name)
                add("Capacity" to if (drive.totalBytes > 0L) formatBytes(drive.totalBytes) else "Unknown")
                add("Serial" to drive.serialNumber)
                add("USB ID" to drive.vidPidHex)
                if (raw) {
                    add("Target" to if (whole) "Whole drive" else "${target?.label} (${formatBytes(target?.sizeBytes ?: 0L)})")
                    add("New format" to "$system, ${selectedScheme.name}")
                }
            },
            "Erase", "execute_format_button", word = "ERASE",
        ) { asking = false; onExecuteFormat() }
    }) { asking = false }
}
