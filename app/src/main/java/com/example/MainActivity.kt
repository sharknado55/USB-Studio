package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import androidx.core.view.doOnPreDraw
import com.example.data.UsbDiskEngine
import android.view.View
import androidx.compose.runtime.mutableStateOf
import com.example.util.DisplayRefreshRateController
import com.example.viewmodel.UsbStudioViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: UsbStudioViewModel by viewModels()
    private lateinit var refreshRateController: DisplayRefreshRateController

    private val usbEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED,
                UsbManager.ACTION_USB_DEVICE_DETACHED,
                UsbDiskEngine.ACTION_USB_PERMISSION -> {
                    viewModel.refreshUsbBus()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_MyApplication)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splash ->
                animateLaunchExit(splash, splash.iconView, splash::remove)
            }
        }
        refreshRateController = DisplayRefreshRateController(this)
        refreshRateController.start()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        registerUsbReceiver()

        var effectsReady by mutableStateOf(false)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            UsbStudioApp(state = state, viewModel = viewModel, effectsReady = effectsReady)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && savedInstanceState == null) {
            showLegacyLaunchScreen()
        }
        window.decorView.doOnPreDraw { decor ->
            decor.postOnAnimation {
                if (!isDestroyed) {
                    effectsReady = true
                    viewModel.refreshUsbBus()
                }
            }
        }
    }

    private fun showLegacyLaunchScreen() {
        val content = findViewById<FrameLayout>(android.R.id.content)
        val logo = ImageView(this).apply { setImageResource(R.drawable.ic_launcher_foreground) }
        val logoSize = resources.getDimensionPixelSize(R.dimen.launch_logo_size)
        val splash = FrameLayout(this).apply {
            setBackgroundColor(getColor(R.color.launcher_purple))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            addView(logo, FrameLayout.LayoutParams(logoSize, logoSize, Gravity.CENTER))
        }
        content.addView(splash, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        splash.doOnPreDraw {
            splash.postOnAnimation { animateLaunchExit(splash, logo) { content.removeView(splash) } }
        }
    }

    private fun animateLaunchExit(splash: View, logo: View?, remove: () -> Unit) {
        logo?.let { it.animate().scaleX(1.08f).scaleY(1.08f).setDuration(180L).start() }
        splash.animate().alpha(0f).setDuration(180L).withEndAction { remove() }.start()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED ||
            intent.action == UsbDiskEngine.ACTION_USB_PERMISSION
        ) {
            viewModel.refreshUsbBus()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshRateController.onUserInteraction()
    }

    override fun onPause() {
        super.onPause()
        refreshRateController.onInactive()
    }

    // Called by Activity for every touch, key or trackball event: switch back to the highest rate.
    override fun onUserInteraction() {
        super.onUserInteraction()
        if (::refreshRateController.isInitialized) {
            refreshRateController.onUserInteraction()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && ::refreshRateController.isInitialized) {
            refreshRateController.applyOptimalRefreshRate()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::refreshRateController.isInitialized) {
            refreshRateController.stop()
        }
        runCatching { unregisterReceiver(usbEventReceiver) }
    }

    private fun registerUsbReceiver() {
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbDiskEngine.ACTION_USB_PERMISSION)
        }
        ContextCompat.registerReceiver(this, usbEventReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }
}
