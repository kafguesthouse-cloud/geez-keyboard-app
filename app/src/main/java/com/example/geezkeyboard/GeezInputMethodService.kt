package com.example.geezkeyboard

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView

class GeezInputMethodService : InputMethodService() {

    private enum class LayoutMode {
        QWERTY_GEEZ,
        SIMPLE_GEEZ,
        ENGLISH_QWERTY,
        ENGLISH_ABCDEF,
        SYMBOLS
    }

    private var currentMode = LayoutMode.QWERTY_GEEZ
    private var sadisMode = false // false = ሀግእ (1st order), true = ሳድስ (6th order)

    private lateinit var vowelBar: LinearLayout
    private lateinit var numberRow: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var tvCurrentLayoutLabel: TextView
    private lateinit var btnModeToggle: TextView

    // All 7 orders for every Geez consonant/base: [1st, 2nd, 3rd, 4th, 5th, 6th, 7th]
    private val fidelFamilies: Map<Char, List<String>> = mapOf(
        'ሀ' to listOf("ሀ", "ሁ", "ሂ", "ሃ", "ሄ", "ህ", "ሆ"),
        'ለ' to listOf("ለ", "ሉ", "ሊ", "ላ", "ሌ", "ል", "ሎ"),
        'ሐ' to listOf("ሐ", "ሑ", "ሒ", "ሓ", "ሔ", "ሕ", "ሗ"),
        'መ' to listOf("መ", "ሙ", "ሚ", "ማ", "ሜ", "ም", "ሞ"),
        'ሠ' to listOf("ሠ", "ሡ", "ሢ", "ሣ", "ሤ", "ሥ", "ሦ"),
        'ረ' to listOf("ረ", "ሩ", "ሪ", "ራ", "ሬ", "ር", "ሮ"),
        'ሰ' to listOf("ሰ", "ሱ", "ሲ", "ሳ", "ሴ", "ስ", "ሶ"),
        'ሸ' to listOf("ሸ", "ሹ", "ሺ", "ሻ", "ሼ", "ሽ", "ሾ"),
        'ቀ' to listOf("ቀ", "ቁ", "ቂ", "ቃ", "ቄ", "ቅ", "ቆ"),
        'በ' to listOf("በ", "ቡ", "ቢ", "ባ", "ቤ", "ብ", "ቦ"),
        'ተ' to listOf("ተ", "ቱ", "ቲ", "ታ", "ቴ", "ት", "ቶ"),
        'ቸ' to listOf("ቸ", "ቹ", "ቺ", "ቻ", "ቼ", "ች", "ቾ"),
        'ኀ' to listOf("ኀ", "ኁ", "ኂ", "ኃ", "ኄ", "ኅ", "ኆ"),
        'ነ' to listOf("ነ", "ኑ", "ኒ", "ና", "ኔ", "ን", "ኖ"),
        'ኘ' to listOf("ኘ", "ኙ", "ኚ", "ኛ", "ኜ", "ኝ", "ኞ"),
        'አ' to listOf("አ", "ኡ", "ኢ", "ኣ", "ኤ", "እ", "ኦ"),
        'ከ' to listOf("ከ", "ኩ", "ኪ", "ካ", "ኬ", "ክ", "ኮ"),
        'ኸ' to listOf("ኸ", "ኹ", "ኺ", "ኻ", "ኼ", "ኽ", "ኾ"),
        'ወ' to listOf("ወ", "ዉ", "ዊ", "ዋ", "ዌ", "ው", "ዎ"),
        'ዐ' to listOf("ዐ", "ዑ", "ዒ", "ዓ", "ዔ", "ዕ", "ዖ"),
        'ዘ' to listOf("ዘ", "ዙ", "ዚ", "ዛ", "ዜ", "ዝ", "ዞ"),
        'ዠ' to listOf("ዠ", "ዡ", "ዢ", "ዣ", "ዤ", "ዥ", "ዦ"),
        'የ' to listOf("የ", "ዩ", "ዪ", "ያ", "ዬ", "ይ", "ዮ"),
        'ደ' to listOf("ደ", "ዱ", "ዲ", "ዳ", "ዴ", "ድ", "ዶ"),
        'ጀ' to listOf("ጀ", "ጁ", "ጂ", "ጃ", "ጄ", "ጅ", "ጆ"),
        'ገ' to listOf("ገ", "ጉ", "ጊ", "ጋ", "ጌ", "ግ", "ጎ"),
        'ጠ' to listOf("ጠ", "ጡ", "ጢ", "ጣ", "ጤ", "ጥ", "ጦ"),
        'ጨ' to listOf("ጨ", "ጩ", "ጪ", "ጫ", "ጬ", "ጭ", "ጮ"),
        'ጰ' to listOf("ጰ", "ጱ", "ጲ", "ጳ", "ጴ", "ጵ", "ጶ"),
        'ጸ' to listOf("ጸ", "ጹ", "ጺ", "ጻ", "ጼ", "ጽ", "ጾ"),
        'ፀ' to listOf("ፀ", "ፁ", "ፂ", "ፃ", "ፄ", "ፅ", "ፆ"),
        'ፈ' to listOf("ፈ", "ፉ", "ፊ", "ፋ", "ፌ", "ፍ", "ፎ"),
        'ፐ' to listOf("ፐ", "ፑ", "ፒ", "ፓ", "ፔ", "ፕ", "ፖ")
    )

