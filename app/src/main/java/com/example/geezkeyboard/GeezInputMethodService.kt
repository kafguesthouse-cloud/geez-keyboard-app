package com.example.geezkeyboard

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView

class GeezInputMethodService : InputMethodService() {

    private enum class LayoutMode {
        QWERTY_GEEZ,
        SIMPLE_GEEZ,
        ENGLISH_QWERTY,
        EMOJI
    }

    private var currentMode = LayoutMode.QWERTY_GEEZ
    private var sadisMode = false
    private var isShiftOn = false
    private var isCapsLock = false
    private var lastShiftClickTime = 0L
    private var darkThemeEnabled = true

    // Tracks the previous raw Latin key so multi-letter sounds like "sh", "ch", "ny", "zh" work
    private var pendingLatinBuffer = ""

    private lateinit var rootLayout: LinearLayout
    private lateinit var vowelBar: LinearLayout
    private lateinit var numberRow: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var tvCurrentLayoutLabel: TextView
    private lateinit var btnModeToggle: TextView
    private lateinit var btnSpace: TextView

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var isDeleting = false

    // [0]=1st (ግዕዝ), [1]=2nd (ካዕብ), [2]=3rd (ሳልስ), [3]=4th (ራብዕ), [4]=5th (ኃምስ), [5]=6th (ሳድስ), [6]=7th (ሳብዕ), [7]=labialized
    private val fidelFamilies: Map<Char, List<String>> = mapOf(
        'ሀ' to listOf("ሀ", "ሁ", "ሂ", "ሃ", "ሄ", "ህ", "ሆ"),
        'ለ' to listOf("ለ", "ሉ", "ሊ", "ላ", "ሌ", "ል", "ሎ", "ሏ"),
        'ሐ' to listOf("ሐ", "ሑ", "ሒ", "ሓ", "ሔ", "ሕ", "ሗ"),
        'መ' to listOf("መ", "ሙ", "ሚ", "ማ", "ሜ", "ም", "ሞ", "ሟ"),
        'ሠ' to listOf("ሠ", "ሡ", "ሢ", "ሣ", "ሤ", "ሥ", "ሦ"),
        'ረ' to listOf("ረ", "ሩ", "ሪ", "ራ", "ሬ", "ር", "ሮ", "ሯ"),
        'ሰ' to listOf("ሰ", "ሱ", "ሲ", "ሳ", "ሴ", "ስ", "ሶ", "ሷ"),
        'ሸ' to listOf("ሸ", "ሹ", "ሺ", "ሻ", "ሼ", "ሽ", "ሾ", "ሿ"),
        'ቀ' to listOf("ቀ", "ቁ", "ቂ", "ቃ", "ቄ", "ቅ", "ቆ", "ቋ"),
        'በ' to listOf("በ", "ቡ", "ቢ", "ባ", "ቤ", "ብ", "ቦ", "ቧ"),
        'ቨ' to listOf("ቨ", "ቩ", "ቪ", "ቫ", "ቬ", "ቭ", "ቮ", "ቯ"),
        'ተ' to listOf("ተ", "ቱ", "ቲ", "ታ", "ቴ", "ት", "ቶ", "ቷ"),
        'ቸ' to listOf("ቸ", "ቹ", "ቺ", "ቻ", "ቼ", "ች", "ቾ", "ቿ"),
        'ኀ' to listOf("ኀ", "ኁ", "ኂ", "ኃ", "ኄ", "ኅ", "ኆ", "ኋ"),
        'ነ' to listOf("ነ", "ኑ", "ኒ", "ና", "ኔ", "ን", "ኖ", "ኗ"),
        'ኘ' to listOf("ኘ", "ኙ", "ኚ", "ኛ", "ኜ", "ኝ", "ኞ", "ኟ"),
        'አ' to listOf("አ", "ኡ", "ኢ", "ኣ", "ኤ", "እ", "ኦ"),
        'ከ' to listOf("ከ", "ኩ", "ኪ", "ካ", "ኬ", "ክ", "ኮ", "ኳ"),
        'ኸ' to listOf("ኸ", "ኹ", "ኺ", "ኻ", "ኼ", "ኽ", "ኾ"),
        'ወ' to listOf("ወ", "ዉ", "ዊ", "ዋ", "ዌ", "ው", "ዎ"),
        'ዐ' to listOf("ዐ", "ዑ", "ዒ", "ዓ", "ዔ", "ዕ", "ዖ"),
        'ዘ' to listOf("ዘ", "ዙ", "ዚ", "ዛ", "ዜ", "ዝ", "ዞ", "ዟ"),
        'ዠ' to listOf("ዠ", "ዡ", "ዢ", "ዣ", "ዤ", "ዥ", "ዦ", "ዧ"),
        'የ' to listOf("የ", "ዩ", "ዪ", "ያ", "ዬ", "ይ", "ዮ"),
        'ደ' to listOf("ደ", "ዱ", "ዲ", "ዳ", "ዴ", "ድ", "ዶ", "ዷ"),
        'ጀ' to listOf("ጀ", "ጁ", "ጂ", "ጃ", "ጄ", "ጅ", "ጆ", "ጇ"),
        'ገ' to listOf("ገ", "ጉ", "ጊ", "ጋ", "ጌ", "ግ", "ጎ", "ጓ"),
        'ጠ' to listOf("ጠ", "ጡ", "ጢ", "ጣ", "ጤ", "ጥ", "ጦ", "ጧ"),
        'ጨ' to listOf("ጨ", "ጩ", "ጪ", "ጫ", "ጬ", "ጭ", "ጮ", "ጯ"),
        'ጰ' to listOf("ጰ", "ጱ", "ጲ", "ጳ", "ጴ", "ጵ", "ጶ", "ጷ"),
        'ጸ' to listOf("ጸ", "ጹ", "ጺ", "ጻ", "ጼ", "ጽ", "ጾ", "ጿ"),
        'ፀ' to listOf("ፀ", "ፁ", "ፂ", "ፃ", "ፄ", "ፅ", "ፆ"),
        'ፈ' to listOf("ፈ", "ፉ", "ፊ", "ፋ", "ፌ", "ፍ", "ፎ", "ፏ"),
        'ፐ' to listOf("ፐ", "ፑ", "ፒ", "ፓ", "ፔ", "ፕ", "ፖ", "ፗ")
    )

