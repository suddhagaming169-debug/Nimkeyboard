package com.nim.nimkeyboard

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView

/** Setup screen: enable the keyboard, pick it, try it, and change a few settings. */
class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var tvEnable: TextView
    private lateinit var tvSelect: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs.get(this)

        tvEnable = findViewById(R.id.tvEnableStatus)
        tvSelect = findViewById(R.id.tvSelectStatus)

        findViewById<Button>(R.id.btnEnable).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        findViewById<Button>(R.id.btnSelect).setOnClickListener {
            getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        }

        bindSwitch(R.id.swHaptic, Prefs.KEY_HAPTIC, true)
        bindSwitch(R.id.swSound, Prefs.KEY_SOUND, false)
        bindSwitch(R.id.swAutoCap, Prefs.KEY_AUTOCAP, true)
        bindSwitch(R.id.swDoubleSpace, Prefs.KEY_DOUBLE_SPACE, true)

        bindRadio(
            R.id.rgTheme, Prefs.KEY_THEME, "system",
            mapOf(R.id.rbThemeSystem to "system", R.id.rbThemeLight to "light", R.id.rbThemeDark to "dark")
        )
        bindRadio(
            R.id.rgHeight, Prefs.KEY_HEIGHT, "medium",
            mapOf(R.id.rbHeightSmall to "small", R.id.rbHeightMedium to "medium", R.id.rbHeightLarge to "large")
        )
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val enabled = isKeyboardEnabled()
        val selected = isKeyboardSelected()
        tvEnable.text = getString(if (enabled) R.string.status_enabled else R.string.status_not_enabled)
        tvSelect.text = getString(if (selected) R.string.status_selected else R.string.status_not_selected)
    }

    private fun isKeyboardEnabled(): Boolean {
        val imm = getSystemService(InputMethodManager::class.java)
        return imm.enabledInputMethodList.any { it.packageName == packageName }
    }

    private fun isKeyboardSelected(): Boolean {
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        return current?.startsWith("$packageName/") == true
    }

    private fun bindSwitch(id: Int, key: String, default: Boolean) {
        val toggle = findViewById<Switch>(id)
        toggle.isChecked = prefs.getBoolean(key, default)
        toggle.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean(key, checked).apply()
        }
    }

    private fun bindRadio(groupId: Int, key: String, default: String, options: Map<Int, String>) {
        val group = findViewById<RadioGroup>(groupId)
        val current = prefs.getString(key, default)
        options.entries.firstOrNull { it.value == current }?.let { group.check(it.key) }
        group.setOnCheckedChangeListener { _, checkedId ->
            options[checkedId]?.let { prefs.edit().putString(key, it).apply() }
        }
    }
}
