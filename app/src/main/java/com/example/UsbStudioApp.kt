package com.example

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.appLook
import com.example.ui.components.Cards
import com.example.ui.components.DiscSign
import com.example.ui.components.EraserSign
import com.example.ui.components.HexCard
import com.example.ui.components.IconTap
import com.example.ui.components.LocalCards
import com.example.ui.components.LocalRoom
import com.example.ui.components.Over
import com.example.ui.components.PartsSign
import com.example.ui.components.UsbSign
import com.example.ui.screens.DrivesDashboardScreen
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.FormatToolScreen
import com.example.ui.screens.IsoWriterScreen
import com.example.ui.screens.PartitionManagerScreen
import com.example.ui.screens.SettingsScreen
import com.example.viewmodel.UsbStudioUiState
import com.example.viewmodel.UsbStudioViewModel
import com.example.viewmodel.WorkbenchTab
import dev.sharknado55.serenitykit.Anchor
import dev.sharknado55.serenitykit.Fade
import dev.sharknado55.serenitykit.Ink
import dev.sharknado55.serenitykit.Kit
import dev.sharknado55.serenitykit.LocalMoves
import dev.sharknado55.serenitykit.Motion
import dev.sharknado55.serenitykit.Presence
import dev.sharknado55.serenitykit.RoundButton
import dev.sharknado55.serenitykit.Sign
import dev.sharknado55.serenitykit.SignIcon
import dev.sharknado55.serenitykit.Type
import dev.sharknado55.serenitykit.Words
import dev.sharknado55.serenitykit.drop
import dev.sharknado55.serenitykit.glass
import dev.sharknado55.serenitykit.lens
import dev.sharknado55.serenitykit.rememberFlow
import dev.sharknado55.serenitykit.tap
import kotlin.math.sign

/** How dark the picture is behind the pages, so white words are easy to read on it. */
private const val SCRIM = 0.32f
private val BAR = 68.dp
private val RAIL = 104.dp

@Composable
fun UsbStudioApp(state: UsbStudioUiState, viewModel: UsbStudioViewModel, effectsReady: Boolean = true) {
    val context = LocalContext.current
    val openTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.mountSafVolume(uri)
    }
    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importExternalFileToCurrentDir(uri, nameAndSize(context, uri).first)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) nameAndSize(context, uri).let { (name, size) -> viewModel.selectCustomIsoUri(uri, name, size) }
    }
    val cards = remember { Cards() }
    var settings by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val look = appLook
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        // The first picture of the app doesn't wait for the glass.
        LaunchedEffect(width, height, effectsReady, look.glass, Kit.liquid) { if (effectsReady) look.prepare(width, height) }
        Box(Modifier.fillMaxSize().drawBehind {
            drawRect(Ink.scrim)
            val picture = look.picture
            if (look.glass && picture != null) {
                drawRect(ShaderBrush(picture))
                drawRect(Ink.scrim, alpha = SCRIM)
            }
        })

        val wide = maxWidth >= 680.dp
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val room = PaddingValues(16.dp, top + 60.dp, 16.dp, bottom + if (wide) 28.dp else BAR + 36.dp)

        CompositionLocalProvider(LocalCards provides cards, LocalRoom provides room) {
            Box(Modifier.fillMaxSize().padding(start = if (wide) RAIL else 0.dp)) {
                Tabs(state.currentTab) { tab ->
                    Tool(tab, state, viewModel, { openTree.launch(null) }, { importFile.launch(arrayOf("*/*")) }) { pickImage.launch(arrayOf("*/*")) }
                }
            }
            Over(state.activeHexInspection, viewModel::closeHexInspector) { hex ->
                HexCard(hex.title, hex.subtitle, hex.bytes, hex.baseOffset, viewModel::closeHexInspector)
            }
        }

        Fade(SCRIM, Modifier.align(Alignment.TopCenter).fillMaxWidth().height(top + 24.dp), top = true)
        if (wide) Rail(state.currentTab, Modifier.align(Alignment.CenterStart).padding(start = 16.dp), viewModel::selectTab)
        else {
            Fade(SCRIM, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottom + BAR + 40.dp))
            Bar(state.currentTab, Modifier.align(Alignment.BottomCenter).padding(16.dp, 0.dp, 16.dp, bottom + 12.dp), viewModel::selectTab)
        }
        RoundButton(Sign.Settings, "Settings", 48.dp, Modifier.align(Alignment.TopEnd).padding(top = top + 8.dp, end = 16.dp).testTag("settings_button")) { settings = true }
        Banner(state.bannerMessage, top + 60.dp, viewModel::dismissBanner)
        SettingsScreen(settings) { settings = false }
        cards.Show()
    }
}