    private val charToFamily: Map<String, List<String>> by lazy {
        val map = mutableMapOf<String, List<String>>()
        for ((_, forms) in fidelFamilies) {
            for (f in forms) {
                map[f] = forms
            }
        }
        map
    }

    private val latinToBaseConsonant: Map<Char, Char> = mapOf(
        'q' to 'ቀ', 'w' to 'ወ', 'r' to 'ረ', 't' to 'ተ', 'y' to 'የ',
        'p' to 'ፐ', 's' to 'ሰ', 'd' to 'ደ', 'f' to 'ፈ', 'g' to 'ገ',
        'h' to 'ሀ', 'j' to 'ጀ', 'k' to 'ከ', 'l' to 'ለ', 'z' to 'ዘ',
        'x' to 'ሸ', 'c' to 'ቸ', 'v' to 'ቨ', 'b' to 'በ', 'n' to 'ነ', 'm' to 'መ'
    )

    private val digraphToBaseConsonant: Map<String, Char> = mapOf(
        "sh" to 'ሸ',
        "ch" to 'ቸ',
        "ny" to 'ኘ',
        "gn" to 'ኘ',
        "zh" to 'ዠ',
        "ts" to 'ጸ',
        "ph" to 'ጰ'
    )

    // Vowel order index for a, e, i, o, u:
    // Note: in Amharic typing, 'a' -> 4th order (ማ, ሀ, ዛ), 'e' -> 1st order (መ, ሀ, ዘ),
    // 'u' -> 2nd order (ሙ, ሁ, ዙ), 'i' -> 3rd order (ሚ, ሂ, ዚ), 'o' -> 7th order (ሞ, ሆ, ዞ)
    private val vowelCharToOrderIndex: Map<Char, Int> = mapOf(
        'a' to 3,
        'e' to 0,
        'u' to 1,
        'i' to 2,
        'o' to 6
    )

