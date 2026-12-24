package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.DriveConnectionType
import com.example.model.UsbDriveDevice
import com.example.ui.components.CardSign
import com.example.ui.components.DiscSign
import com.example.ui.components.EraserSign
import com.example.ui.components.Line
import com.example.ui.components.Meter
import com.example.ui.components.Panel
import com.example.ui.components.PartsSign
import com.example.ui.components.Screen
import com.example.ui.components.UsbSign
import com.example.util.formatBytes
import com.example.viewmodel.WorkbenchTab
import dev.sharknado55.serenitykit.Ink
import dev.sharknado55.serenitykit.Pill
import dev.sharknado55.serenitykit.Section
import dev.sharknado55.serenitykit.Sign
import dev.sharknado55.serenitykit.SignIcon
import dev.sharknado55.serenitykit.Type
import dev.sharknado55.serenitykit.Words
import dev.sharknado55.serenitykit.tap

@Composable
fun DrivesDashboardScreen(
    drives: List<UsbDriveDevice>,
    selectedDrive: UsbDriveDevice?,
    onSelectDrive: (String) -> Unit,
    onScanUsbBus: () -> Unit,
    onMountSafVolume: () -> Unit,
    onRequestUsbPermission: (UsbDriveDevice) -> Unit,
    onNavigateToTool: (WorkbenchTab) -> Unit,
) = Screen(
    "drives_dashboard_list", "Drives",
    when (drives.size) {
        0 -> "No drive attached"
        1 -> "1 drive ready"
        else -> "${drives.size} drives ready"
    },
) {
    if (drives.isEmpty()) item(key = "none") {
        Panel(Modifier.testTag("drives_empty_state_card")) {
            Line(UsbSign, "No USB drive connected", "Plug in a USB drive or SD card reader, or open a drive or SD card with Android's folder access.")
        }
    }
    items(drives, key = { it.id }) { drive ->
        DriveCard(drive, drive.id == selectedDrive?.id, { onSelectDrive(drive.id) }) { onRequestUsbPermission(drive) }
    }
    item(key = "find") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill("Open drive or SD card", Modifier.weight(1f).testTag("mount_saf_button"), strong = true, onTap = onMountSafVolume)
            Pill("Rescan", Modifier.testTag("scan_usb_bus_button"), onTap = onScanUsbBus)
        }
    }
    if (selectedDrive != null) {
        item(key = "tools") { Section("Disk tools") }
        item(key = "tool list") {
            Panel {
                Tool(Sign.Folder, "Files", "Browse, edit and copy", "quick_tool_files") { onNavigateToTool(WorkbenchTab.FILES) }
                Tool(EraserSign, "Format", "Erase and start fresh with FAT32", "quick_tool_format") { onNavigateToTool(WorkbenchTab.FORMAT) }
                Tool(DiscSign, "ISO writer", "Write an ISO or IMG image", "quick_tool_iso") { onNavigateToTool(WorkbenchTab.ISO_WRITER) }
                Tool(PartsSign, "Partitions", "Create and delete, GPT or MBR", "quick_tool_partitions") { onNavigateToTool(WorkbenchTab.PARTITIONS) }
            }
        }
    }
}

@Composable
private fun DriveCard(drive: UsbDriveDevice, chosen: Boolean, onTap: () -> Unit, onGrant: () -> Unit) = Panel(
    Modifier.testTag("drive_card_${drive.id}").tap(role = Role.RadioButton, onTap = onTap).semantics { selected = chosen },
) {
    val volumes = if (drive.partitions.size == 1) "1 volume" else "${drive.partitions.size} volumes"
    Line(
        when (drive.connectionType) {
            DriveConnectionType.SD_CARD_READER -> CardSign
            DriveConnectionType.SAF_MOUNTED_VOLUME -> Sign.Folder
            DriveConnectionType.USB_OTG_HARDWARE -> UsbSign
        },
        drive.name,
        when {
            !drive.hasUsbPermission -> "USB permission needed, ${drive.vidPidHex}"
            drive.partitions.isEmpty() -> "${drive.protocolName}, ${drive.vidPidHex}"
            else -> "${drive.primaryFileSystem.label}, ${drive.partitionScheme.name}, $volumes"
        },
    ) { if (chosen) SignIcon(Sign.Check, 20.dp) }
    if (drive.totalBytes > 0L) {
        val used = (drive.usedBytes.toFloat() / drive.totalBytes.toFloat()).coerceIn(0f, 1f)
        Meter(used, "Space used", Modifier.padding(16.dp, 4.dp, 16.dp, 8.dp))
        Ends("${formatBytes(drive.usedBytes)} used", "${formatBytes((drive.totalBytes - drive.usedBytes).coerceAtLeast(0L))} free")
    } else Ends(
        if (drive.usedBytes > 0L) "${formatBytes(drive.usedBytes)} found" else "Ready",
        if (drive.hasUsbPermission) "Size not reported" else "Needs permission",
    )
    if (!drive.hasUsbPermission) Pill("Allow USB access", Modifier.fillMaxWidth().padding(8.dp), strong = true, onTap = onGrant)
}

@Composable
private fun Ends(left: String, right: String) = Row(Modifier.fillMaxWidth().padding(16.dp, 0.dp, 16.dp, 10.dp), Arrangement.SpaceBetween) {
    Words(left, Type.small)
    Words(right, Type.small, color = Ink.soft)
}

@Composable
private fun Tool(sign: Sign, title: String, detail: String, tag: String, onTap: () -> Unit) =
    Line(sign, title, detail, Modifier.testTag(tag).tap(onTap = onTap)) { SignIcon(Sign.Next, 18.dp, color = Ink.soft) }