/** One tool at a time. The next one comes in from the side its tab is on. */
@Composable
private fun Tabs(now: WorkbenchTab, content: @Composable (WorkbenchTab) -> Unit) {
    val trail = remember { arrayOf(now, now) }
    if (trail[1] != now) { trail[0] = trail[1]; trail[1] = now }
    val way = (trail[1].ordinal - trail[0].ordinal).sign
    AnimatedContent(
        now, Modifier.fillMaxSize(),
        { ContentTransform(fadeIn(Motion.swift()), fadeOut(Motion.swift()), 1f, null) },
        label = "tab",
    ) { tab ->
        val aside = transition.animateFloat({ Motion.glide() }, "aside") {
            when (it) {
                EnterExitState.PreEnter -> way * 0.12f
                EnterExitState.Visible -> 0f
                EnterExitState.PostExit -> way * -0.08f
            }
        }
        CompositionLocalProvider(LocalMoves provides { aside.value }) {
            Box(Modifier.fillMaxSize().graphicsLayer { translationX = aside.value * size.width }) { content(tab) }
        }
    }
}

@Composable
private fun Tool(tab: WorkbenchTab, state: UsbStudioUiState, viewModel: UsbStudioViewModel, onOpenTree: () -> Unit, onImport: () -> Unit, onPickImage: () -> Unit) {
    val current = state.currentTab == tab
    val back = { viewModel.selectTab(WorkbenchTab.DRIVES) }
    when (tab) {
        WorkbenchTab.DRIVES -> DrivesDashboardScreen(
            drives = state.drives,
            selectedDrive = state.selectedDrive,
            onSelectDrive = viewModel::selectDrive,
            onScanUsbBus = viewModel::refreshUsbBus,
            onMountSafVolume = onOpenTree,
            onRequestUsbPermission = viewModel::requestHardwareUsbPermission,
            onNavigateToTool = viewModel::selectTab,
        )
        WorkbenchTab.FILES -> FileManagerScreen(
            drive = state.selectedDrive,
            currentPath = state.currentPath,
            files = state.filteredFiles,
            searchQuery = state.fileSearchQuery,
            editingFile = state.selectedFileForEdit,
            editingText = state.editingFileText,
            readOnlyReason = state.editingFileReadOnlyReason,
            onSearchQueryChange = viewModel::updateFileSearchQuery,
            onNavigateToPath = viewModel::navigateToPath,
            onNavigateUp = viewModel::navigateUpDirectory,
            onCreateFolder = viewModel::createNewFolder,
            onSaveTextFile = viewModel::createOrSaveTextFile,
            onOpenFileForEdit = viewModel::openFileForEditing,
            onCloseFileEditor = viewModel::closeFileEditor,
            onImportExternalFileClick = onImport,
            onRenameEntry = viewModel::renameFileEntry,
            onDeleteEntry = viewModel::deleteFileEntry,
            onMountSafVolume = onOpenTree,
            onScanUsbBus = viewModel::refreshUsbBus,
            onBackToDrives = back,
            onOpenDirectory = viewModel::openDirectory,
            fileListError = state.fileListError,
            isCurrentTab = current,
        )
        WorkbenchTab.FORMAT -> FormatToolScreen(
            drive = state.selectedDrive,
            volumeLabel = state.formatLabel,
            selectedFileSystem = state.formatFileSystem,
            selectedScheme = state.formatScheme,
            quickFormat = state.formatQuick,
            wipeFullDrive = state.formatWipeFullDrive,
            targetPartitionId = state.formatTargetPartitionId,
            formatStatus = state.formatStatus,
            onUpdateConfig = viewModel::updateFormatConfig,
            onExecuteFormat = viewModel::executeFormatOperation,
            onMountSafVolume = onOpenTree,
            onScanUsbBus = viewModel::refreshUsbBus,
            onBackToDrives = back,
            onRequestUsbPermission = viewModel::requestHardwareUsbPermission,
            isCurrentTab = current,
        )
        WorkbenchTab.ISO_WRITER -> IsoWriterScreen(
            drive = state.selectedDrive,
            customIsoName = state.customIsoName,
            customIsoSize = state.customIsoSize,
            verifySha256 = state.verifyIsoSha256,
            flashStatus = state.isoFlashStatus,
            onPickExternalIsoFile = onPickImage,
            onToggleVerifySha256 = viewModel::toggleVerifyIsoSha256,
            onExecuteFlash = viewModel::executeIsoFlash,
            onMountSafVolume = onOpenTree,
            onScanUsbBus = viewModel::refreshUsbBus,
            onBackToDrives = back,
            onRequestUsbPermission = viewModel::requestHardwareUsbPermission,
            isCurrentTab = current,
        )
        WorkbenchTab.PARTITIONS -> PartitionManagerScreen(
            drive = state.selectedDrive,
            stagedScheme = state.stagedScheme,
            stagedPartitions = state.stagedPartitions,
            hasUncommittedChanges = state.hasUncommittedPartitionChanges,
            onSelectScheme = viewModel::setStagedPartitionScheme,
            onCreatePartition = viewModel::createPartitionInUnallocated,
            onDeletePartition = viewModel::deleteStagedPartition,
            onToggleBootFlag = viewModel::togglePartitionBootFlag,
            onResetChanges = viewModel::resetStagedPartitionChanges,
            onCommitTable = viewModel::applyStagedPartitionTable,
            onMountSafVolume = onOpenTree,
            onScanUsbBus = viewModel::refreshUsbBus,
            onBackToDrives = back,
            onRequestUsbPermission = viewModel::requestHardwareUsbPermission,
            isCurrentTab = current,
        )
    }
}

