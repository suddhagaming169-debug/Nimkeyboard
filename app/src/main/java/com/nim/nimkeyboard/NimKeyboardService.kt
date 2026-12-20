package com.nim.nimkeyboard

import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager

/** The input method service: connects [NimKeyboardView] to whatever text field is focused. */
class NimKeyboardService : InputMethodService(), NimKeyboardView.Listener {

    private var keyboardView: NimKeyboardView? = null

    private var lastSpaceTime = 0L
    private var autoCap = true
    private var doubleSpacePeriod = true
    private var proseField = true // false for passwords, e-mail, URLs, numbers...

    override fun onCreateInputView(): View {
        val view = NimKeyboardView(this)
        view.listener = this
        keyboardView = view
        return view
    }

    // Keep the normal (non-fullscreen) keyboard in landscape too.
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val view = keyboardView ?: return
        val editor = info ?: return

        val prefs = Prefs.get(this)
        autoCap = prefs.getBoolean(Prefs.KEY_AUTOCAP, true)
        doubleSpacePeriod = prefs.getBoolean(Prefs.KEY_DOUBLE_SPACE, true)

        val inputClass = editor.inputType and InputType.TYPE_MASK_CLASS
        val variation = editor.inputType and InputType.TYPE_MASK_VARIATION
        proseField = inputClass == InputType.TYPE_CLASS_TEXT && variation !in NON_PROSE_VARIATIONS

        view.reloadSettings()
        view.setEnterLabel(enterLabelFor(editor))

        val target = when (inputClass) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_PHONE,
            InputType.TYPE_CLASS_DATETIME -> Layer.SYMBOLS1
            else -> if (restarting) view.layer else view.textLayer
        }
        view.setLayer(target) // redraws, then calls onLayerChanged -> auto-capitalisation
    }

    // ------------------------------------------------------------------ NimKeyboardView.Listener

    override fun onText(text: String) {
        currentInputConnection?.commitText(text, 1)
        updateAutoCap()
    }

    override fun onDelete() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else if (!ic.deleteSurroundingTextInCodePoints(1, 0)) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        updateAutoCap()
    }

    override fun onSpace() {
        val ic = currentInputConnection ?: return
        val now = SystemClock.uptimeMillis()

        // "word<space><space>"  ->  "word. "
        if (doubleSpacePeriod && proseField && now - lastSpaceTime < 400) {
            val before = ic.getTextBeforeCursor(2, 0)
            if (before != null && before.length == 2 && before[1] == ' ' && endsWord(before[0])) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                lastSpaceTime = 0
                updateAutoCap()
                return
            }
        }
        ic.commitText(" ", 1)
        lastSpaceTime = now
        updateAutoCap()
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        val options = currentInputEditorInfo?.imeOptions ?: 0
        val action = options and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (options and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

        if (!noEnterAction &&
            action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            ic.performEditorAction(action)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
        updateAutoCap()
    }

    override fun onShowImePicker() {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
    }

    override fun onLayerChanged(layer: Layer) {
        if (layer == Layer.ENGLISH) updateAutoCap()
    }

    // ------------------------------------------------------------------ helpers

    private fun updateAutoCap() {
        if (!autoCap) return
        val view = keyboardView ?: return
        val ic = currentInputConnection ?: return
        val editor = currentInputEditorInfo ?: return
        if ((editor.inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return
        view.setAutoShift(ic.getCursorCapsMode(editor.inputType) != 0)
    }

    /** True if [c] can be the last character of a sentence (letters, digits and Sinhala vowel signs). */
    private fun endsWord(c: Char): Boolean {
        if (c.isLetterOrDigit()) return true
        val type = Character.getType(c)
        return type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.NON_SPACING_MARK.toInt()
    }

    private fun enterLabelFor(editor: EditorInfo): String {
        if ((editor.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return "\u21B5"
        return when (editor.imeOptions and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_SEARCH -> "\uD83D\uDD0D"
            EditorInfo.IME_ACTION_SEND -> "Send"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_DONE -> "Done"
            else -> "\u21B5"
        }
    }

    private companion object {
        val NON_PROSE_VARIATIONS = setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_URI,
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
        )
    }
}
