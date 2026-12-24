package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.IsoFlashStatus
import com.example.model.UsbDriveDevice
import com.example.ui.components.Appear
import com.example.ui.components.Confirm
import com.example.ui.components.ConfirmCard
import com.example.ui.components.DiscSign
import com.example.ui.components.Facts
import com.example.ui.components.GrantUsb
import com.example.ui.components.Line
import com.example.ui.components.MainPill
import com.example.ui.components.NoDrive
import com.example.ui.components.Notice
import com.example.ui.components.Progress
import com.example.ui.components.Screen
import com.example.ui.components.WarnSign
import com.example.ui.components.Warning
import com.example.util.formatBytes
import dev.sharknado55.serenitykit.Group
import dev.sharknado55.serenitykit.Ink
import dev.sharknado55.serenitykit.Pill
import dev.sharknado55.serenitykit.Sign
import dev.sharknado55.serenitykit.SignIcon
import dev.sharknado55.serenitykit.Toggle
import dev.sharknado55.serenitykit.tap

@Composable
fun IsoWriterScreen(
    drive: UsbDriveDevice?,
    customIsoName: String?,
    customIsoSize: Long,
    verifySha256: Boolean,
    flashStatus: IsoFlashStatus,
    onPickExternalIsoFile: () -> Unit,
    onToggleVerifySha256: (Boolean) -> Unit,
    onExecuteFlash: () -> Unit,
    onMountSafVolume: () -> Unit,
    onScanUsbBus: () -> Unit,
    onBackToDrives: () -> Unit,
    onRequestUsbPermission: (UsbDriveDevice) -> Unit,
    isCurrentTab: Boolean,
) {
    BackHandler(isCurrentTab) { onBackToDrives() }
    if (drive == null) return NoDrive("iso_writer_empty_state", "ISO writer", onMountSafVolume, onScanUsbBus)

    val image = customIsoName?.takeIf { it.isNotBlank() }
    val size = if (customIsoSize > 0L) formatBytes(customIsoSize) else null
    // Whatever is asked about can't change behind the question: then it closes.
    var asking by remember(drive, customIsoName, customIsoSize) { mutableStateOf(false) }

    Screen("iso_writer_screen", "ISO writer", drive.name) {
        if (drive.supportsRawBlockIo && !drive.hasUsbPermission) item(key = "grant") {
            GrantUsb("Allow direct USB access, so USB Studio can write an image to ${drive.name}.", "iso_grant_usb_permission_button") { onRequestUsbPermission(drive) }
        } else if (!drive.supportsRawBlockIo) item(key = "direct") {
            Notice(Sign.Info, "Needs a direct USB connection", "An image is written over the whole drive, from its first sector. Folder access isn't enough for that. Connect the drive over USB.") {
                Pill("Rescan", Modifier.fillMaxWidth().padding(8.dp), plain = true, onTap = onScanUsbBus)
            }
        }
        item(key = "image") {
            Group {
                Line(
                    DiscSign, image ?: "Choose an image", if (image == null) "ISO or IMG file on this phone" else if (size != null) "$size, tap to change" else "Tap to change",
                    Modifier.testTag("browse_external_iso_button").tap(onTap = onPickExternalIsoFile),
                ) { SignIcon(Sign.Next, 18.dp, color = Ink.soft) }
                Toggle("Verify after writing", "Reads the drive back and compares SHA-256", verifySha256, onToggleVerifySha256)
            }
        }
        item(key = "write") {
            Column {
                Appear(flashStatus.errorMessage != null) {
                    Notice(WarnSign, if (flashStatus.verifiedSuccess == false) "Verification failed" else "Writing failed", flashStatus.errorMessage.orEmpty())
                }
                Appear(flashStatus.isRunning || flashStatus.sha256Hex.isNotEmpty()) {
                    Progress(
                        flashStatus.stage, "${formatBytes(flashStatus.bytesProcessed)} of ${formatBytes(flashStatus.totalBytes)}",
                        when {
                            flashStatus.isRunning -> "${String.format("%.1f", flashStatus.speedMbps)} MB/s"
                            flashStatus.errorMessage != null -> "Failed"
                            else -> "Complete"
                        },
                        flashStatus.progress,
                    ) {
                        val sum = flashStatus.sha256Hex
                        if (sum.isNotEmpty()) Facts(listOf("SHA-256" to "${sum.take(12)}...${sum.takeLast(8)}"), Modifier.padding(16.dp, 0.dp, 16.dp, 12.dp))
                    }
                }
                Warning("Writing replaces everything on ${drive.name}", "Every partition and file is overwritten.", Modifier.padding(bottom = 12.dp))
                MainPill(
                    if (flashStatus.isRunning) "Writing image..." else "Write to drive", "execute_iso_flash_button",
                    enabled = image != null && !flashStatus.isRunning, red = true,
                ) { asking = true }
            }
        }
    }

    ConfirmCard(remember(asking) {
        if (!asking) null else Confirm(
            "Write image to this drive?",
            "The image overwrites the whole drive, including every partition and file on it",
            "This cannot be undone.",
            listOf(
                "Image" to (image ?: "None"),
                "Image size" to (size ?: "Unknown"),
                "Drive" to drive.name,
                "Capacity" to if (drive.totalBytes > 0L) formatBytes(drive.totalBytes) else "Unknown",
                "Serial" to drive.serialNumber,
                "USB ID" to drive.vidPidHex,
            ),
            "Write", "confirm_iso_flash_button", word = "ERASE",
        ) { asking = false; onExecuteFlash() }
    }) { asking = false }
}
