package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.UsbDriveDevice
import com.example.model.UsbFileEntry
import com.example.ui.components.Confirm
import com.example.ui.components.ConfirmCard
import com.example.ui.components.EditorCard
import com.example.ui.components.IconTap
import com.example.ui.components.Line
import com.example.ui.components.NameCard
import com.example.ui.components.NoDrive
import com.example.ui.components.Notice
import com.example.ui.components.Over
import com.example.ui.components.PenSign
import com.example.ui.components.Screen
import com.example.ui.components.WarnSign
import com.example.util.formatBytes
import dev.sharknado55.serenitykit.Field
import dev.sharknado55.serenitykit.Ink
import dev.sharknado55.serenitykit.Pill
import dev.sharknado55.serenitykit.Sign
import dev.sharknado55.serenitykit.Type
import dev.sharknado55.serenitykit.Words
import dev.sharknado55.serenitykit.glass
import dev.sharknado55.serenitykit.tap

/** What the editor shows. [file] is null for a new one. */
private class Editing(val file: UsbFileEntry?, val text: String, val note: String?)

private val READABLE = listOf("TXT", "MD", "JSON", "XML", "CFG", "LOG")
private val PICTURES = listOf("JPG", "JPEG", "PNG", "GIF", "WEBP", "BMP", "HEIC")

@Composable
fun FileManagerScreen(
    drive: UsbDriveDevice?,
    currentPath: String,
    files: List<UsbFileEntry>,
    searchQuery: String,
    editingFile: UsbFileEntry?,
    editingText: String,
    readOnlyReason: String?,
    onSearchQueryChange: (String) -> Unit,
    onNavigateToPath: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onSaveTextFile: (String, String, UsbFileEntry?) -> Unit,
    onOpenFileForEdit: (UsbFileEntry) -> Unit,
    onCloseFileEditor: () -> Unit,
    onImportExternalFileClick: () -> Unit,
    onRenameEntry: (UsbFileEntry, String) -> Unit,
    onDeleteEntry: (UsbFileEntry) -> Unit,
    onMountSafVolume: () -> Unit,
    onScanUsbBus: () -> Unit,
    onBackToDrives: () -> Unit,
    onOpenDirectory: (UsbFileEntry) -> Unit,
    fileListError: String?,
    isCurrentTab: Boolean,
) {
    val inFolder = currentPath != "/" && currentPath.isNotBlank()
    BackHandler(isCurrentTab) { if (inFolder) onNavigateUp() else onBackToDrives() }
    if (drive == null) return NoDrive("file_manager_empty_state", "Files", onMountSafVolume, onScanUsbBus)

    var newFolder by remember { mutableStateOf(false) }
    var newFile by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<UsbFileEntry?>(null) }
    var deleting by remember(drive.id) { mutableStateOf<UsbFileEntry?>(null) }

    val room = if (drive.totalBytes > 0L) ", ${formatBytes((drive.totalBytes - drive.usedBytes).coerceAtLeast(0L))} free" else ""
    Screen("file_manager_screen", "Files", drive.name + room) {
        item(key = "path") { Crumbs(currentPath, inFolder, onNavigateUp, onNavigateToPath) }
        item(key = "search") { Field(searchQuery, "Search files and folders", Modifier.testTag("file_search_input"), onChange = onSearchQueryChange) }
        if (drive.supportsFileWrites) item(key = "new") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("Import file", Modifier.weight(1f).testTag("import_file_button"), strong = true, onTap = onImportExternalFileClick)
                Pill("New folder", Modifier.weight(1f).testTag("new_folder_button")) { newFolder = true }
                Pill("New file", Modifier.weight(1f).testTag("new_file_button")) { newFile = true }
            }
        } else item(key = "access") {
            Notice(Sign.Info, "Allow folder access to change files", "Over direct USB, files on FAT32 can only be read. With Android's folder access you can create, edit, import, rename and delete files on FAT32, exFAT or NTFS.") {
                Pill("Open with folder access", Modifier.fillMaxWidth().padding(8.dp).testTag("file_manager_mount_saf_button"), strong = true, onTap = onMountSafVolume)
            }
        }
        if (fileListError != null) item(key = "error") { Notice(WarnSign, "This folder can't be read", fileListError) }
        else if (files.isEmpty()) item(key = "empty") {
            if (searchQuery.isNotBlank()) Notice(Sign.Search, "Nothing found", "No name here contains \"${searchQuery.trim()}\".")
            else Notice(Sign.Folder, "This folder is empty", if (drive.supportsFileWrites) "Import a file or create a folder above." else "There are no files here.")
        }
        else items(files, key = { it.documentId ?: it.path }) { entry ->
            FileRow(entry, { if (entry.isDirectory) onOpenDirectory(entry) else onOpenFileForEdit(entry) }, { renaming = entry }) { deleting = entry }
        }
    }

    Over(if (newFolder) currentPath else null, { newFolder = false }) { path ->
        NameCard("New folder", "In $path", "Folder name", "", "Create", { newFolder = false }) { newFolder = false; onCreateFolder(it) }
    }
    Over(renaming, { renaming = null }) { entry ->
        NameCard("Rename", entry.name, "New name", entry.name, "Save", { renaming = null }) { renaming = null; onRenameEntry(entry, it) }
    }
    val editing = remember(editingFile, editingText, readOnlyReason, newFile) {
        editingFile?.let { Editing(it, editingText, readOnlyReason) } ?: if (newFile) Editing(null, "", null) else null
    }
    val closeEditor = { if (editingFile != null) onCloseFileEditor() else newFile = false }
    Over(editing, closeEditor) { now ->
        val file = now.file
        if (file == null) EditorCard("New file", "", "", true, null, closeEditor) { name, text -> newFile = false; onSaveTextFile(name, text, null) }
        else EditorCard(file.name, null, now.text, file.canWrite && drive.supportsFileWrites && now.note == null, now.note, closeEditor) { name, text -> onSaveTextFile(name, text, file) }
    }
    ConfirmCard(remember(deleting, drive.name) {
        deleting?.let { entry ->
            Confirm(
                if (entry.isDirectory) "Delete this folder?" else "Delete this file?",
                if (entry.isDirectory) "The folder and everything inside it will be deleted" else "The file will be deleted",
                "This cannot be undone.",
                listOf("Name" to entry.name, "Path" to entry.path, "Drive" to drive.name),
                "Delete", "confirm_delete_button",
            ) { deleting = null; onDeleteEntry(entry) }
        }
    }) { deleting = null }
}

