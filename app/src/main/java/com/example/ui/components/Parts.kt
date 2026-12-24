package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.Danger
import com.example.ui.DangerPanel
import dev.sharknado55.serenitykit.Choice
import dev.sharknado55.serenitykit.FontFiles
import dev.sharknado55.serenitykit.Group
import dev.sharknado55.serenitykit.Ink
import dev.sharknado55.serenitykit.Kit
import dev.sharknado55.serenitykit.Letters
import dev.sharknado55.serenitykit.LocalMoves
import dev.sharknado55.serenitykit.Motion
import dev.sharknado55.serenitykit.Pill
import dev.sharknado55.serenitykit.Sign
import dev.sharknado55.serenitykit.SignIcon
import dev.sharknado55.serenitykit.Title
import dev.sharknado55.serenitykit.Type
import dev.sharknado55.serenitykit.Words
import dev.sharknado55.serenitykit.glass
import dev.sharknado55.serenitykit.tap

// The signs only this app has

val UsbSign = Sign("M12 21V3M9 6l3-3 3 3M12 18.500l-7-4V11M12 15l7-4V8")
val CardSign = Sign("M8 3h9a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6zM10 7v3M13 7v3M16 7v3")
val EraserSign = Sign("M9 20h11M5.500 16.500l9-11a2 2 0 0 1 2.800-.2l2.200 1.900a2 2 0 0 1 .2 2.800L12 20H8.500zM10 11l5 4.500")
val DiscSign = Sign("M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 14.500a2.500 2.500 0 1 0 0-5 2.500 2.500 0 0 0 0 5z")
val PartsSign = Sign("M12 3a9 9 0 1 0 9 9h-9zM16 3.500A9 9 0 0 1 20.500 8H16z")
val PenSign = Sign("M4 20l1-4L16 5l3 3L8 19zM14 7l3 3")
val WarnSign = Sign("M12 4l9 16H3zM12 10v4M12 17h.01")

/** For file contents, sectors and names where every letter counts. */
private val mono by lazy { Letters(FontFiles.shipped(R.font.jetbrains_mono), 0, 1f) }
val Type.code by lazy { mono.type(16, 500) }
val Type.dump by lazy { mono.type(11, 400, line = 1.45) }

/** The room a page has to leave for the bars over it. */
val LocalRoom = compositionLocalOf { PaddingValues(0.dp) }

/** A page that scrolls and only builds what can be seen, for lists of any length. The kit's `Page` builds everything. */
@Composable
fun Screen(tag: String, title: String, detail: String, content: LazyListScope.() -> Unit) {
    val list = rememberLazyListState()
    val outer = LocalMoves.current
    CompositionLocalProvider(LocalMoves provides { outer(); list.layoutInfo }, LocalOverscrollFactory provides null) {
        LazyColumn(
            Modifier.fillMaxSize().imePadding().testTag(tag), list, LocalRoom.current,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title") {
                Column(Modifier.padding(12.dp, 8.dp, 12.dp, 8.dp)) {
                    Title(title)
                    if (detail.isNotEmpty()) Words(detail, Type.large, Modifier.padding(top = 4.dp), Ink.soft, lines = 2)
                }
            }
            content()
        }
    }
}

/** A line of a [Group]: a sign, a name with a detail, and whatever stands at its end. */
@Composable
fun Line(sign: Sign?, title: String, detail: String, modifier: Modifier = Modifier, end: @Composable RowScope.() -> Unit = {}) = Row(
    modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
) {
    if (sign != null) SignIcon(sign, 26.dp)
    Column(Modifier.weight(1f)) {
        Words(title, Type.body, lines = 2)
        if (detail.isNotEmpty()) Words(detail, Type.small, color = Ink.soft)
    }
    end()
}

/** The name of what comes below it, inside a [Group] or over a field. */
@Composable
fun Caption(text: String, modifier: Modifier = Modifier) = Words(text, Type.label, modifier.padding(16.dp, 8.dp, 16.dp, 4.dp), Ink.soft)

/** Says what will be lost, on red. */
@Composable
fun Warning(title: String, text: String, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().glass(28.dp, tint = DangerPanel).padding(18.dp, 14.dp),
    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
) {
    SignIcon(WarnSign, 26.dp)
    Column(Modifier.weight(1f)) {
        Words(title, Type.body.copy(fontWeight = FontWeight(700)))
        Words(text, Type.small, Modifier.padding(top = 2.dp))
    }
}

/** Something to know, and what can be done about it. */
@Composable
fun Notice(sign: Sign, title: String, text: String, action: @Composable ColumnScope.() -> Unit = {}) = Group {
    Line(sign, title, text)
    action()
}

/** Names on the left, values on the right. */
@Composable
fun Facts(facts: List<Pair<String, String>>, modifier: Modifier = Modifier) = Column(modifier, Arrangement.spacedBy(6.dp)) {
    facts.forEach { (name, value) ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Words(name, Type.small, Modifier.width(96.dp), Ink.soft)
            Words(value, Type.small.copy(fontWeight = FontWeight(700)), Modifier.weight(1f))
        }
    }
}

