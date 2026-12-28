package com.example.lifemanager.ui.theme

import android.app.Activity
import android.content.Context
import android.view.WindowManager
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

enum class Accent(val label: String) { LEAF("芽绿"), BLUE("湖蓝"), PLUM("梅紫") }

internal class DeviceAppearance(private val activity: Activity) {
    private val preferences = activity.getSharedPreferences("plan_display", Context.MODE_PRIVATE)
    var accent by mutableStateOf(Accent.entries.firstOrNull { it.name == preferences.getString("accent", null) } ?: Accent.LEAF)
        private set
    var compact by mutableStateOf(preferences.getBoolean("compact", false))
        private set
    var secure by mutableStateOf(preferences.getBoolean("secure", false))
        private set

    init { if (secure) applyScreenGuard(true) }

    fun chooseAccent(value: Accent) {
        preferences.edit().putString("accent", value.name).apply()
        accent = value
    }
    fun useCompactBoard(value: Boolean) {
        preferences.edit().putBoolean("compact", value).apply()
        compact = value
    }
    fun guardScreen(value: Boolean) {
        applyScreenGuard(value)
        preferences.edit().putBoolean("secure", value).apply()
        secure = value
    }
    private fun applyScreenGuard(value: Boolean) {
        if (value) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

internal val LocalAppearance = staticCompositionLocalOf<DeviceAppearance?> { null }

internal fun ColorScheme.withAccent(accent: Accent?, dark: Boolean): ColorScheme {
    if (accent == null || accent == Accent.LEAF) return this
    val blue = accent == Accent.BLUE
    val deep = if (blue) Color(0xff194e77) else Color(0xff693866)
    val soft = if (blue) Color(0xffc9e5ff) else Color(0xffffdcf5)
    val night = if (blue) Color(0xff0c304a) else Color(0xff42173e)
    return copy(primary = if (dark) soft else deep, onPrimary = if (dark) night else Color.White,
        primaryContainer = if (dark) deep else soft, onPrimaryContainer = if (dark) soft else night)
}
