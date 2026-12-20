package com.nim.nimkeyboard

enum class Layer { ENGLISH, SINHALA, SYMBOLS1, SYMBOLS2, EMOJI }

enum class KeyType {
    CHAR, SHIFT, DELETE, ENTER, SPACE,
    TO_SYMBOLS1, TO_SYMBOLS2, TO_LETTERS,
    LANGUAGE, EMOJI, SPACER
}

/**
 * One key.
 *  - label  : what is drawn on the key
 *  - value  : what is typed when the key is tapped (defaults to the label)
 *  - alt    : what is typed on long-press (also drawn as a small hint in the corner)
 *  - weight : relative width inside its row
 */
data class KeyDef(
    val label: String,
    val type: KeyType = KeyType.CHAR,
    val value: String = label,
    val alt: String? = null,
    val weight: Float = 1f
) {
    val isEnglishLetter: Boolean
        get() = type == KeyType.CHAR && label.length == 1 && label[0] in 'a'..'z'
}

/** All keyboard layouts. Every layer has exactly 5 rows so the keyboard never changes height. */
object Layouts {

    // ---- Sinhala dependent vowel signs / joiners (escapes so editors can't mangle them) ----
    private const val HAL = "\u0DCA"                  // ් al-lakuna (hal kirima)
    private const val AELA = "\u0DCF"                 // ා
    private const val KETTI_AEDA = "\u0DD0"           // ැ
    private const val DIGA_AEDA = "\u0DD1"            // ෑ
    private const val KETTI_IS = "\u0DD2"             // ි
    private const val DIGA_IS = "\u0DD3"              // ී
    private const val KETTI_PAA = "\u0DD4"            // ු
    private const val DIGA_PAA = "\u0DD6"             // ූ
    private const val GAETTA = "\u0DD8"               // ෘ
    private const val KOMBUVA = "\u0DD9"              // ෙ
    private const val DIGA_KOMBUVA = "\u0DDA"         // ේ
    private const val KOMBU_DEKA = "\u0DDB"           // ෛ
    private const val KOMBUVA_AELA = "\u0DDC"         // ො
    private const val DIGA_KOMBUVA_AELA = "\u0DDD"    // ෝ
    private const val KOMBUVA_GAYANUKITTA = "\u0DDE"  // ෞ
    private const val ANUSVARAYA = "\u0D82"           // ං
    private const val VISARGAYA = "\u0D83"            // ඃ
    private const val ZWJ = "\u200D"
    private const val RA = "\u0DBB"                   // ර
    private const val YA = "\u0DBA"                   // ය

    private val RAKARANSAYA = HAL + ZWJ + RA          // ්‍ර  (as in ක්‍ර)
    private val YANSAYA = HAL + ZWJ + YA              // ්‍ය  (as in ව්‍ය)
    private val REPAYA = RA + HAL + ZWJ               // ර්‍  (as in ධර්‍ම)

    private const val SINHALA_SHORT = "\u0DC3\u0DD2\u0D82"             // සිං
    private const val SINHALA_NAME = "\u0DC3\u0DD2\u0D82\u0DC4\u0DBD"  // සිංහල

    // ---- small builders ----
    private fun chars(s: String): List<KeyDef> = s.map { KeyDef(it.toString()) }

    private fun withAlts(base: String, alts: String): List<KeyDef> {
        require(base.length == alts.length) { "base/alts length mismatch" }
        return base.indices.map { KeyDef(base[it].toString(), alt = alts[it].toString()) }
    }

    private fun numbers(): List<KeyDef> = chars("1234567890")
    private fun spacer(weight: Float) = KeyDef("", KeyType.SPACER, weight = weight)
    private fun shiftKey() = KeyDef("\u21E7", KeyType.SHIFT, weight = 1.5f)
    private fun deleteKey(weight: Float = 1.5f) = KeyDef("\u232B", KeyType.DELETE, weight = weight)

    private fun letterBottom(langLabel: String, spaceLabel: String, enter: String) = listOf(
        KeyDef("?123", KeyType.TO_SYMBOLS1, weight = 1.4f),
        KeyDef(langLabel, KeyType.LANGUAGE, weight = 1.1f),
        KeyDef("\uD83D\uDE0A", KeyType.EMOJI),
        KeyDef(",", alt = "!"),
        KeyDef(spaceLabel, KeyType.SPACE, value = " ", weight = 3.6f),
        KeyDef(".", alt = "?"),
        KeyDef(enter, KeyType.ENTER, weight = 1.4f)
    )