/** How much of something is done or full, from 0 to 1. */
@Composable
fun Meter(part: Float, label: String, modifier: Modifier = Modifier) {
    val accent = Kit.look.accent
    val shown = animateFloatAsState(part.coerceIn(0f, 1f), Motion.calm(), label = "meter")
    Box(modifier.fillMaxWidth().height(14.dp).semantics {
        contentDescription = label
        progressBarRangeInfo = ProgressBarRangeInfo(part.coerceIn(0f, 1f), 0f..1f)
    }.drawBehind {
        val round = CornerRadius(size.height / 2)
        drawRoundRect(Ink.well, cornerRadius = round)
        val wide = size.width * shown.value.coerceIn(0f, 1f)
        if (wide > 0f) drawRoundRect(accent, Offset.Zero, Size(wide.coerceAtLeast(size.height), size.height), round)
    })
}

/** The kit's choice with a name, also for people who hear the screen. */
@Composable
fun NamedChoice(name: String, tag: String, names: List<String>, chosen: Int, onChoose: (Int) -> Unit) =
    Box(Modifier.testTag(tag).semantics { contentDescription = name; stateDescription = names.getOrElse(chosen) { "" } }) {
        Choice(names, chosen, onChoose)
    }

/** A button over the whole width. A red one leads to something that erases. */
@Composable
fun MainPill(text: String, tag: String, enabled: Boolean = true, red: Boolean = false, onTap: () -> Unit) =
    Pill(text, Modifier.fillMaxWidth().testTag(tag), strong = true, enabled = enabled, tint = if (red) Danger else Kit.look.accent, onTap = onTap)

/** The kit's `Group`, for one that can be tapped or found. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().glass(32.dp).padding(8.dp), content = content)

/** The kit's `SmallButton`, for one that has to be found. */
@Composable
fun IconTap(sign: Sign, label: String, modifier: Modifier = Modifier, onTap: () -> Unit) =
    Box(modifier.tap(label = label, onTap = onTap).size(44.dp), Alignment.Center) { SignIcon(sign, 20.dp, color = Ink.soft) }

/** Grows into the page and shrinks out of it again, with a gap below. */
@Composable
fun Appear(shown: Boolean, content: @Composable () -> Unit) = AnimatedVisibility(
    shown, enter = expandVertically(Motion.glide()) + fadeIn(Motion.glide()), exit = shrinkVertically(Motion.glide()) + fadeOut(Motion.swift()),
) {
    Box(Modifier.padding(bottom = 12.dp)) { content() }
}

/** How far something that takes a while has come. */
@Composable
fun Progress(title: String, detail: String, end: String, part: Float, more: @Composable ColumnScope.() -> Unit = {}) = Panel {
    Line(null, title, detail) { Words(end, Type.body) }
    Meter(part, title, Modifier.padding(16.dp, 4.dp, 16.dp, 12.dp))
    more()
}

/** One of several, with a tick on the chosen one. */
@Composable
fun Pick(title: String, detail: String, chosen: Boolean, tag: String, onTap: () -> Unit) =
    Line(null, title, detail, Modifier.testTag(tag).tap(role = Role.RadioButton, onTap = onTap).semantics { selected = chosen }) {
        if (chosen) SignIcon(Sign.Check, 20.dp)
    }

/** Shown on tools that write to the drive itself, until Android allows it. */
@Composable
fun GrantUsb(text: String, tag: String, onGrant: () -> Unit) = Notice(UsbSign, "USB permission needed", text) {
    Pill("Allow USB access", Modifier.fillMaxWidth().padding(8.dp).testTag(tag), strong = true, onTap = onGrant)
}

/** A field with its name above it. [lines] over 1 makes it a small editor. */
@Composable
fun Entry(
    label: String,
    value: String,
    hint: String,
    tag: String,
    modifier: Modifier = Modifier,
    code: Boolean = false,
    lines: Int = 1,
    readOnly: Boolean = false,
    capitals: KeyboardCapitalization = KeyboardCapitalization.None,
    onChange: (String) -> Unit,
) = Column(modifier) {
    val style = if (code) Type.code else Type.large
    Caption(label)
    BasicTextField(
        value,
        onChange,
        Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label },
        readOnly = readOnly,
        textStyle = style,
        singleLine = lines == 1,
        minLines = lines,
        maxLines = if (lines == 1) 1 else lines,
        cursorBrush = SolidColor(Kit.look.accent),
        keyboardOptions = KeyboardOptions(capitals, autoCorrectEnabled = false),
    ) { field ->
        Box(
            Modifier.fillMaxWidth().background(Ink.well, RoundedCornerShape(28.dp)).heightIn(min = 60.dp).padding(horizontal = 24.dp, vertical = 16.dp),
            if (lines == 1) Alignment.CenterStart else Alignment.TopStart,
        ) {
            if (value.isEmpty()) Words(hint, style, color = Ink.soft, lines = 1)
            field()
        }
    }
}

/** What every tool shows while no drive is there. */
@Composable
fun NoDrive(tag: String, title: String, onMount: () -> Unit, onScan: () -> Unit) = Screen(tag, title, "No drive attached") {
    item {
        Notice(UsbSign, "No USB drive connected", "Plug in a USB drive or SD card reader, or open a drive or SD card with Android's folder access.")
    }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill("Open drive or SD card", Modifier.weight(1f).testTag("${tag}_mount_button"), strong = true, onTap = onMount)
            Pill("Rescan", Modifier.testTag("${tag}_scan_button"), onTap = onScan)
        }
    }
}