private val WorkbenchTab.sign get() = when (this) {
    WorkbenchTab.DRIVES -> UsbSign
    WorkbenchTab.FILES -> Sign.Folder
    WorkbenchTab.FORMAT -> EraserSign
    WorkbenchTab.ISO_WRITER -> DiscSign
    WorkbenchTab.PARTITIONS -> PartsSign
}

private val WorkbenchTab.short get() = if (this == WorkbenchTab.ISO_WRITER) "ISO" else title

/** The tools in a pill of glass. A drop runs to the one that is open. */
@Composable
private fun Bar(now: WorkbenchTab, modifier: Modifier, onChoose: (WorkbenchTab) -> Unit) {
    val tabs = WorkbenchTab.entries
    val flow = rememberFlow(now.ordinal.toFloat())
    val place = remember { Anchor() }
    Row(modifier.fillMaxWidth().height(BAR).glass(BAR / 2).padding(6.dp).onPlaced { place.at = it }.drawBehind {
        val slot = size.width / tabs.size
        val area = drop(flow.from * slot, (flow.to + 1) * slot, size.height / 2, size.height, slot)
        if (!lens(place, area, Color.White.copy(alpha = 0.26f))) drawRoundRect(Color.White, area.topLeft, area.size, CornerRadius(area.height / 2))
    }) {
        tabs.forEach { tab -> Tab(tab, tab == now, tab == now && !Kit.liquid, "nav_tab_${tab.route}", Modifier.weight(1f).fillMaxHeight()) { onChoose(tab) } }
    }
}

/** The same at the side of a wide screen. */
@Composable
private fun Rail(now: WorkbenchTab, modifier: Modifier, onChoose: (WorkbenchTab) -> Unit) =
    Column(modifier.width(RAIL - 16.dp).glass(32.dp).padding(6.dp), Arrangement.spacedBy(4.dp)) {
        WorkbenchTab.entries.forEach { tab ->
            val look = if (tab == now) Modifier.background(Color.White, RoundedCornerShape(26.dp)) else Modifier
            Tab(tab, tab == now, tab == now, "rail_tab_${tab.route}", Modifier.fillMaxWidth().then(look).heightIn(min = 60.dp)) { onChoose(tab) }
        }
    }

@Composable
private fun Tab(tab: WorkbenchTab, chosen: Boolean, dark: Boolean, tag: String, modifier: Modifier, onTap: () -> Unit) {
    val colour = if (dark) Ink.night else Color.White
    Column(
        modifier.testTag(tag).tap(role = Role.Tab, onTap = onTap).semantics { selected = chosen },
        Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        SignIcon(tab.sign, 22.dp, color = colour)
        Words(tab.short, Type.label, color = colour, lines = 1)
    }
}

/** What just happened. It stays until it is closed, because it may say why something failed. */
@Composable
private fun Banner(message: String?, top: Dp, onClose: () -> Unit) = Presence(message, Motion.pop()) { text, amount ->
    Row(
        Modifier.fillMaxWidth().padding(16.dp, top, 16.dp, 0.dp).graphicsLayer {
            val v = amount()
            translationY = (v - 1f) * 120.dp.toPx()
            alpha = v.coerceIn(0f, 1f)
        }.glass(28.dp, tint = Ink.solid).heightIn(min = 56.dp).padding(22.dp, 6.dp, 8.dp, 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Words(text, Type.body, Modifier.weight(1f), lines = 5)
        IconTap(Sign.Close, "Dismiss notification", onTap = onClose)
    }
}

private fun nameAndSize(context: Context, uri: Uri): Pair<String, Long> {
    var displayName = "imported_payload.bin"
    var size = 2L * 1024 * 1024
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
    }
    return displayName to size
}