    private val vowelCharToStandaloneGeez: Map<Char, String> = mapOf(
        'a' to "አ",
        'e' to "እ",
        'u' to "ኡ",
        'i' to "ኢ",
        'o' to "ኦ"
    )

    private val qwertyPhoneticRows: List<List<Pair<String, Char>>> = listOf(
        listOf(
            "q" to 'ቀ', "w" to 'ወ', "e" to 'አ', "r" to 'ረ', "t" to 'ተ',
            "y" to 'የ', "u" to 'ኡ', "i" to 'ኢ', "o" to 'ኦ', "p" to 'ፐ'
        ),
        listOf(
            "a" to 'አ', "s" to 'ሰ', "d" to 'ደ', "f" to 'ፈ', "g" to 'ገ',
            "h" to 'ሀ', "j" to 'ጀ', "k" to 'ከ', "l" to 'ለ'
        ),
        listOf(
            "z" to 'ዘ', "x" to 'ሸ', "c" to 'ቸ', "v" to 'ቨ',
            "b" to 'በ', "n" to 'ነ', "m" to 'መ'
        )
    )

    private val simpleGeezRows: List<List<Char>> = listOf(
        listOf('ሀ', 'ለ', 'ሐ', 'መ', 'ሠ', 'ረ', 'ሰ', 'ሸ', 'ቀ', 'በ'),
        listOf('ተ', 'ቸ', 'ኀ', 'ነ', 'ኘ', 'አ', 'ከ', 'ኸ', 'ወ', 'ዐ'),
        listOf('ዘ', 'ዠ', 'የ', 'ደ', 'ጀ', 'ገ', 'ጠ', 'ጨ', 'ጰ', 'ጸ'),
        listOf('ፀ', 'ፈ', 'ፐ')
    )

