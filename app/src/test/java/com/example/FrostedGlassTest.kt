package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.FileBlockTransport
import com.example.data.UsbDiskEngine
import com.example.ui.GlassKind
import com.example.ui.appLook
import com.example.viewmodel.UsbStudioViewModel
import dev.sharknado55.serenitykit.Kit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "w411dp-h915dp-xxhdpi")
class FrostedGlassTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `Android 11 API 30 gets frosted glass once effects are ready and keeps its bars through settings and tab switches`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        TestSafDocumentsProvider.register(app.cacheDir)
        val blockFile = File(app.cacheDir, "api30_glass_test.img").apply { delete() }
        val engine = UsbDiskEngine(
            context = app,
            blockTransportFactory = { FileBlockTransport(blockFile, totalBlocks = 16384L) }
        )
        val viewModel = UsbStudioViewModel(app, engine)
        val effectsReady = mutableStateOf(false)

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            UsbStudioApp(state = state, viewModel = viewModel, effectsReady = effectsReady.value)
        }
        fun assertBarsAreDisplayed() {
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("settings_button").assertIsDisplayed()
            listOf("drives", "files", "format", "iso_writer", "partitions").forEach { composeTestRule.onNodeWithTag("nav_tab_$it").assertIsDisplayed() }
        }
        fun assertPageIsDisplayed(title: String, tag: String) {
            composeTestRule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(tag))).assertIsDisplayed()
        }

        // The first picture of the app must not wait for the glass.
        assertBarsAreDisplayed()
        assertPageIsDisplayed("Drives", "drives_dashboard_list")
        assertNull(appLook.frost)
        composeTestRule.runOnIdle { effectsReady.value = true }
        composeTestRule.waitUntil(10_000L) { shadowOf(Looper.getMainLooper()).idle(); appLook.frost != null }
        assertNotNull(appLook.picture)
        assertTrue(appLook.glass)
        assertFalse("Liquid glass needs Android 13", Kit.liquid)
        assertBarsAreDisplayed()

        // Android 11 is offered frosted glass and none, never liquid glass.
        composeTestRule.onNodeWithTag("settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Liquid").assertDoesNotExist()
        composeTestRule.onNodeWithText("Off").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GlassKind.Off, appLook.kind)
        composeTestRule.onNodeWithText("Frosted").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GlassKind.Frosted, appLook.kind)
        composeTestRule.onNodeWithTag("back_button").performClick()
        assertBarsAreDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_files").performClick()
        assertBarsAreDisplayed()
        assertPageIsDisplayed("Files", "file_manager_empty_state")
        composeTestRule.onNodeWithTag("nav_tab_partitions").performClick()
        assertBarsAreDisplayed()
        assertPageIsDisplayed("Partitions", "partition_manager_empty_state")
        composeTestRule.onNodeWithTag("nav_tab_drives").performClick()
        assertBarsAreDisplayed()
        assertPageIsDisplayed("Drives", "drives_dashboard_list")

        blockFile.delete()
    }
}
