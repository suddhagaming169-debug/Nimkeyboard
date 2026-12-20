package com.nim.nimkeyboard

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.StateListDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * The keyboard UI. It is built from plain Views (no deprecated KeyboardView) so it is easy to change:
 * layouts live in [Layouts], colours in [KeyboardTheme].
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class NimKeyboardView(context: Context) : LinearLayout(context) {

    interface Listener {
        fun onText(text: String)
        fun onDelete()
        fun onEnter()
        fun onSpace()
        fun onShowImePicker()
        fun onLayerChanged(layer: Layer)
    }

    private enum class ShiftState { OFF, ONCE, LOCK }

    var listener: Listener? = null

    /** The page currently on screen. */
    var layer: Layer = Layer.ENGLISH
        private set

    /** The last letters page used (English or Sinhala) – what "ABC" returns to. */
    var textLayer: Layer = Layer.ENGLISH
        private set

    private val prefs = Prefs.get(context)
    private val uiHandler = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val density = context.resources.displayMetrics.density

    private val padSide = dp(3)
    private val padTop = dp(6)
    private val padBottom = dp(4)

    private var kbTheme = KeyboardTheme.LIGHT
    private var keyHeight = dp(50)
    private var haptic = true
    private var sound = false
    private var enterLabel = "\u21B5"

    private var shift = ShiftState.OFF
    private var lastShiftTap = 0L
    private var renderedShifted = false

    /** Every drawn key with its label view, so labels can be refreshed without rebuilding. */
    private val labelViews = ArrayList<Pair<KeyDef, TextView>>()

    init {
        orientation = VERTICAL
        reloadSettings()
        textLayer =
            if (prefs.getString(Prefs.KEY_LAST_LAYER, null) == Layer.SINHALA.name) Layer.SINHALA
            else Layer.ENGLISH
        layer = textLayer
        setPadding(padSide, padTop, padSide, padBottom)

        // Android 15+ draws keyboards edge-to-edge; keep the keys above the navigation bar.
        if (Build.VERSION.SDK_INT >= 35) {
            setOnApplyWindowInsetsListener { v, insets ->
                val nav = insets.getInsets(WindowInsets.Type.navigationBars()).bottom
                v.setPadding(padSide, padTop, padSide, padBottom + nav)
                insets
            }
        }
        render()
    }

    // ------------------------------------------------------------------ public API

    /** Re-reads the user's settings (theme, key height, haptics...). Call [setLayer] afterwards to redraw. */
    fun reloadSettings() {
        haptic = prefs.getBoolean(Prefs.KEY_HAPTIC, true)
        sound = prefs.getBoolean(Prefs.KEY_SOUND, false)
        kbTheme = when (prefs.getString(Prefs.KEY_THEME, "system")) {
            "light" -> KeyboardTheme.LIGHT
            "dark" -> KeyboardTheme.DARK
            else -> if (isNightMode()) KeyboardTheme.DARK else KeyboardTheme.LIGHT
        }
        keyHeight = dp(
            when (prefs.getString(Prefs.KEY_HEIGHT, "medium")) {
                "small" -> 44
                "large" -> 56
                else -> 50
            }
        )
    }

    fun setEnterLabel(label: String) {
        enterLabel = label
    }

    fun setLayer(newLayer: Layer) {
        if (newLayer == Layer.ENGLISH || newLayer == Layer.SINHALA) {
            textLayer = newLayer
            prefs.edit().putString(Prefs.KEY_LAST_LAYER, newLayer.name).apply()
        }
        layer = newLayer
        shift = ShiftState.OFF
        render()
        listener?.onLayerChanged(newLayer)
    }

    /** Called by the service for automatic capitalisation (start of a sentence). English page only. */
    fun setAutoShift(on: Boolean) {
        if (layer != Layer.ENGLISH || shift == ShiftState.LOCK) return
        val target = if (on) ShiftState.ONCE else ShiftState.OFF
        if (target != shift) {
            shift = target
            syncShift()
        }
    }

    // ------------------------------------------------------------------ rendering

    private fun render() {
        removeAllViews()
        labelViews.clear()
        setBackgroundColor(kbTheme.background)
        renderedShifted = shift != ShiftState.OFF

        if (layer == Layer.EMOJI) {
            renderEmoji()
            return
        }
        for (row in Layouts.rows(layer, renderedShifted, enterLabel)) {
            addView(buildRow(row), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, keyHeight))
        }
    }

    private fun buildRow(defs: List<KeyDef>): LinearLayout {
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        for (def in defs) row.addView(buildKey(def))
        return row
    }

    private fun buildKey(def: KeyDef): View {
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, def.weight)
        if (def.type == KeyType.SPACER) {
            return View(context).apply { layoutParams = lp }
        }

        val container = FrameLayout(context)
        container.layoutParams = lp
        container.background = keyBackground(def)

        val label = TextView(context).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 1
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeFor(def))
            setTextColor(textColorFor(def))
            text = labelFor(def)
        }
        container.addView(
            label,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        // small corner hint for the long-press character
        if (def.type == KeyType.CHAR && def.alt != null) {
            val hint = TextView(context).apply {
                text = Layouts.displayText(def.alt)
                includeFontPadding = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(kbTheme.hint)
            }
            val hlp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            )
            hlp.setMargins(0, dp(5), dp(7), 0)
            container.addView(hint, hlp)
        }

        if (def.type == KeyType.SHIFT) container.isActivated = shift != ShiftState.OFF

        container.contentDescription = describe(def)
        // Real touches are handled by the touch listener (it returns true, so this is only used by accessibility).
        container.setOnClickListener { trigger(def) }
        container.setOnTouchListener(KeyTouchListener(def))

        labelViews.add(def to label)
        return container
    }

    private fun renderEmoji() {
        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val grid = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val perRow = 8

        for (chunk in Emojis.LIST.chunked(perRow)) {
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (i in 0 until perRow) {
                val cell = TextView(context).apply {
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                }
                if (i < chunk.size) {
                    val emoji = chunk[i]
                    cell.text = emoji
                    cell.contentDescription = emoji
                    cell.setOnClickListener {
                        feedback(cell)
                        listener?.onText(emoji)
                    }
                }
                row.addView(cell)
            }
            grid.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)))
        }
        scroll.addView(grid)

        addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, keyHeight * 4))
        addView(
            buildRow(Layouts.emojiBottomRow()),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, keyHeight)
        )
    }

    // ------------------------------------------------------------------ look & feel helpers

    private fun keyBackground(def: KeyDef): Drawable {
        val normal: Int
        val pressed: Int
        when (def.type) {
            KeyType.CHAR, KeyType.SPACE -> {
                normal = kbTheme.key
                pressed = kbTheme.keyPressed
            }
            KeyType.ENTER -> {
                normal = kbTheme.accent
                pressed = kbTheme.accentPressed
            }
            else -> {
                normal = kbTheme.keySpecial
                pressed = kbTheme.keyPressed
            }
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), roundedKey(pressed))
            if (def.type == KeyType.SHIFT) {
                addState(intArrayOf(android.R.attr.state_activated), roundedKey(kbTheme.accent))
            }
            addState(intArrayOf(), roundedKey(normal))
        }
    }

    private fun roundedKey(color: Int): Drawable {
        val shape = GradientDrawable().apply {
            cornerRadius = dpf(7f)
            setColor(color)
        }
        // the inset makes the gap between keys while the whole cell stays touchable
        return InsetDrawable(shape, dp(2), dp(3), dp(2), dp(3))
    }

    private fun textSizeFor(def: KeyDef): Float = when (def.type) {
        KeyType.CHAR -> if (def.label.length > 1) 17f else 20f
        KeyType.SHIFT, KeyType.DELETE, KeyType.EMOJI -> 20f
        KeyType.SPACE -> 12f
        KeyType.ENTER -> if (def.label.length > 1) 14f else 22f
        else -> 14f
    }

    private fun textColorFor(def: KeyDef): Int = when {
        def.type == KeyType.ENTER -> kbTheme.accentText
        def.type == KeyType.SHIFT && shift != ShiftState.OFF -> kbTheme.accentText
        def.type == KeyType.SPACE -> kbTheme.hint
        else -> kbTheme.text
    }

    private fun labelFor(def: KeyDef): String = when {
        def.type == KeyType.SHIFT -> if (shift == ShiftState.LOCK) "\u21EA" else "\u21E7"
        layer == Layer.ENGLISH && def.isEnglishLetter && shift != ShiftState.OFF -> def.label.uppercase()
        else -> Layouts.displayText(def.label)
    }

    private fun describe(def: KeyDef): String = when (def.type) {
        KeyType.DELETE -> "Delete"
        KeyType.SHIFT -> "Shift"
        KeyType.ENTER -> "Enter"
        KeyType.SPACE -> "Space"
        KeyType.LANGUAGE -> "Switch language"
        KeyType.EMOJI -> "Emoji"
        KeyType.TO_SYMBOLS1, KeyType.TO_SYMBOLS2 -> "Symbols"
        KeyType.TO_LETTERS -> "Letters"
        else -> def.label
    }

    private fun refreshLabels() {
        for ((def, tv) in labelViews) {
            tv.text = labelFor(def)
            if (def.type == KeyType.SHIFT) {
                tv.setTextColor(textColorFor(def))
                (tv.parent as? View)?.isActivated = shift != ShiftState.OFF
            }
        }
    }

    /** Makes the screen match the current shift state. */
    private fun syncShift() {
        when (layer) {
            Layer.SINHALA -> if ((shift != ShiftState.OFF) != renderedShifted) post { render() }
            Layer.ENGLISH -> refreshLabels()
            else -> Unit
        }
    }

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun dp(v: Int): Int = (v * density + 0.5f).toInt()
    private fun dpf(v: Float): Float = v * density

    // ------------------------------------------------------------------ key actions

    private fun feedback(v: View) {
        if (haptic) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (sound) audio.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
    }

    private fun trigger(def: KeyDef) {
        when (def.type) {
            KeyType.CHAR -> commitChar(def)
            KeyType.SHIFT -> onShiftTap()
            KeyType.ENTER -> listener?.onEnter()
            KeyType.SPACE -> listener?.onSpace()
            KeyType.DELETE -> listener?.onDelete()
            KeyType.TO_SYMBOLS1 -> post { setLayer(Layer.SYMBOLS1) }
            KeyType.TO_SYMBOLS2 -> post { setLayer(Layer.SYMBOLS2) }
            KeyType.TO_LETTERS -> post { setLayer(textLayer) }
            KeyType.EMOJI -> post { setLayer(Layer.EMOJI) }
            KeyType.LANGUAGE ->
                post { setLayer(if (textLayer == Layer.ENGLISH) Layer.SINHALA else Layer.ENGLISH) }
            KeyType.SPACER -> Unit
        }
    }

    private fun commitChar(def: KeyDef) {
        var text = def.value
        if (layer == Layer.ENGLISH && def.isEnglishLetter && shift != ShiftState.OFF) {
            text = text.uppercase()
        }
        commitString(text)
    }

    private fun commitString(text: String) {
        val consumeShift = shift == ShiftState.ONCE
        if (consumeShift) shift = ShiftState.OFF
        listener?.onText(text) // the service may switch auto-shift back on for the next letter
        if (consumeShift) syncShift()
    }

    private fun onShiftTap() {
        val now = SystemClock.uptimeMillis()
        shift = when (shift) {
            ShiftState.OFF -> ShiftState.ONCE
            ShiftState.ONCE -> if (now - lastShiftTap < 350) ShiftState.LOCK else ShiftState.OFF
            ShiftState.LOCK -> ShiftState.OFF
        }
        lastShiftTap = now
        syncShift()
    }

    override fun onDetachedFromWindow() {
        uiHandler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }

    // ------------------------------------------------------------------ touch handling

    /**
     * Handles one key: instant press feedback, long-press for the corner character,
     * auto-repeat for delete, and cancels when the finger slides off the key.
     */
    private inner class KeyTouchListener(private val def: KeyDef) : View.OnTouchListener {
        private var longPressed = false
        private var cancelled = false
        private var target: View? = null

        private val longPressRunnable = Runnable {
            if (cancelled) return@Runnable
            val altText = def.alt
            if (def.type == KeyType.LANGUAGE) {
                longPressed = true
                target?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                listener?.onShowImePicker()
            } else if (altText != null) {
                longPressed = true
                if (haptic) target?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                commitString(altText)
            }
        }

        private val repeatRunnable = object : Runnable {
            override fun run() {
                if (cancelled) return
                listener?.onDelete()
                uiHandler.postDelayed(this, 45)
            }
        }

        private fun stop() {
            uiHandler.removeCallbacks(longPressRunnable)
            uiHandler.removeCallbacks(repeatRunnable)
        }

        private fun isInside(v: View, e: MotionEvent): Boolean {
            val slop = dp(10)
            return e.x >= -slop && e.x <= v.width + slop && e.y >= -slop && e.y <= v.height + slop
        }

        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    longPressed = false
                    cancelled = false
                    target = v
                    v.isPressed = true
                    feedback(v)
                    val delay = ViewConfiguration.getLongPressTimeout().toLong()
                    when {
                        def.type == KeyType.DELETE -> {
                            listener?.onDelete()
                            uiHandler.postDelayed(repeatRunnable, delay)
                        }
                        def.type == KeyType.LANGUAGE || (def.type == KeyType.CHAR && def.alt != null) ->
                            uiHandler.postDelayed(longPressRunnable, delay)
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!cancelled && !isInside(v, e)) {
                        cancelled = true
                        v.isPressed = false
                        stop()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    stop()
                    if (!cancelled && !longPressed && def.type != KeyType.DELETE) trigger(def)
                }
                MotionEvent.ACTION_CANCEL -> {
                    cancelled = true
                    v.isPressed = false
                    stop()
                }
            }
            return true
        }
    }
}