    private val englishQwertyRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m")
    )

    private val emojiRows: List<List<String>> = listOf(
        listOf("😀", "😂", "😍", "🥰", "😎", "🤩", "🙏", "👍", "❤️", "🔥"),
        listOf("🎉", "✨", "💯", " Ethiopia".trim(), "☕", "🏠", "🌙", "⭐", "✅", "⚡"),
        listOf("😢", "😡", "🤔", "👏", "🤝", "💪", "🎈", "🎁", "📌", "🔔")
    ).map { row -> row.map { if (it == "Ethiopia") "🇪🇹" else it } }

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.keyboard_view, null) as LinearLayout
        rootLayout = root
        vowelBar = root.findViewById(R.id.vowelBar)
        numberRow = root.findViewById(R.id.numberRow)
        keysContainer = root.findViewById(R.id.keysContainer)
        tvCurrentLayoutLabel = root.findViewById(R.id.tvCurrentLayoutLabel)
        btnModeToggle = root.findViewById(R.id.btnModeToggle)
        btnSpace = root.findViewById(R.id.btnSpace)

        setupNumberRow()
        setupControls(root)
        applyThemeColors()
        refreshKeyboard()
        return root
    }

    private fun applyThemeColors() {
        val bg = if (darkThemeEnabled) "#121417" else "#E8ECEF"
        rootLayout.setBackgroundColor(Color.parseColor(bg))
        vowelBar.setBackgroundColor(Color.parseColor(if (darkThemeEnabled) "#1B1E23" else "#D5DCE2"))
    }

    private fun setupNumberRow() {
        numberRow.removeAllViews()
        val nums = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val geezNums = listOf("፩", "፪", "፫", "፬", "፭", "፮", "፯", "፰", "፱", "፲")
        for (i in nums.indices) {
            val n = nums[i]
            val gn = geezNums[i]
            val tv = createKeyView(n, "#E5A93C", 14f)
            tv.setOnClickListener {
                commitText(n)
                pendingLatinBuffer = ""
            }
            tv.setOnLongClickListener {
                commitText(gn)
                pendingLatinBuffer = ""
                true
            }
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            params.setMargins(2, 0, 2, 0)
            numberRow.addView(tv, params)
        }
    }

    private fun setupControls(root: View) {
        root.findViewById<TextView>(R.id.btnLayoutMenu).setOnClickListener {
            showLayoutSelectorDialog()
        }

        btnModeToggle.setOnClickListener {
            sadisMode = !sadisMode
            btnModeToggle.text = if (sadisMode) "ሳድስ" else "ሀግእ"
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnSymbols).setOnClickListener {
            currentMode = if (currentMode == LayoutMode.EMOJI) LayoutMode.QWERTY_GEEZ else LayoutMode.EMOJI
            pendingLatinBuffer = ""
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnLangSwitch).setOnClickListener {
            currentMode = when (currentMode) {
                LayoutMode.QWERTY_GEEZ, LayoutMode.SIMPLE_GEEZ, LayoutMode.EMOJI -> LayoutMode.ENGLISH_QWERTY
                LayoutMode.ENGLISH_QWERTY -> LayoutMode.QWERTY_GEEZ
            }
            pendingLatinBuffer = ""
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnColon).setOnClickListener {
            commitText("፡")
            pendingLatinBuffer = ""
        }

        root.findViewById<TextView>(R.id.btnPeriod).setOnClickListener {
            commitText("።")
            pendingLatinBuffer = ""
        }

        btnSpace.setOnClickListener {
            commitText(" ")
            pendingLatinBuffer = ""
        }

        val btnBackspace = root.findViewById<TextView>(R.id.btnBackspace)
        btnBackspace.setOnClickListener {
            performBackspace()
        }
        btnBackspace.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isDeleting = true
                    repeatHandler.postDelayed(object : Runnable {
                        override fun run() {
                            if (isDeleting) {
                                performBackspace()
                                repeatHandler.postDelayed(this, 65)
                            }
                        }
                    }, 400)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDeleting = false
                }
            }
            false
        }

        root.findViewById<TextView>(R.id.btnEnter).setOnClickListener {
            val ic = currentInputConnection ?: return@setOnClickListener
            val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: 0
            if (action != 0 && action != EditorInfo.IME_ACTION_NONE) {
                ic.performEditorAction(action)
            } else {
                commitText("\n")
            }
            pendingLatinBuffer = ""
        }
    }

    private fun showLayoutSelectorDialog() {
        val options = arrayOf(
            "SIMPLE ሀለሐመ (ሀግእ)",
            "QWERTY ቀወረተ (ሀግእ)",
            "SIMPLE ሀለሐመ (ሳድስ)",
            "QWERTY ቀወረተ (ሳድስ)",
            "USING ENGLISH በእንግሊዝኛ (ሀግእ)",
            "USING ENGLISH በእንግሊዝኛ (ሳድስ)",
            "Theme ቀለም ቀይር (Dark / Light)",
            "Settings የስልክ ኪቦርድ ቅንብር"
        )

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Kaf ግዕዝ — Layout & Options")
        builder.setItems(options) { dialog, which ->
            when (which) {
                0 -> { currentMode = LayoutMode.SIMPLE_GEEZ; sadisMode = false }
                1 -> { currentMode = LayoutMode.QWERTY_GEEZ; sadisMode = false }
                2 -> { currentMode = LayoutMode.SIMPLE_GEEZ; sadisMode = true }
                3 -> { currentMode = LayoutMode.QWERTY_GEEZ; sadisMode = true }
                4 -> { currentMode = LayoutMode.ENGLISH_QWERTY; sadisMode = false }
                5 -> { currentMode = LayoutMode.ENGLISH_QWERTY; sadisMode = true }
                6 -> { darkThemeEnabled = !darkThemeEnabled; applyThemeColors() }
                7 -> {
                    val intent = Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                }
            }
            btnModeToggle.text = if (sadisMode) "ሳድስ" else "ሀግእ"
            pendingLatinBuffer = ""
            refreshKeyboard()
            dialog.dismiss()
        }
        builder.setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }

        val dialog = builder.create()
        dialog.window?.let { win ->
            val token = rootLayout.windowToken
            if (token != null) {
                val lp = win.attributes
                lp.token = token
                lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
                win.attributes = lp
                win.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
            }
        }
        dialog.show()
    }

    private fun performBackspace() {
        currentInputConnection?.deleteSurroundingText(1, 0)
        pendingLatinBuffer = ""
        updateVowelBarFromCursor()
    }

    private fun refreshKeyboard() {
        keysContainer.removeAllViews()

        val isEnglish = currentMode == LayoutMode.ENGLISH_QWERTY
        btnModeToggle.visibility = if (isEnglish || currentMode == LayoutMode.EMOJI) View.INVISIBLE else View.VISIBLE
        btnSpace.text = if (isEnglish) "◀  English  ▶" else "◀  Kaf ግዕዝ  ▶"

        val orderText = if (sadisMode) "ሳድስ" else "ሀግእ"
        tvCurrentLayoutLabel.text = when (currentMode) {
            LayoutMode.QWERTY_GEEZ -> "QWERTY ($orderText)"
            LayoutMode.SIMPLE_GEEZ -> "SIMPLE ($orderText)"
            LayoutMode.ENGLISH_QWERTY -> "ENGLISH QWERTY"
            LayoutMode.EMOJI -> "EMOJI 😊"
        }

        when (currentMode) {
            LayoutMode.QWERTY_GEEZ -> renderPhoneticGeezRows()
            LayoutMode.SIMPLE_GEEZ -> renderSimpleGeezRows()
            LayoutMode.ENGLISH_QWERTY -> renderEnglishRows(englishQwertyRows)
            LayoutMode.EMOJI -> renderSymbolRows(emojiRows)
        }
        updateVowelBarFromCursor()
    }

    private fun renderPhoneticGeezRows() {
        val defaultIdx = if (sadisMode) 5 else 0
        for (row in qwertyPhoneticRows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(44)
                ).apply { setMargins(0, 2, 0, 2) }
            }

            for ((hint, baseChar) in row) {
                val forms = fidelFamilies[baseChar] ?: listOf(baseChar.toString())
                val displayChar = forms.getOrElse(defaultIdx) { forms.first() }
                val tv = createDualLabelKeyView(displayChar, hint)

                tv.setOnClickListener {
                    handlePhoneticKey(hint.first(), displayChar, forms)
                }

                tv.setOnLongClickListener {
                    val rabis = forms.getOrElse(3) { displayChar }
                    commitText(rabis)
                    showVowelBar(forms)
                    pendingLatinBuffer = ""
                    true
                }

                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                params.setMargins(2, 0, 2, 0)
                rowLayout.addView(tv, params)
            }
            keysContainer.addView(rowLayout)
        }
    }

    private fun handlePhoneticKey(latinCh: Char, defaultDisplayChar: String, forms: List<String>) {
        val ic = currentInputConnection ?: return
        val prevChar = ic.getTextBeforeCursor(1, 0)?.toString()

        // 1. Check if this Latin character is a vowel (a, e, i, o, u) following a Geez consonant
        val vowelOrder = vowelCharToOrderIndex[latinCh]
        if (vowelOrder != null && prevChar != null && charToFamily.containsKey(prevChar)) {
            val family = charToFamily[prevChar]!!
            val combined = family.getOrElse(vowelOrder) { family.first() }
            ic.deleteSurroundingText(1, 0)
            ic.commitText(combined, 1)
            showVowelBar(family)
            pendingLatinBuffer = ""
            return
        }

        // 2. Check digraphs like "sh", "ch", "ny", "gn", "zh", "ts", "ph"
        if (pendingLatinBuffer.isNotEmpty()) {
            val combinedPair = pendingLatinBuffer + latinCh
            val digraphBase = digraphToBaseConsonant[combinedPair]
            if (digraphBase != null && prevChar != null && charToFamily.containsKey(prevChar)) {
                val digraphFamily = fidelFamilies[digraphBase]!!
                val digraphChar = digraphFamily.getOrElse(if (sadisMode) 5 else 0) { digraphFamily.first() }
                ic.deleteSurroundingText(1, 0)
                ic.commitText(digraphChar, 1)
                showVowelBar(digraphFamily)
                pendingLatinBuffer = ""
                return
            }
        }

        // 3. If standalone vowel (a, e, i, o, u) with no preceding consonant
        val standaloneVowel = vowelCharToStandaloneGeez[latinCh]
        if (standaloneVowel != null) {
            commitText(standaloneVowel)
            charToFamily[standaloneVowel]?.let { showVowelBar(it) }
            pendingLatinBuffer = ""
            return
        }

        // 4. Standard consonant key
        commitText(defaultDisplayChar)
        showVowelBar(forms)
        pendingLatinBuffer = latinCh.toString()
    }

    private fun renderSimpleGeezRows() {
        val formIndex = if (sadisMode) 5 else 0
        for (row in simpleGeezRows) {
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

                tv.setOnLongClickListener {
                    val rabis = forms.getOrElse(3) { displayChar }
                    commitText(rabis)
                    showVowelBar(forms)
                    true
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
                if (keyText == "SHIFT") {
                    val shiftLabel = if (isCapsLock) "⇪" else "⇧"
                    val shiftColor = if (isShiftOn || isCapsLock) "#E5A93C" else "#FFFFFF"
                    val tv = createKeyView(shiftLabel, shiftColor, 18f)
                    tv.setOnClickListener {
                        val now = System.currentTimeMillis()
                        if (now - lastShiftClickTime < 350) {
                            isCapsLock = !isCapsLock
                            isShiftOn = isCapsLock
                        } else {
                            if (isCapsLock) {
                                isCapsLock = false
                                isShiftOn = false
                            } else {
                                isShiftOn = !isShiftOn
                            }
                        }
                        lastShiftClickTime = now
                        refreshKeyboard()
                    }
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.3f)
                    params.setMargins(2, 0, 2, 0)
                    rowLayout.addView(tv, params)
                } else {
                    val displayed = if (isShiftOn || isCapsLock) keyText.uppercase() else keyText.lowercase()
                    val tv = createKeyView(displayed, "#FFFFFF", 16f)
                    tv.setOnClickListener {
                        commitText(displayed)
                        if (isShiftOn && !isCapsLock) {
                            isShiftOn = false
                            refreshKeyboard()
                        }
                    }
                    tv.setOnLongClickListener {
                        commitText(keyText.uppercase())
                        true
                    }
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    params.setMargins(2, 0, 2, 0)
                    rowLayout.addView(tv, params)
                }
            }
            keysContainer.addView(rowLayout)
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

    private fun createDualLabelKeyView(mainChar: String, hintChar: String): TextView {
        val full = "$mainChar $hintChar"
        val spannable = SpannableString(full)
        val hintStart = mainChar.length + 1
        spannable.setSpan(
            RelativeSizeSpan(0.62f),
            hintStart,
            full.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#8E96A0")),
            hintStart,
            full.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        return TextView(this).apply {
            text = spannable
            setTextColor(Color.parseColor(if (darkThemeEnabled) "#FFFFFF" else "#121417"))
            textSize = 16f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (darkThemeEnabled) "#23262B" else "#FFFFFF"))
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), Color.parseColor(if (darkThemeEnabled) "#34383F" else "#B8C2CC"))
            }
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
                textSize = 16f
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (darkThemeEnabled) "#2A2E35" else "#FFFFFF"))
                    cornerRadius = dp(6).toFloat()
                }
                setOnClickListener {
                    currentInputConnection?.deleteSurroundingText(1, 0)
                    commitText(form)
                    showVowelBar(forms)
                }
            }
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            params.setMargins(2, 2, 2, 2)
            vowelBar.addView(tv, params)
        }
    }

    private fun hideVowelBar() {
        vowelBar.removeAllViews()
        vowelBar.visibility = View.GONE
    }

    private fun createKeyView(label: String, textColorHex: String, sizeSp: Float): TextView {
        val effectiveColor = if (textColorHex == "#FFFFFF" && !darkThemeEnabled) "#121417" else textColorHex
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(effectiveColor))
            textSize = sizeSp
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (darkThemeEnabled) "#23262B" else "#FFFFFF"))
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), Color.parseColor(if (darkThemeEnabled) "#34383F" else "#B8C2CC"))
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