    private fun symbolBottom(enter: String) = listOf(
        KeyDef("ABC", KeyType.TO_LETTERS, weight = 1.4f),
        KeyDef(","),
        KeyDef("", KeyType.SPACE, value = " ", weight = 4.5f),
        KeyDef("."),
        KeyDef(enter, KeyType.ENTER, weight = 1.4f)
    )

    fun emojiBottomRow(): List<KeyDef> = listOf(
        KeyDef("ABC", KeyType.TO_LETTERS, weight = 2f),
        KeyDef("", KeyType.SPACE, value = " ", weight = 5f),
        deleteKey(2f)
    )

    // ---- layouts ----
    private fun english(enter: String): List<List<KeyDef>> = listOf(
        numbers(),
        chars("qwertyuiop"),
        listOf(spacer(0.5f)) + chars("asdfghjkl") + listOf(spacer(0.5f)),
        listOf(shiftKey()) + chars("zxcvbnm") + listOf(deleteKey()),
        letterBottom(SINHALA_SHORT, "English", enter)
    )

    /**
     * Sinhala: base page = consonants (long-press for the aspirated / rare partner shown in the corner)
     *          shift page = independent vowels, vowel signs (pilla), anusvara, visarga, rakaransaya, yansaya, repaya.
     */
    private fun sinhala(shifted: Boolean, enter: String): List<List<KeyDef>> {
        val body: List<List<KeyDef>> = if (!shifted) {
            listOf(
                withAlts("කගචජටඩතදපබ", "ඛඝඡඣඨඪථධඵභ"),
                withAlts("නමයරලවසහළෆ", "ණඹඤඥඞඟශෂඳඬ"),
                listOf(shiftKey()) +
                    listOf(HAL, AELA, KETTI_AEDA, KETTI_IS, DIGA_IS, KETTI_PAA, DIGA_PAA).map { sign ->
                        KeyDef(sign, alt = if (sign == KETTI_AEDA) DIGA_AEDA else null)
                    } +
                    listOf(deleteKey())
            )
        } else {
            listOf(
                chars("අආඇඈඉඊඋඌඑඒ"),
                chars("ඔඕඓඖඍඦ") +
                    listOf(KOMBUVA, DIGA_KOMBUVA, KOMBUVA_AELA, DIGA_KOMBUVA_AELA).map { KeyDef(it) },
                listOf(shiftKey()) +
                    listOf(
                        KOMBU_DEKA, KOMBUVA_GAYANUKITTA, GAETTA, ANUSVARAYA, VISARGAYA,
                        RAKARANSAYA, YANSAYA, REPAYA
                    ).map { KeyDef(it) } +
                    listOf(deleteKey())
            )
        }
        return listOf(numbers()) + body + listOf(letterBottom("EN", SINHALA_NAME, enter))
    }

    private fun symbols1(enter: String): List<List<KeyDef>> = listOf(
        numbers(),
        chars("@#\$%&-+()/"),
        chars("_=^[]{}<>|"),
        listOf(KeyDef("=\\<", KeyType.TO_SYMBOLS2, weight = 1.5f)) + chars("*\"':;!?") + listOf(deleteKey()),
        symbolBottom(enter)
    )

    private fun symbols2(enter: String): List<List<KeyDef>> = listOf(
        numbers(),
        chars("£€¥₹¢°•√π÷"),
        chars("×¶©®™±~`\\|"),
        listOf(KeyDef("?123", KeyType.TO_SYMBOLS1, weight = 1.5f)) + chars("¿¡…«»‰§") + listOf(deleteKey()),
        symbolBottom(enter)
    )

    fun rows(layer: Layer, shifted: Boolean, enterLabel: String): List<List<KeyDef>> = when (layer) {
        Layer.ENGLISH -> english(enterLabel)
        Layer.SINHALA -> sinhala(shifted, enterLabel)
        Layer.SYMBOLS1 -> symbols1(enterLabel)
        Layer.SYMBOLS2 -> symbols2(enterLabel)
        Layer.EMOJI -> emptyList()
    }

    /** Dependent Sinhala signs look broken on their own, so draw them on a dotted circle (◌). */
    fun displayText(s: String): String {
        if (s.isEmpty()) return s
        val cp = s.codePointAt(0)
        val isSign = cp in 0x0DCA..0x0DDF || cp == 0x0DF2 || cp == 0x0DF3 || cp == 0x0D82 || cp == 0x0D83
        return if (isSign) "\u25CC$s" else s
    }
}
