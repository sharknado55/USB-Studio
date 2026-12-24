package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.ui.Danger
import dev.sharknado55.serenitykit.Card
import dev.sharknado55.serenitykit.Ink
import dev.sharknado55.serenitykit.Motion
import dev.sharknado55.serenitykit.Pill
import dev.sharknado55.serenitykit.Presence
import dev.sharknado55.serenitykit.Type
import dev.sharknado55.serenitykit.Words
import dev.sharknado55.serenitykit.blocks
import java.util.Locale

/** The cards that pages show. They lie over everything, so also over the bars, which a page can't cover by itself. */
class Cards {
    class Entry {
        var value by mutableStateOf<Any?>(null)
        var close by mutableStateOf({})
        var content by mutableStateOf<@Composable (Any) -> Unit>({})
    }

    val entries = mutableStateListOf<Entry>()
    val open get() = entries.any { it.value != null }

    @Composable
    fun Show() = entries.forEach { entry ->
        key(entry) {
            Presence(entry.value, Motion.rise()) { value, amount ->
                BackHandler(entry.value != null) { entry.close() }
                Card(entry.value != null, amount, { entry.close() }) {
                    Box {
                        // Another one starts empty, also while the last is still on its way out.
                        key(value) { entry.content(value) }
                        // A card on its way out must not take another tap.
                        if (entry.value == null) Box(Modifier.matchParentSize().blocks())
                    }
                }
            }
        }
    }
}

val LocalCards = staticCompositionLocalOf { Cards() }

/** Shows a card for as long as there is a [value]. The page and the bars stay under it. */
@Composable
fun <T : Any> Over(value: T?, onClose: () -> Unit, content: @Composable (T) -> Unit) {
    val cards = LocalCards.current
    val entry = remember { Cards.Entry() }
    DisposableEffect(cards) {
        cards.entries += entry
        onDispose { cards.entries -= entry }
    }
    SideEffect {
        entry.value = value
        entry.close = onClose
        @Suppress("UNCHECKED_CAST")
        entry.content = { content(it as T) }
    }
}

/** What a card says scrolls when there is no room for it, so it never runs under the status bar. The [foot] with its buttons always stays in view. */
@Composable
fun Sheet(title: String, tag: String, foot: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val bar = WindowInsets.statusBars
    val belowBar = Modifier.layout { card, room ->
        val high = (room.maxHeight - bar.getTop(this)).coerceAtLeast(room.minHeight)
        val placed = card.measure(room.copy(maxHeight = high))
        layout(placed.width, placed.height) { placed.place(0, 0) }
    }
    Column(belowBar.testTag(tag).semantics { paneTitle = title }, Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
            Words(title, Type.name)
            content()
        }
        foot()
    }
}

class Confirm(
    val title: String,
    /** What will be lost, and whether that is for good. */
    val loss: String,
    val more: String,
    val facts: List<Pair<String, String>>,
    val yes: String,
    val tag: String,
    /** Has to be typed exactly before [yes] can be tapped. */
    val word: String? = null,
    val onYes: () -> Unit,
)

/** Asks before anything is erased or overwritten. Give a new [ask] whenever what it is about changes, so the word has to be typed again. */
@Composable
fun ConfirmCard(ask: Confirm?, onClose: () -> Unit) = Over(ask, onClose) { now ->
    var typed by remember(now) { mutableStateOf("") }
    val sure = now.word == null || typed.trim() == now.word
    Sheet(now.title, "confirm_dialog", foot = {
        if (now.word != null) {
            Entry("Type ${now.word} to confirm", typed, now.word, "confirm_dialog_input", capitals = KeyboardCapitalization.Characters) { typed = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill("Cancel", Modifier.weight(1f).testTag("confirm_dialog_cancel_button"), onTap = onClose)
            Pill(now.yes, Modifier.weight(1f).testTag(now.tag), strong = true, enabled = sure, tint = Danger) { if (ask === now) now.onYes() }
        }
    }) {
        Warning(now.loss, now.more)
        Facts(now.facts)
    }
}

/** Asks for one name. */
@Composable
fun NameCard(title: String, detail: String, label: String, first: String, yes: String, onClose: () -> Unit, onYes: (String) -> Unit) {
    var name by remember { mutableStateOf(first) }
    Sheet(title, "name_dialog", foot = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill("Cancel", Modifier.weight(1f), onTap = onClose)
            Pill(yes, Modifier.weight(1f).testTag("dialog_confirm_button"), strong = true) { onYes(name) }
        }
    }) {
        Words(detail, Type.small, color = Ink.soft)
        Entry(label, name, label, "dialog_text_input") { name = it }
    }
}

/** A small text editor. [name] is null for a file that has one already. [note] says why it can only be read. */
@Composable
fun EditorCard(title: String, name: String?, text: String, canWrite: Boolean, note: String?, onClose: () -> Unit, onSave: (String, String) -> Unit) {
    var file by remember { mutableStateOf(name.orEmpty()) }
    var content by remember(text) { mutableStateOf(text) }
    Sheet(title, "editor_dialog", foot = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill(if (canWrite) "Cancel" else "Close", Modifier.weight(1f), onTap = onClose)
            if (canWrite) Pill("Save file", Modifier.weight(1f).testTag("editor_save_button"), strong = true) {
                onSave(if (name != null) file else title, content)
            }
        }
    }) {
        if (note != null) Words(note, Type.small, Modifier.testTag("editor_note"))
        if (name != null) Entry("File name", file, "filename.txt", "editor_filename_input", code = true) { file = it }
        Entry(if (canWrite) "Content" else "Content, read-only", content, "Empty", "editor_content_input", code = true, lines = 7, readOnly = !canWrite) { content = it }
    }
}

/** The bytes of a sector or a file. */
@Composable
fun HexCard(title: String, detail: String, bytes: ByteArray, offset: Long, onClose: () -> Unit) = Sheet(title, "hex_dialog", foot = {
    Pill("Close", Modifier.fillMaxWidth().testTag("close_hex_dialog_button"), onTap = onClose)
}) {
    val lines = remember(bytes, offset) { formatHexDump(bytes, offset) }
    Words(detail, Type.small, color = Ink.soft)
    Words("${bytes.size} bytes", Type.small, color = Ink.soft)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Ink.well).horizontalScroll(rememberScrollState()).padding(14.dp)) {
        Words("OFFSET    00 01 02 03 04 05 06 07  08 09 0A 0B 0C 0D 0E 0F   ASCII\n" + lines.joinToString("\n"), Type.dump)
    }
}

fun formatHexDump(bytes: ByteArray, baseOffset: Long = 0L): List<String> {
    val lines = mutableListOf<String>()
    val limit = minOf(bytes.size, 512)
    var i = 0
    while (i < limit) {
        val offsetStr = String.format(Locale.ROOT, "%08X", baseOffset + i)
        val hexPart = StringBuilder()
        val asciiPart = StringBuilder()
        for (j in 0 until 16) {
            if (i + j < limit) {
                val b = bytes[i + j].toInt() and 0xFF
                hexPart.append(String.format(Locale.ROOT, "%02X ", b))
                asciiPart.append(if (b in 32..126) b.toChar() else '.')
            } else {
                hexPart.append("   ")
                asciiPart.append(' ')
            }
            if (j == 7) hexPart.append(' ')
        }
        lines.add("$offsetStr  $hexPart |$asciiPart|")
        i += 16
    }
    return lines
}
