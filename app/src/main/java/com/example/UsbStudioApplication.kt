package com.example

import android.app.Application
import com.example.ui.AppLook
import dev.sharknado55.serenitykit.Kit

class UsbStudioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Kit.look = AppLook(this)
    }
}