    // Lookup from any character in a family back to its 7 forms
    private val charToFamily: Map<String, List<String>> by lazy {
        val map = mutableMapOf<String, List<String>>()
        for ((_, forms) in fidelFamilies) {
            for (f in forms) {
                map[f] = forms
            }
        }
        map
    }

    // Phonetic / Latin typing support (e.g., h + a -> ሀ, z + a -> ዛ, r + d -> ርድ)
    private val latinToBase: Map<String, Char> = mapOf(
        "q" to 'ቀ', "w" to 'ወ', "e" to 'አ', "r" to 'ረ', "t" to 'ተ',
        "y" to 'የ', "u" to 'ኡ', "i" to 'ኢ', "o" to 'ኦ', "p" to 'ፐ',
        "a" to 'አ', "s" to 'ሰ', "d" to 'ደ', "f" to 'ፈ', "g" to 'ገ',
        "h" to 'ሀ', "j" to 'ጀ', "k" to 'ከ', "l" to 'ለ', "z" to 'ዘ',
        "x" to 'ሸ', "c" to 'ቸ', "v" to 'ቨ', "b" to 'በ', "n" to 'ነ', "m" to 'መ'
    )

    private val vowelSuffixToIndex: Map<String, Int> = mapOf(
        "e" to 0, "a" to 3, "u" to 1, "i" to 2, "o" to 6
    )

    // QWERTY (ቀወረተ) rows
    private val qwertyGeezRows: List<List<Char>> = listOf(
        listOf('ቀ', 'ወ', 'ዐ', 'ረ', 'ተ', 'የ', 'ኡ', 'ኢ', 'አ', 'ፐ'),
        listOf('አ', 'ሰ', 'ደ', 'ፈ', 'ገ', 'ሀ', 'ጀ', 'ከ', 'ለ'),
        listOf('ዘ', 'ዠ', 'ቸ', 'ሸ', 'በ', 'ነ', 'ኘ', 'መ')
    )

    // SIMPLE (ሀለሐመ) rows
    private val simpleGeezRows: List<List<Char>> = listOf(
        listOf('ሀ', 'ለ', 'ሐ', 'መ', 'ሠ', 'ረ', 'ሰ', 'ሸ', 'ቀ', 'በ'),
        listOf('ተ', 'ቸ', 'ኀ', 'ነ', 'ኘ', 'አ', 'ከ', 'ኸ', 'ወ', 'ዐ'),
        listOf('ዘ', 'ዠ', 'የ', 'ደ', 'ጀ', 'ገ', 'ጠ', 'ጨ', 'ጰ', 'ጸ'),
        listOf('ፀ', 'ፈ', 'ፐ')
    )

    private val englishQwertyRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    private val englishAbcdefRows: List<List<String>> = listOf(
        listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"),
        listOf("k", "l", "m", "n", "o", "p", "q", "r", "s"),
        listOf("t", "u", "v", "w", "x", "y", "z")
    )

