package com.example.ui.screens

import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.ui.GlassKind
import com.example.ui.appLook
import com.example.ui.components.Line
import com.example.ui.components.LocalRoom
import com.example.ui.components.NamedChoice
import com.example.ui.components.Screen
import dev.sharknado55.serenitykit.Backdrop
import dev.sharknado55.serenitykit.Group
import dev.sharknado55.serenitykit.Ink
import dev.sharknado55.serenitykit.Kit
import dev.sharknado55.serenitykit.Link
import dev.sharknado55.serenitykit.LocalMoves
import dev.sharknado55.serenitykit.Motion
import dev.sharknado55.serenitykit.Page
import dev.sharknado55.serenitykit.Presence
import dev.sharknado55.serenitykit.RoundButton
import dev.sharknado55.serenitykit.Section
import dev.sharknado55.serenitykit.Sign
import dev.sharknado55.serenitykit.SignIcon
import dev.sharknado55.serenitykit.Type
import dev.sharknado55.serenitykit.Words
import dev.sharknado55.serenitykit.blocks
import dev.sharknado55.serenitykit.rises
import dev.sharknado55.serenitykit.tap

private const val MAKER = "https://github.com/sharknado55"
private const val SOURCE = "$MAKER/USB-Studio"
private const val FOLDER = "licences"

/** The names of what the files in assets/licences belong to. */
private val OWNERS = mapOf(
    "usb_studio" to "USB Studio and serenity-kit",
    "backdrop" to "Backdrop",
    "google_sans_flex" to "Google Sans Flex",
    "jetbrains_mono" to "JetBrains Mono",
    "libraries" to "AndroidX, Compose and Kotlin",
)

/** The kind of glass, and what the app is made of. */
@Composable
fun SettingsScreen(open: Boolean, onClose: () -> Unit) = Over(open, onClose) { amount ->
    val context = LocalContext.current
    var licences by remember { mutableStateOf(false) }
    val visit = { page: String -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, page.toUri())) }; Unit }
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    Page("Settings", { amount() }, Modifier.rises(amount).testTag("settings_screen")) {
        Section("Glass")
        Group {
            val look = appLook
            val kinds = if (Build.VERSION.SDK_INT >= 33) GlassKind.entries else listOf(GlassKind.Frosted, GlassKind.Off)
            // Where liquid glass can't be drawn, it is frosted.
            NamedChoice("Glass", "glass_choice", kinds.map { it.name }, kinds.indexOf(look.kind).coerceAtLeast(0)) { look.kind = kinds[it] }
            Words(
                if (Build.VERSION.SDK_INT >= 33) "Off is easiest on the battery." else "Liquid glass needs Android 13. Off is easiest on the battery.",
                Type.small, Modifier.padding(16.dp, 4.dp, 16.dp, 10.dp), Ink.soft,
            )
        }
        Section("About")
        Group {
            Link(Sign.Info, "Licences", "GPL 3, fonts and libraries") { licences = true }
            Link(Sign.Export, "Source code", "Opens GitHub") { visit(SOURCE) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.Center, Alignment.CenterVertically) {
            Words("USB Studio $version, made by ", Type.body, color = Ink.soft)
            Words("sharknado55", Type.body, Modifier.tap(label = "sharknado55 on GitHub") { visit(MAKER) }.padding(vertical = 14.dp), Kit.look.accent)
        }
    }
    Licences(licences) { licences = false }
}

@Composable
private fun Licences(open: Boolean, onClose: () -> Unit) = Over(open, onClose) { amount ->
    val assets = LocalContext.current.assets
    val files = remember { assets.list(FOLDER).orEmpty().sortedBy { OWNERS.keys.indexOf(it.substringBefore('-')).let { at -> if (at < 0) OWNERS.size else at } } }
    var reading by remember { mutableStateOf<String?>(null) }
    fun owner(file: String) = file.substringBefore('-').let { OWNERS[it] ?: it.replace('_', ' ') }
    fun licence(file: String) = file.substringAfter('-').removeSuffix(".txt").replace('-', ' ')
    Page("Licences", { amount() }, Modifier.rises(amount).testTag("licences_screen")) {
        Group {
            files.forEach { file ->
                Line(Sign.Note, owner(file), licence(file), Modifier.testTag("licence_$file").tap { reading = file }) { SignIcon(Sign.Next, 18.dp, color = Ink.soft) }
            }
        }
    }
    val file = reading
    val room = PaddingValues(
        16.dp, WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 60.dp,
        16.dp, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 28.dp,
    )
    var last by remember { mutableStateOf("") }
    if (file != null) last = file
    Over(file != null, { reading = null }) { up ->
        // Long texts are built a paragraph at a time.
        val parts = remember(last) { assets.open("$FOLDER/$last").bufferedReader().use { it.readText() }.split(Regex("\\r?\\n\\s*\\r?\\n")).filter { it.isNotBlank() } }
        CompositionLocalProvider(LocalMoves provides { up() }, LocalRoom provides room) {
            Box(Modifier.fillMaxSize().rises(up)) {
                Screen("licence_text", owner(last), licence(last)) { items(parts) { Words(it.trimIndent(), Type.small, Modifier.padding(horizontal = 12.dp)) } }
            }
        }
    }
}

/** A page over everything, with a way back. */
@Composable
private fun Over(open: Boolean, onClose: () -> Unit, content: @Composable (() -> Float) -> Unit) = Presence(if (open) Unit else null, Motion.rise()) { _, amount ->
    BackHandler(open, onClose)
    Backdrop(0.45f, if (open) Modifier.blocks() else Modifier, amount)
    content(amount)
    if (open) CompositionLocalProvider(LocalMoves provides { amount() }) {
        RoundButton(Sign.Back, "Back", 48.dp, Modifier.statusBarsPadding().padding(16.dp, 8.dp).testTag("back_button"), onClose)
    }
}
