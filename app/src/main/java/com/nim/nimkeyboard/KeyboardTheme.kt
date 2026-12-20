package com.nim.nimkeyboard

import android.graphics.Color

/** Colours used to paint the keyboard. */
data class KeyboardTheme(
    val background: Int,
    val key: Int,
    val keySpecial: Int,
    val keyPressed: Int,
    val text: Int,
    val hint: Int,
    val accent: Int,
    val accentPressed: Int,
    val accentText: Int
) {
    companion object {
        val LIGHT = KeyboardTheme(
            background = Color.parseColor("#E9EDE9"),
            key = Color.parseColor("#FFFFFF"),
            keySpecial = Color.parseColor("#C9D1CA"),
            keyPressed = Color.parseColor("#AEB9B0"),
            text = Color.parseColor("#1B1F1B"),
            hint = Color.parseColor("#6C766D"),
            accent = Color.parseColor("#2E7D32"),
            accentPressed = Color.parseColor("#1B5E20"),
            accentText = Color.parseColor("#FFFFFF")
        )

        val DARK = KeyboardTheme(
            background = Color.parseColor("#1C201D"),
            key = Color.parseColor("#3B413C"),
            keySpecial = Color.parseColor("#2A2F2B"),
            keyPressed = Color.parseColor("#586059"),
            text = Color.parseColor("#F0F4F0"),
            hint = Color.parseColor("#A3ADA4"),
            accent = Color.parseColor("#66BB6A"),
            accentPressed = Color.parseColor("#43A047"),
            accentText = Color.parseColor("#0B2A0E")
        )
    }
}
