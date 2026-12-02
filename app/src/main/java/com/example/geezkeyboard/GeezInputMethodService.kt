package com.example.geezkeyboard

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
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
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

    private var lastLatinChar: Char? = null

    private lateinit var rootFrame: FrameLayout
    private lateinit var mainKeyboardColumn: LinearLayout
    private lateinit var layoutPickerOverlay: LinearLayout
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

    // Phonetic QWERTY rows matching the reference layout:
    // Top: q(ቅ), w(ው), e(ን), r(ር), t(ት), y(ይ), u(ኑ), i(ኒ), o(ኖ), p(ፕ)
    // Middle: a(ና), s(ስ), d(ድ), f(ፍ), g(ግ), h(ህ), j(ጅ), k(ክ), l(ል), ie(ሳድስ), ?(ጥያቄ)
    // Bottom: ⇧, z(ዝ), x(ሽ), c(ች), v(ቭ), b(ብ), n(ን), m(ም), ⌫(Delete on right)
    private val qwertyPhoneticRows: List<List<Triple<String, Char, Char>>> = listOf(
        listOf(
            Triple("q", 'ቀ', 'ቅ'),
            Triple("w", 'ወ', 'ው'),
            Triple("e", 'ነ', 'ን'),
            Triple("r", 'ረ', 'ር'),
            Triple("t", 'ተ', 'ት'),
            Triple("y", 'የ', 'ይ'),
            Triple("u", 'ኑ', 'ኑ'),
            Triple("i", 'ኒ', 'ኒ'),
            Triple("o", 'ኖ', 'ኖ'),
            Triple("p", 'ፐ', 'ፕ')
        ),
        listOf(
            Triple("a", 'ና', 'ና'),
            Triple("s", 'ሰ', 'ስ'),
            Triple("d", 'ደ', 'ድ'),
            Triple("f", 'ፍ', 'ፍ'),
            Triple("g", 'ገ', 'ግ'),
            Triple("h", 'ሀ', 'ህ'),
            Triple("j", 'ጀ', 'ጅ'),
            Triple("k", 'ከ', 'ክ'),
            Triple("l", 'ለ', 'ል'),
            Triple("ie", 'ህ', 'ህ'),
            Triple("?", '?', '?')
        ),
        listOf(
            Triple("⇧", ' ', ' '),
            Triple("z", 'ዘ', 'ዝ'),
            Triple("x", 'ሸ', 'ሽ'),
            Triple("c", 'ቸ', 'ች'),
            Triple("v", 'ቨ', 'ቭ'),
            Triple("b", 'በ', 'ብ'),
            Triple("n", 'ነ', 'ን'),
            Triple("m", 'መ', 'ም'),
            Triple("⌫", ' ', ' ')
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
        listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL")
    )

    private val emojiRows: List<List<String>> = listOf(
        listOf("😀", "😂", "😍", "🥰", "😎", "🤩", "🙏", "👍", "❤️", "🔥"),
        listOf("🎉", "✨", "💯", "🇪🇹", "☕", "🏠", "🌙", "⭐", "✅", "⚡"),
        listOf("😢", "😡", "🤔", "👏", "🤝", "💪", "🎈", "🎁", "📌", "🔔")
    )

    // Vowel order mapping:
    // a -> 4th order (ራብዕ: ና, ማ, ሃ)
    // e -> 1st order (ግዕዝ: ነ, መ, ሀ)
    // u -> 2nd order (ካዕብ: ኑ, ሙ, ሁ)
    // i -> 3rd order (ሳልስ: ኒ, ሚ, ሂ)
    // o -> 7th order (ሳብዕ: ኖ, ሞ, ሆ)
    private val vowelToOrderIndex: Map<Char, Int> = mapOf(
        'a' to 3,
        'e' to 0,
        'u' to 1,
        'i' to 2,
        'o' to 6
    )

    private val digraphMap: Map<String, Char> = mapOf(
        "sh" to 'ሸ',
        "ch" to 'ቸ',
        "ny" to 'ኘ',
        "gn" to 'ኘ',
        "zh" to 'ዠ',
        "ts" to 'ጸ',
        "ph" to 'ጰ'
    )

    override fun onCreateInputView(): View {
        val inflated = layoutInflater.inflate(R.layout.keyboard_view, null) as LinearLayout
        rootFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        mainKeyboardColumn = inflated
        vowelBar = inflated.findViewById(R.id.vowelBar)
        numberRow = inflated.findViewById(R.id.numberRow)
        keysContainer = inflated.findViewById(R.id.keysContainer)
        tvCurrentLayoutLabel = inflated.findViewById(R.id.tvCurrentLayoutLabel)
        btnModeToggle = inflated.findViewById(R.id.btnModeToggle)
        btnSpace = inflated.findViewById(R.id.btnSpace)

        // Increase overall keyboard height and row spacing
        vowelBar.layoutParams = vowelBar.layoutParams.apply {
            height = dp(46)
        }
        numberRow.layoutParams = numberRow.layoutParams.apply {
            height = dp(42)
        }
        keysContainer.setPadding(0, dp(2), 0, dp(4))

        setupNumberRow()
        setupControls(inflated)
        buildLayoutPickerOverlay()

        rootFrame.addView(mainKeyboardColumn)
        rootFrame.addView(layoutPickerOverlay)

        applyThemeColors()
        refreshKeyboard()
        return rootFrame
    }

    private fun buildLayoutPickerOverlay() {
        layoutPickerOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setBackgroundColor(Color.parseColor("#121417"))
            setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val items = listOf(
            Triple("SIMPLE", "ሀለሐመ (ሀግእ)", 0),
            Triple("QWERTY", "ቀወረተ (ሀግእ)", 1),
            Triple("SIMPLE", "ሀለሐመ (ሳድስ)", 2),
            Triple("QWERTY", "ቀወረተ (ሳድስ)", 3),
            Triple("USING ENGLISH", "በእንግሊዝኛ (ሀግእ)", 4),
            Triple("USING ENGLISH", "በእንግሊዝኛ (ሳድስ)", 5)
        )

        for (rowIdx in 0 until 3) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                ).apply { setMargins(0, dp(3), 0, dp(3)) }
            }

            for (colIdx in 0 until 2) {
                val entry = items[rowIdx * 2 + colIdx]
                val card = createPickerOptionCard(entry.first, entry.second) {
                    applyPickerSelection(entry.third)
                }
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                params.setMargins(dp(3), 0, dp(3), 0)
                row.addView(card, params)
            }
            layoutPickerOverlay.addView(row)
        }

        val bottomActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply { setMargins(dp(3), dp(4), dp(3), dp(2)) }
        }

        val themeBtn = createSmallActionButton("🎨 Theme") {
            darkThemeEnabled = !darkThemeEnabled
            applyThemeColors()
            refreshKeyboard()
        }
        val settingsBtn = createSmallActionButton("⚙️ Settings") {
            val intent = Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
        val cancelBtn = createSmallActionButton("↩ Cancel") {
            hideLayoutPickerOverlay()
        }

        bottomActionRow.addView(themeBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(0, 0, dp(4), 0) })
        bottomActionRow.addView(settingsBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
        bottomActionRow.addView(cancelBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(dp(4), 0, 0, 0) })
        layoutPickerOverlay.addView(bottomActionRow)
    }

    private fun createPickerOptionCard(title: String, subtitle: String, onClick: () -> Unit): TextView {
        val combined = "$title\n$subtitle"
        val spannable = SpannableString(combined)
        val titleEnd = title.length
        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#E5A93C")),
            0,
            titleEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            RelativeSizeSpan(1.18f),
            0,
            titleEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#D5DCE2")),
            titleEnd + 1,
            combined.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            RelativeSizeSpan(0.85f),
            titleEnd + 1,
            combined.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        return TextView(this).apply {
            text = spannable
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2A2E35"))
                cornerRadius = dp(6).toFloat()
                setStroke(dp(1), Color.parseColor("#3E444E"))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createSmallActionButton(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#E5A93C"))
            textSize = 13f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#23262B"))
                cornerRadius = dp(6).toFloat()
                setStroke(dp(1), Color.parseColor("#3E444E"))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun applyPickerSelection(choice: Int) {
        when (choice) {
            0 -> { currentMode = LayoutMode.SIMPLE_GEEZ; sadisMode = false }
            1 -> { currentMode = LayoutMode.QWERTY_GEEZ; sadisMode = false }
            2 -> { currentMode = LayoutMode.SIMPLE_GEEZ; sadisMode = true }
            3 -> { currentMode = LayoutMode.QWERTY_GEEZ; sadisMode = true }
            4 -> { currentMode = LayoutMode.ENGLISH_QWERTY; sadisMode = false }
            5 -> { currentMode = LayoutMode.ENGLISH_QWERTY; sadisMode = true }
        }
        btnModeToggle.text = if (sadisMode) "ሳድስ" else "ሀግእ"
        lastLatinChar = null
        hideLayoutPickerOverlay()
        refreshKeyboard()
    }

    private fun showLayoutPickerOverlay() {
        layoutPickerOverlay.visibility = View.VISIBLE
        mainKeyboardColumn.visibility = View.INVISIBLE
    }

    private fun hideLayoutPickerOverlay() {
        layoutPickerOverlay.visibility = View.GONE
        mainKeyboardColumn.visibility = View.VISIBLE
    }

    private fun applyThemeColors() {
        val bg = if (darkThemeEnabled) "#121417" else "#E8ECEF"
        rootFrame.setBackgroundColor(Color.parseColor(bg))
        mainKeyboardColumn.setBackgroundColor(Color.parseColor(bg))
        layoutPickerOverlay.setBackgroundColor(Color.parseColor(bg))
        vowelBar.setBackgroundColor(Color.parseColor(if (darkThemeEnabled) "#1B1E23" else "#D5DCE2"))
    }

    private fun setupNumberRow() {
        numberRow.removeAllViews()
        val nums = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val geezNums = listOf("፩", "፪", "፫", "፬", "፭", "፮", "፯", "፰", "፱", "፲")
        for (i in nums.indices) {
            val n = nums[i]
            val gn = geezNums[i]
            val tv = createKeyView(n, "#E5A93C", 15f)
            tv.setOnClickListener {
                commitText(n)
                lastLatinChar = null
            }
            tv.setOnLongClickListener {
                commitText(gn)
                lastLatinChar = null
                true
            }
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            params.setMargins(2, 0, 2, 0)
            numberRow.addView(tv, params)
        }
    }

    private fun setupControls(root: View) {
        root.findViewById<TextView>(R.id.btnLayoutMenu).setOnClickListener {
            showLayoutPickerOverlay()
        }

        btnModeToggle.setOnClickListener {
            sadisMode = !sadisMode
            btnModeToggle.text = if (sadisMode) "ሳድስ" else "ሀግእ"
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnSymbols).setOnClickListener {
            currentMode = if (currentMode == LayoutMode.EMOJI) LayoutMode.QWERTY_GEEZ else LayoutMode.EMOJI
            lastLatinChar = null
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnLangSwitch).setOnClickListener {
            currentMode = when (currentMode) {
                LayoutMode.QWERTY_GEEZ, LayoutMode.SIMPLE_GEEZ, LayoutMode.EMOJI -> LayoutMode.ENGLISH_QWERTY
                LayoutMode.ENGLISH_QWERTY -> LayoutMode.QWERTY_GEEZ
            }
            lastLatinChar = null
            refreshKeyboard()
        }

        root.findViewById<TextView>(R.id.btnColon).setOnClickListener {
            commitText("፡")
            lastLatinChar = null
        }

        root.findViewById<TextView>(R.id.btnPeriod).setOnClickListener {
            commitText("።")
            lastLatinChar = null
        }

        btnSpace.setOnClickListener {
            commitText(" ")
            lastLatinChar = null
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
            lastLatinChar = null
        }
    }

    private fun performBackspace() {
        currentInputConnection?.deleteSurroundingText(1, 0)
        lastLatinChar = null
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
                    dp(52)
                ).apply { setMargins(0, dp(2), 0, dp(2)) }
            }

            for ((hint, firstBase, sadisBase) in row) {
                if (hint == "⌫") {
                    val delView = createKeyView("⌫", "#E5A93C", 18f)
                    delView.setOnClickListener { performBackspace() }
                    delView.setOnTouchListener { _, event ->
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
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> isDeleting = false
                        }
                        false
                    }
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.3f)
                    params.setMargins(2, 0, 2, 0)
                    rowLayout.addView(delView, params)
                    continue
                }

                if (hint == "⇧") {
                    val shiftLabel = if (isCapsLock) "⇪" else "⇧"
                    val shiftColor = if (sadisMode || isShiftOn || isCapsLock) "#E5A93C" else "#FFFFFF"
                    val shiftView = createKeyView(shiftLabel, shiftColor, 18f)
                    shiftView.setOnClickListener {
                        sadisMode = !sadisMode
                        btnModeToggle.text = if (sadisMode) "ሳድስ" else "ሀግእ"
                        refreshKeyboard()
                    }
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.2f)
                    params.setMargins(2, 0, 2, 0)
                    rowLayout.addView(shiftView, params)
                    continue
                }

                if (hint == "ie") {
                    val ieView = createDualLabelKeyView("ህ", "ie")
                    ieView.setOnClickListener {
                        applySadisToPreviousChar()
                    }
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    params.setMargins(2, 0, 2, 0)
                    rowLayout.addView(ieView, params)
                    continue
                }

                if (hint == "?") {
                    val qView = createKeyView("?", "#E5A93C", 18f)
                    qView.setOnClickListener {
                        commitText("?")
                        lastLatinChar = null
                    }
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    params.setMargins(2, 0, 2, 0)
                    rowLayout.addView(qView, params)
                    continue
                }

                val baseChar = if (sadisMode) sadisBase else firstBase
                val forms = fidelFamilies[firstBase] ?: fidelFamilies[baseChar] ?: listOf(baseChar.toString())
                val displayChar = forms.getOrElse(defaultIdx) { forms.first() }
                val tv = createDualLabelKeyView(displayChar, hint)

                tv.setOnClickListener {
                    handlePhoneticKey(hint.first(), displayChar, forms)
                }

                tv.setOnLongClickListener {
                    val rabis = forms.getOrElse(3) { displayChar }
                    commitText(rabis)
                    showVowelBar(forms)
                    lastLatinChar = null
                    true
                }

                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                params.setMargins(2, 0, 2, 0)
                rowLayout.addView(tv, params)
            }
            keysContainer.addView(rowLayout)
        }
    }

    // Converts the character immediately before the cursor to its 6th order (ሳድስ) form when "ie" is pressed
    private fun applySadisToPreviousChar() {
        val ic = currentInputConnection ?: return
        val prev = ic.getTextBeforeCursor(1, 0)?.toString()
        if (prev != null && charToFamily.containsKey(prev)) {
            val family = charToFamily[prev]!!
            val sadisForm = family.getOrElse(5) { prev }
            ic.deleteSurroundingText(1, 0)
            ic.commitText(sadisForm, 1)
            showVowelBar(family)
            lastLatinChar = null
        } else {
            sadisMode = !sadisMode
            btnModeToggle.text = if (sadisMode) "ሳድስ" else "ሀግእ"
            refreshKeyboard()
        }
    }

    private fun handlePhoneticKey(latinCh: Char, defaultDisplayChar: String, forms: List<String>) {
        val ic = currentInputConnection ?: return
        val prevChar = ic.getTextBeforeCursor(1, 0)?.toString()

        // 1. Vowel following a Geez consonant (e.g., n/ን + o -> ኖ, n/ን + a -> ና, m/ም + o -> ሞ)
        val vowelOrder = vowelToOrderIndex[latinCh]
        if (vowelOrder != null && prevChar != null && charToFamily.containsKey(prevChar)) {
            val family = charToFamily[prevChar]!!
            val combined = family.getOrElse(vowelOrder) { family.first() }
            ic.deleteSurroundingText(1, 0)
            ic.commitText(combined, 1)
            showVowelBar(family)
            lastLatinChar = null
            return
        }

        // 2. Digraphs (e.g., s + h -> ሽ, c + h -> ች, n + y -> ኝ, z + h -> ዥ)
        val prevLatin = lastLatinChar
        if (prevLatin != null && prevChar != null && charToFamily.containsKey(prevChar)) {
            val pair = "$prevLatin$latinCh"
            val digraphBase = digraphMap[pair]
            if (digraphBase != null) {
                val digraphFamily = fidelFamilies[digraphBase]!!
                val digraphChar = digraphFamily.getOrElse(if (sadisMode) 5 else 0) { digraphFamily.first() }
                ic.deleteSurroundingText(1, 0)
                ic.commitText(digraphChar, 1)
                showVowelBar(digraphFamily)
                lastLatinChar = null
                return
            }
        }

        // 3. Standalone vowels when no consonant precedes them
        if (vowelOrder != null) {
            val standalone = when (latinCh) {
                'a' -> "አ"
                'e' -> "እ"
                'u' -> "ኡ"
                'i' -> "ኢ"
                'o' -> "ኦ"
                else -> defaultDisplayChar
            }
            commitText(standalone)
            charToFamily[standalone]?.let { showVowelBar(it) }
            lastLatinChar = null
            return
        }

        // 4. Standard consonant key
        commitText(defaultDisplayChar)
        showVowelBar(forms)
        lastLatinChar = latinCh
    }

    private fun renderSimpleGeezRows() {
        val formIndex = if (sadisMode) 5 else 0
        for (row in simpleGeezRows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(52)
                ).apply { setMargins(0, dp(2), 0, dp(2)) }
            }

            for (baseChar in row) {
                val forms = fidelFamilies[baseChar] ?: listOf(baseChar.toString())
                val displayChar = forms.getOrElse(formIndex) { forms.first() }
                val tv = createKeyView(displayChar, "#FFFFFF", 19f)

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
                    dp(52)
                ).apply { setMargins(0, dp(2), 0, dp(2)) }
            }

            for (keyText in row) {
                when (keyText) {
                    "SHIFT" -> {
                        val shiftLabel = if (isCapsLock) "⇪" else "⇧"
                        val shiftColor = if (isShiftOn || isCapsLock) "#E5A93C" else "#FFFFFF"
                        val tv = createKeyView(shiftLabel, shiftColor, 19f)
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
                    }
                    "DEL" -> {
                        val tv = createKeyView("⌫", "#E5A93C", 18f)
                        tv.setOnClickListener { performBackspace() }
                        val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.3f)
                        params.setMargins(2, 0, 2, 0)
                        rowLayout.addView(tv, params)
                    }
                    else -> {
                        val displayed = if (isShiftOn || isCapsLock) keyText.uppercase() else keyText.lowercase()
                        val tv = createKeyView(displayed, "#FFFFFF", 18f)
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
                    dp(52)
                ).apply { setMargins(0, dp(2), 0, dp(2)) }
            }

            for (keyText in row) {
                val tv = createKeyView(keyText, "#E5A93C", 18f)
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
        val full = "$mainChar$hintChar"
        val spannable = SpannableString(full)
        val hintStart = mainChar.length
        spannable.setSpan(
            RelativeSizeSpan(0.54f),
            hintStart,
            full.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#E5A93C")),
            hintStart,
            full.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        return TextView(this).apply {
            text = spannable
            setTextColor(Color.parseColor(if (darkThemeEnabled) "#FFFFFF" else "#121417"))
            textSize = 19f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (darkThemeEnabled) "#23262B" else "#FFFFFF"))
                cornerRadius = dp(6).toFloat()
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
                textSize = 17f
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
                cornerRadius = dp(6).toFloat()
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
