package com.nim.nimkeyboard

import android.content.Context
import android.content.SharedPreferences

/** Tiny wrapper around SharedPreferences, shared by the settings screen and the keyboard. */
object Prefs {
    private const val NAME = "nimkeyboard_prefs"

    const val KEY_HAPTIC = "haptic"             // Boolean, default true
    const val KEY_SOUND = "sound"               // Boolean, default false
    const val KEY_AUTOCAP = "autocap"           // Boolean, default true
    const val KEY_DOUBLE_SPACE = "double_space" // Boolean, default true
    const val KEY_THEME = "theme"               // "system" | "light" | "dark"
    const val KEY_HEIGHT = "key_height"         // "small" | "medium" | "large"
    const val KEY_LAST_LAYER = "last_layer"     // "ENGLISH" | "SINHALA"

    fun get(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
}