    private val symbolRows: List<List<String>> = listOf(
        listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")"),
        listOf("።", "፣", "፤", "፡", "፦", "?", "/", "-", "+", "="),
        listOf("\"", "'", ":", ";", "<", ">", "[", "]", "{", "}")
    )

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.keyboard_view, null)
        vowelBar = root.findViewById(R.id.vowelBar)
        numberRow = root.findViewById(R.id.numberRow)
        keysContainer = root.findViewById(R.id.keysContainer)
        tvCurrentLayoutLabel = root.findViewById(R.id.tvCurrentLayoutLabel)
        btnModeToggle = root.findViewById(R.id.btnModeToggle)

        setupNumberRow()
        setupControls(root)
        refreshKeyboard()
        return root
    }

    private fun setupNumberRow() {
        numberRow.removeAllViews()
        val nums = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        for (n in nums) {
            val tv = createKeyView(n, "#E5A93C", 14f)
            tv.setOnClickListener {
                commitText(n)
            }
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            params.setMargins(2, 0, 2, 0)
            numberRow.addView(tv, params)
        }
    }

    private fun setupControls(root: View) {
        root.findViewById<TextView>(R.id.btnLayoutMenu).setOnClickListener {
            currentMode = when (currentMode) {
                LayoutMode.QWERTY_GEEZ -> LayoutMode.SIMPLE_GEEZ
                LayoutMode.SIMPLE_GEEZ -> LayoutMode.ENGLISH_QWERTY
                LayoutMode.ENGLISH_QWERTY -> LayoutMode.ENGLISH_ABCDEF
                LayoutMode.ENGLISH_ABCDEF -> LayoutMode.QWERTY_GEEZ
                LayoutMode.SYMBOLS -> LayoutMode.QWERTY_GEEZ
            }
            refreshKeyboard()
        }

        btnModeToggle.setOnClickListener {
            sadisMode = !sadisMode
            btnModeToggle.text = if (sadisMode) "ሳድስ" else "ሀግእ"
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnSymbols).setOnClickListener {
            currentMode = if (currentMode == LayoutMode.SYMBOLS) LayoutMode.QWERTY_GEEZ else LayoutMode.SYMBOLS
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnLangSwitch).setOnClickListener {
            currentMode = when (currentMode) {
                LayoutMode.QWERTY_GEEZ, LayoutMode.SIMPLE_GEEZ, LayoutMode.SYMBOLS -> LayoutMode.ENGLISH_QWERTY
                LayoutMode.ENGLISH_QWERTY, LayoutMode.ENGLISH_ABCDEF -> LayoutMode.QWERTY_GEEZ
            }
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnColon).setOnClickListener {
            commitText("፡")
        }

        root.findViewById<TextView>(R.id.btnPeriod).setOnClickListener {
            commitText("።")
        }

        root.findViewById<TextView>(R.id.btnSpace).setOnClickListener {
            commitText(" ")
        }

        root.findViewById<TextView>(R.id.btnBackspace).setOnClickListener {
            currentInputConnection?.deleteSurroundingText(1, 0)
            updateVowelBarFromCursor()
        }

        root.findViewById<TextView>(R.id.btnEnter).setOnClickListener {
            val ic = currentInputConnection ?: return@setOnClickListener
            val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: 0
            if (action != 0 && action != EditorInfo.IME_ACTION_NONE) {
                ic.performEditorAction(action)
            } else {
                commitText("\n")
            }
        }
    }

    private fun refreshKeyboard() {
        keysContainer.removeAllViews()

        val orderText = if (sadisMode) "ሳድስ" else "ሀግእ"
        tvCurrentLayoutLabel.text = when (currentMode) {
            LayoutMode.QWERTY_GEEZ -> "QWERTY ($orderText)"
            LayoutMode.SIMPLE_GEEZ -> "SIMPLE ($orderText)"
            LayoutMode.ENGLISH_QWERTY -> "ENGLISH QWERTY"
            LayoutMode.ENGLISH_ABCDEF -> "ENGLISH ABCDEF"
            LayoutMode.SYMBOLS -> "SYMBOLS (?12)"
        }

        when (currentMode) {
            LayoutMode.QWERTY_GEEZ -> renderGeezRows(qwertyGeezRows)
            LayoutMode.SIMPLE_GEEZ -> renderGeezRows(simpleGeezRows)
            LayoutMode.ENGLISH_QWERTY -> renderEnglishRows(englishQwertyRows)
            LayoutMode.ENGLISH_ABCDEF -> renderEnglishRows(englishAbcdefRows)
            LayoutMode.SYMBOLS -> renderSymbolRows(symbolRows)
        }
        updateVowelBarFromCursor()
    }

    private fun renderGeezRows(rows: List<List<Char>>) {
        val formIndex = if (sadisMode) 5 else 0
        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(44)
                ).apply { setMargins(0, 2, 0, 2) }
            }

            for (baseChar in row) {
                val forms = fidelFamilies[baseChar] ?: listOf(baseChar.toString())
                val displayChar = forms.getOrElse(formIndex) { forms.first() }
                val tv = createKeyView(displayChar, "#FFFFFF", 17f)

                tv.setOnClickListener {
                    commitText(displayChar)
                    showVowelBar(forms)
                }

                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                params.setMargins(2, 0, 2, 0)
                rowLayout.addView(tv, params)
            }
            keysContainer.addView(rowLayout)
        }
    }

    private fun renderEnglishRows(rows: List<List<String>>) {
        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(44)
                ).apply { setMargins(0, 2, 0, 2) }
            }

            for (keyText in row) {
                val tv = createKeyView(keyText, "#FFFFFF", 16f)
                tv.setOnClickListener {
                    handlePhoneticOrEnglishKey(keyText)
                }

                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                params.setMargins(2, 0, 2, 0)
                rowLayout.addView(tv, params)
            }
            keysContainer.addView(rowLayout)
        }
    }

    private fun handlePhoneticOrEnglishKey(keyText: String) {
        val ic = currentInputConnection ?: return
        val prevChar = ic.getTextBeforeCursor(1, 0)?.toString()

        // If previous char is a Geez character and current key is a vowel (a, e, i, o, u), apply vowel order
        val vowelIdx = vowelSuffixToIndex[keyText.lowercase()]
        if (prevChar != null && vowelIdx != null && charToFamily.containsKey(prevChar)) {
            val family = charToFamily[prevChar]!!
            val updated = family.getOrElse(vowelIdx) { family.first() }
            ic.deleteSurroundingText(1, 0)
            ic.commitText(updated, 1)
            showVowelBar(family)
            return
        }

        // Convert Latin letter to Geez consonant/base character
        val mappedBase = latinToBase[keyText.lowercase()]
        if (mappedBase != null) {
            val family = fidelFamilies[mappedBase]
            val initialChar = if (family != null) {
                family.getOrElse(if (sadisMode) 5 else 0) { family.first() }
            } else {
                mappedBase.toString()
            }
            ic.commitText(initialChar, 1)
            if (family != null) showVowelBar(family)
        } else {
            ic.commitText(keyText, 1)
        }
    }

    private fun renderSymbolRows(rows: List<List<String>>) {
        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(44)
                ).apply { setMargins(0, 2, 0, 2) }
            }

            for (keyText in row) {
                val tv = createKeyView(keyText, "#E5A93C", 16f)
                tv.setOnClickListener {
                    commitText(keyText)
                }

                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                params.setMargins(2, 0, 2, 0)
                rowLayout.addView(tv, params)
            }
            keysContainer.addView(rowLayout)
        }
    }

    private fun updateVowelBarFromCursor() {
        val prev = currentInputConnection?.getTextBeforeCursor(1, 0)?.toString()
        val family = if (prev != null) charToFamily[prev] else null
        if (family != null) {
            showVowelBar(family)
        } else {
            hideVowelBar()
        }
    }

    private fun showVowelBar(forms: List<String>) {
        vowelBar.removeAllViews()
        vowelBar.visibility = View.VISIBLE

        for (form in forms) {
            val tv = TextView(this).apply {
                text = form
                setTextColor(Color.parseColor("#E5A93C"))
                textSize = 17f
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2A2E35"))
                    cornerRadius = dp(6).toFloat()
                }
                setOnClickListener {
                    currentInputConnection?.deleteSurroundingText(1, 0)
                    commitText(form)
                    showVowelBar(forms)
                }
            }
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            params.setMargins(3, 2, 3, 2)
            vowelBar.addView(tv, params)
        }
    }

    private fun hideVowelBar() {
        vowelBar.removeAllViews()
        vowelBar.visibility = View.GONE
    }

    private fun createKeyView(label: String, textColorHex: String, sizeSp: Float): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(textColorHex))
            textSize = sizeSp
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#23262B"))
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), Color.parseColor("#34383F"))
            }
        }
    }

    private fun commitText(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