/** Where in the drive this is. Every folder on the way can be tapped. */
@Composable
private fun Crumbs(path: String, inFolder: Boolean, onUp: () -> Unit, onGo: (String) -> Unit) = Row(
    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
) {
    if (inFolder) IconTap(Sign.Back, "Up one folder", Modifier.testTag("file_nav_up_button"), onUp)
    val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
    Crumb("Root", parts.isEmpty()) { onGo("/") }
    parts.forEachIndexed { index, part ->
        Words("/", Type.body, color = Ink.soft)
        Crumb(part, index == parts.lastIndex) { onGo("/" + parts.take(index + 1).joinToString("/")) }
    }
}

@Composable
private fun Crumb(name: String, here: Boolean, onTap: () -> Unit) = Box(Modifier.tap(onTap = onTap).heightIn(min = 44.dp).padding(horizontal = 8.dp), Alignment.Center) {
    Words(name, if (here) Type.body.copy(fontWeight = FontWeight(700)) else Type.body, color = if (here) Color.White else Ink.soft, lines = 1)
}

@Composable
private fun FileRow(entry: UsbFileEntry, onOpen: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) = Line(
    when {
        entry.isDirectory -> Sign.Folder
        entry.extension in PICTURES -> Sign.Photo
        entry.extension in READABLE -> Sign.Note
        else -> Sign.Pages
    },
    entry.name,
    if (!entry.isDirectory) "${formatBytes(entry.sizeBytes)}, ${entry.extension}"
    else if (entry.sizeBytes < 0L) "Folder" else if (entry.sizeBytes == 1L) "1 item" else "${entry.sizeBytes} items",
    Modifier.testTag("file_item_${entry.name}").tap(onTap = onOpen).glass(28.dp, shared = true),
) {
    if (entry.canWrite) Row {
        IconTap(PenSign, "Rename", onTap = onRename)
        IconTap(Sign.Remove, "Delete", Modifier.testTag("delete_file_${entry.name}"), onDelete)
    }
}
