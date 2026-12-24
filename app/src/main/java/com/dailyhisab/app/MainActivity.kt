
package com.dailyhisab.app

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Paint
import android.graphics.Canvas
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.graphics.pdf.PdfDocument
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import android.app.DatePickerDialog
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.text.InputType
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min

class MainActivity : AppCompatActivity() {

    private val navy = Color.rgb(20, 48, 92)
    private val blue = Color.rgb(35, 91, 165)
    private val green = Color.rgb(20, 155, 100)
    private val red = Color.rgb(220, 65, 75)
    private val purple = Color.rgb(125, 75, 190)
    private val bg = Color.rgb(242, 246, 252)
    private val white = Color.WHITE
    private val textColor = Color.rgb(45, 55, 75)

    private val prefs by lazy {
        getSharedPreferences("daily_hisab", MODE_PRIVATE)
    }

    data class Transaction(
        val id: Long,
        val type: String,
        val amount: Double,
        val category: String,
        val note: String,
        val date: String
    )

    private data class MonthlyBudget(
        val incomeTarget: Double,
        val expenseLimit: Double
    )

    private val transactions = mutableListOf<Transaction>()

    private val incomeCategories = mutableListOf(
        "Salary", "Business", "Tuition", "Investment",
        "Gift", "Other Income"
    )

    private val expenseCategories = mutableListOf(
        "Food", "House Rent", "Shopping", "Transport",
        "Electricity & Bills", "Medical", "Education",
        "Mobile & Internet", "Family", "Others"
    )

    private var selectedDate = today()
    private var currentScrollView: ScrollView? = null

    private var pendingPdfMonth = 0
    private var pendingPdfYear = 0

    private val pdfRequestCode = 501
    private val backupRequestCode = 502
    private val restoreRequestCode = 503

    private val monthNames = arrayOf(
        "January", "February", "March", "April",
        "May", "June", "July", "August",
        "September", "October", "November", "December"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)

        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0

        loadData()
        showHome()
    }

    private fun today(): String =
        SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            .format(Calendar.getInstance().time)

    private fun monthKey(month: Int, year: Int): String =
        String.format(Locale.US, "%04d-%02d", year, month)

    private fun saveData() {
        val arr = JSONArray()

        transactions.forEach {
            val o = JSONObject()
            o.put("id", it.id)
            o.put("type", it.type)
            o.put("amount", it.amount)
            o.put("category", it.category)
            o.put("note", it.note)
            o.put("date", it.date)
            arr.put(o)
        }

        prefs.edit()
            .putString("transactions", arr.toString())
            .putString("income_categories", JSONArray(incomeCategories).toString())
            .putString("expense_categories", JSONArray(expenseCategories).toString())
            .apply()
    }

    private fun loadData() {
        try {
            val arr = JSONArray(prefs.getString("transactions", "[]"))

            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                transactions.add(
                    Transaction(
                        o.getLong("id"),
                        o.getString("type"),
                        o.getDouble("amount"),
                        o.getString("category"),
                        o.getString("note"),
                        o.getString("date")
                    )
                )
            }
        } catch (_: Exception) {
        }

        try {
            loadCategories("income_categories", incomeCategories)
        } catch (_: Exception) {
        }

        try {
            loadCategories("expense_categories", expenseCategories)
        } catch (_: Exception) {
        }
    }

    private fun loadCategories(key: String, list: MutableList<String>) {
        val arr = prefs.getString(key, null) ?: return
        val json = JSONArray(arr)

        list.clear()
        for (i in 0 until json.length()) {
            list.add(json.getString(i))
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun rounded(
        color: Int,
        radius: Int = 18,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun makeRoot(): LinearLayout {
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(navy)

            ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
                val bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )
                val ime = insets.getInsets(
                    WindowInsetsCompat.Type.ime()
                )

                view.setPadding(
                    0,
                    bars.top,
                    0,
                    maxOf(bars.bottom, ime.bottom)
                )
                insets
            }
        }
    }

    private fun makeText(
        value: String,
        size: Float = 16f,
        color: Int = textColor,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(5), dp(6), dp(5), dp(6))
        }
    }

    private fun button(
        value: String,
        color: Int = navy,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = value
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            isAllCaps = false
            background = rounded(color, 14)
            elevation = dp(3).toFloat()
            setPadding(dp(12), dp(10), dp(12), dp(10))
            minHeight = dp(52)
            stateListAnimator = null
            setOnClickListener { action() }
        }
    }

    private fun addSpace(layout: LinearLayout, height: Int = 12) {
        layout.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun showPage(
        title: String
    ): Pair<LinearLayout, LinearLayout> {

        val root = makeRoot()

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setBackgroundColor(navy)
        }

        val heading = TextView(this).apply {
            text = title
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER_VERTICAL
        }

        header.addView(
            heading,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        root.addView(header)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            clipToPadding = false
            isFillViewport = true
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }

        scroll.addView(content)
        currentScrollView = scroll

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(root)
        ViewCompat.requestApplyInsets(root)

        return Pair(root, content)
    }

    private fun addBack(layout: LinearLayout) {
        addSpace(layout, 18)
        layout.addView(
            button("←  Back to Home", blue) {
                showHome()
            }
        )
    }

    private fun money(value: Double): String =
        String.format(Locale.US, "%,.2f", value)

    private fun card(
        layout: LinearLayout,
        color: Int = white,
        margin: Int = 7,
        content: LinearLayout.() -> Unit
    ): LinearLayout {

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            background = rounded(color, 18)
            elevation = dp(2).toFloat()
            content()
        }

        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, dp(margin), 0, dp(margin))
        layout.addView(box, params)

        return box
    }

    private fun monthTransactions(month: Int, year: Int): List<Transaction> {
        val key = "-%02d-%04d".format(Locale.US, month, year)
        return transactions.filter { it.date.endsWith(key) }
    }

    private fun getMonthlyBudget(key: String): MonthlyBudget {
        return try {
            val all = JSONObject(prefs.getString("monthly_budgets", "{}") ?: "{}")
            val item = all.optJSONObject(key) ?: JSONObject()
            MonthlyBudget(
                item.optDouble("incomeTarget", 0.0),
                item.optDouble("expenseLimit", 0.0)
            )
        } catch (_: Exception) {
            MonthlyBudget(0.0, 0.0)
        }
    }

    private fun saveMonthlyBudget(
        key: String,
        incomeTarget: Double,
        expenseLimit: Double
    ) {
        try {
            val all = JSONObject(prefs.getString("monthly_budgets", "{}") ?: "{}")
            val item = JSONObject()
            item.put("incomeTarget", incomeTarget)
            item.put("expenseLimit", expenseLimit)
            all.put(key, item)

            prefs.edit()
                .putString("monthly_budgets", all.toString())
                .apply()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not save budget", Toast.LENGTH_SHORT).show()
        }
    }

    private inner class ProgressRing(
        private val progress: Float,
        private val ringColor: Int,
        private val trackColor: Int,
        private val centerText: String
    ) : View(this) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val side = min(width, height).toFloat()
            val stroke = dp(11).toFloat()
            val inset = stroke / 2f + dp(5)

            val rect = RectF(
                (width - side) / 2f + inset,
                (height - side) / 2f + inset,
                (width + side) / 2f - inset,
                (height + side) / 2f - inset
            )

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = trackColor
            canvas.drawArc(rect, -90f, 360f, false, paint)

            paint.color = ringColor
            canvas.drawArc(
                rect,
                -90f,
                360f * progress.coerceIn(0f, 1f),
                false,
                paint
            )

            paint.style = Paint.Style.FILL
            paint.color = navy
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textSize = dp(19).toFloat()

            val x = width / 2f
            val y = height / 2f - (paint.ascent() + paint.descent()) / 2f
            canvas.drawText(centerText, x, y, paint)
        }
    }

    private fun addProgressCard(
        parent: LinearLayout,
        title: String,
        actual: Double,
        target: Double,
        color: Int,
        track: Int,
        isExpense: Boolean
    ) {
        card(parent, white, 4) {
            addView(makeText(title, 14f, color, true))

            val percentage = if (target > 0) actual / target else 0.0
            val progress = percentage.coerceIn(0.0, 1.0).toFloat()

            val percentText = if (target > 0) {
                "${(percentage * 100).toInt()}%"
            } else {
                "—"
            }

            val ring = ProgressRing(progress, color, track, percentText)

            addView(
                ring,
                LinearLayout.LayoutParams(dp(138), dp(138)).apply {
                    gravity = Gravity.CENTER
                    topMargin = dp(5)
                    bottomMargin = dp(5)
                }
            )

            addView(makeText("Actual: ₹${money(actual)}", 13f, navy, true))

            addView(
                makeText(
                    (if (isExpense) "Limit: " else "Target: ") +
                            "₹${money(target)}",
                    12f, Color.GRAY
                )
            )

            if (target <= 0) {
                addView(
                    makeText(
                        "Set a monthly ${if (isExpense) "limit" else "target"}",
                        11f, Color.GRAY
                    )
                )
            } else if (isExpense && actual > target) {
                addView(makeText("⚠ Budget limit exceeded", 12f, red, true))
            } else if (!isExpense && actual >= target) {
                addView(makeText("✓ Monthly target achieved", 12f, green, true))
            }
        }
    }

    private fun showHome() {
        val (_, content) = showPage("DAILY HISAB")

        val subtitle = makeText(
            "YOUR PERSONAL MONEY MANAGER",
            12f, blue, true
        )
        subtitle.gravity = Gravity.CENTER
        content.addView(subtitle)

        addSpace(content, 12)

        val allIncome = transactions
            .filter { it.type == "Income" }
            .sumOf { it.amount }

        val allExpense = transactions
            .filter { it.type == "Expense" }
            .sumOf { it.amount }

        val balance = allIncome - allExpense

        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)

        val thisMonth = monthTransactions(month, year)

        val monthlyIncome = thisMonth
            .filter { it.type == "Income" }
            .sumOf { it.amount }

        val monthlyExpense = thisMonth
            .filter { it.type == "Expense" }
            .sumOf { it.amount }

        val budget = getMonthlyBudget(monthKey(month, year))

        card(content, navy, 4) {
            addView(
                makeText(
                    SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                        .format(cal.time).uppercase(Locale.getDefault()),
                    15f, white, true
                )
            )
            addView(makeText("MONTHLY PROGRESS", 12f, Color.rgb(210, 225, 245), true))
        }

        val ringRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val incomeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }

        val expenseCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }

        addProgressCard(
            incomeCard, "INCOME TARGET",
            monthlyIncome, budget.incomeTarget,
            green, Color.rgb(218, 242, 230), false
        )

        addProgressCard(
            expenseCard, "EXPENSE LIMIT",
            monthlyExpense, budget.expenseLimit,
            red, Color.rgb(250, 222, 225), true
        )

        ringRow.addView(incomeCard)
        ringRow.addView(expenseCard)
        content.addView(ringRow)

        content.addView(
            button("⚙  SET MONTHLY TARGET & LIMIT", purple) {
                showMonthlyBudget()
            }
        )

        addSpace(content, 12)

        val summaryRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        fun miniSummary(title: String, amount: Double, color: Int, symbol: String) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(13), dp(10), dp(13))
                background = rounded(color, 16)
                elevation = dp(2).toFloat()
                addView(makeText(symbol, 23f, white, true))
                addView(makeText(title, 11f, white, true))
                addView(makeText("₹${money(amount)}", 15f, white, true))
            }

            val p = LinearLayout.LayoutParams(0, -2, 1f)
            p.setMargins(dp(3), 0, dp(3), 0)
            summaryRow.addView(item, p)
        }

        miniSummary("TOTAL INCOME", allIncome, green, "↗")
        miniSummary("TOTAL EXPENSE", allExpense, red, "↘")
        content.addView(summaryRow)

        addSpace(content, 10)

        card(content, navy, 4) {
            addView(makeText("CURRENT BALANCE", 13f, white, true))
            addView(
                makeText(
                    "₹ ${money(balance)}",
                    27f, Color.rgb(255, 220, 75), true
                )
            )
            addView(makeText("All-time balance", 11f, Color.LTGRAY))
        }

        addSpace(content, 16)

        content.addView(button("＋   ADD INCOME", green) {
            showEntry("Income")
        })

        addSpace(content, 9)

        content.addView(button("－   ADD EXPENSE", red) {
            showEntry("Expense")
        })

        addSpace(content, 9)

        content.addView(button("◷   TRANSACTION HISTORY", blue) {
            showHistory()
        })

        addSpace(content, 9)

        content.addView(button("▥   MONTHLY REPORT", purple) {
            showReport()
        })

        addSpace(content, 9)

        content.addView(button("⚙   MANAGE CATEGORIES", navy) {
            showCategories()
        })

        addSpace(content, 9)

        content.addView(button("💾   BACKUP & RESTORE", purple) {
            showBackupRestore()
        })

        addSpace(content, 22)

        val footer = makeText(
            "DAILY HISAB  •  YOUR MONEY, YOUR CONTROL",
            11f, Color.GRAY, true
        )
        footer.gravity = Gravity.CENTER
        content.addView(footer)
    }

    private fun showMonthlyBudget() {
        val (_, content) = showPage("MONTHLY TARGET & LIMIT")

        val cal = Calendar.getInstance()

        val monthSpinner = Spinner(this)
        monthSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            monthNames
        )
        monthSpinner.setSelection(cal.get(Calendar.MONTH))

        val years = (
            (cal.get(Calendar.YEAR) - 5)..(cal.get(Calendar.YEAR) + 5)
        ).map { it.toString() }.toTypedArray()

        val yearSpinner = Spinner(this)
        yearSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            years
        )
        yearSpinner.setSelection(years.indexOf(cal.get(Calendar.YEAR).toString()))

        content.addView(makeText("SELECT MONTH", 14f, navy, true))
        content.addView(monthSpinner)

        content.addView(makeText("SELECT YEAR", 14f, navy, true))
        content.addView(yearSpinner)

        addSpace(content)

        content.addView(makeText("MONTHLY INCOME TARGET (₹)", 14f, green, true))

        val incomeInput = EditText(this).apply {
            hint = "Example: 20000"
            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
            textSize = 17f
            setSingleLine()
            background = rounded(white, 12, Color.LTGRAY)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        content.addView(incomeInput)

        addSpace(content)

        content.addView(makeText("MONTHLY EXPENSE LIMIT (₹)", 14f, red, true))

        val expenseInput = EditText(this).apply {
            hint = "Example: 10000"
            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
            textSize = 17f
            setSingleLine()
            background = rounded(white, 12, Color.LTGRAY)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        content.addView(expenseInput)

        fun selectedKey(): String {
            val m = monthSpinner.selectedItemPosition + 1
            val y = yearSpinner.selectedItem.toString().toInt()
            return monthKey(m, y)
        }

        fun loadSelectedBudget() {
            val budget = getMonthlyBudget(selectedKey())
            incomeInput.setText(
                if (budget.incomeTarget > 0) budget.incomeTarget.toString() else ""
            )
            expenseInput.setText(
                if (budget.expenseLimit > 0) budget.expenseLimit.toString() else ""
            )
        }

        val selectionListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}

            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                loadSelectedBudget()
            }
        }

        monthSpinner.onItemSelectedListener = selectionListener
        yearSpinner.onItemSelectedListener = selectionListener

        loadSelectedBudget()

        addSpace(content, 18)

        content.addView(button("SAVE MONTHLY TARGET & LIMIT", green) {
            val incomeTarget = incomeInput.text.toString()
                .trim().toDoubleOrNull() ?: 0.0

            val expenseLimit = expenseInput.text.toString()
                .trim().toDoubleOrNull() ?: 0.0

            if (incomeTarget < 0 || expenseLimit < 0) {
                Toast.makeText(this, "Enter valid amounts", Toast.LENGTH_SHORT).show()
                return@button
            }

            saveMonthlyBudget(selectedKey(), incomeTarget, expenseLimit)

            Toast.makeText(
                this,
                "Monthly target and limit saved",
                Toast.LENGTH_SHORT
            ).show()

            showHome()
        })

        addSpace(content, 8)

        content.addView(
            makeText(
                "প্রতিটি মাসের Target ও Limit আলাদাভাবে সংরক্ষিত হবে।",
                12f, Color.GRAY
            )
        )

        addBack(content)
    }

    private fun showEntry(type: String) {
        val (_, content) = showPage("ADD $type")

        selectedDate = today()

        val categories = if (type == "Income") incomeCategories
        else expenseCategories

        content.addView(
            makeText(
                if (type == "Income") "↗  INCOME ENTRY" else "↘  EXPENSE ENTRY",
                20f,
                if (type == "Income") green else red,
                true
            )
        )

        addSpace(content, 10)

        content.addView(makeText("Amount (₹)", 15f, navy, true))

        val amount = EditText(this).apply {
            hint = "Enter amount"
            inputType = InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
            textSize = 18f
            setSingleLine()
            background = rounded(white, 12, Color.LTGRAY)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        content.addView(amount)

        addSpace(content)

        content.addView(makeText("Category", 15f, navy, true))

        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        card(content) {
            addView(spinner)
        }

        addSpace(content)

        content.addView(makeText("Date", 15f, navy, true))

        val dateButton = button(selectedDate, blue) {}
        dateButton.setOnClickListener {
            chooseDate { date ->
                selectedDate = date
                dateButton.text = date
            }
        }

        content.addView(dateButton)

        addSpace(content)

        content.addView(makeText("Note / Description", 15f, navy, true))

        val note = EditText(this).apply {
            hint = "Optional description"
            textSize = 15f
            background = rounded(white, 12, Color.LTGRAY)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minHeight = dp(70)
            gravity = Gravity.TOP
        }

        content.addView(note)

        note.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                currentScrollView?.post {
                    currentScrollView?.smoothScrollTo(0, content.height)
                }
            }
        }

        addSpace(content, 20)

        content.addView(
            button(
                "SAVE $type",
                if (type == "Income") green else red
            ) {
                val value = amount.text.toString().toDoubleOrNull()

                if (value == null || value <= 0) {
                    amount.error = "Enter a valid amount"
                    return@button
                }

                val selected = spinner.selectedItem?.toString()
                    ?: categories.first()

                transactions.add(
                    Transaction(
                        System.currentTimeMillis(),
                        type,
                        value,
                        selected,
                        note.text.toString(),
                        selectedDate
                    )
                )

                saveData()

                Toast.makeText(
                    this,
                    "$type saved successfully",
                    Toast.LENGTH_SHORT
                ).show()

                showHome()
            }
        )

        addBack(content)
    }

    private fun chooseDate(onSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->
                val date = String.format(
                    Locale.US,
                    "%02d-%02d-%04d",
                    day,
                    month + 1,
                    year
                )
                onSelected(date)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showHistory() {
        val (_, content) = showPage("TRANSACTION HISTORY")

        content.addView(
            makeText("RECENT TRANSACTIONS", 18f, navy, true)
        )

        val result = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(result)

        fun showTransactions(list: List<Transaction>, heading: String) {
            result.removeAllViews()

            result.addView(makeText(heading, 17f, blue, true))

            if (list.isEmpty()) {
                result.addView(
                    makeText("No transactions found.", 14f, Color.GRAY)
                )
                return
            }

            val income = list.filter { it.type == "Income" }
                .sumOf { it.amount }

            val expense = list.filter { it.type == "Expense" }
                .sumOf { it.amount }

            card(result, navy) {
                addView(makeText("INCOME: ₹${money(income)}", 14f, white, true))
                addView(makeText("EXPENSE: ₹${money(expense)}", 14f, white, true))
                addView(
                    makeText(
                        "BALANCE: ₹${money(income - expense)}",
                        15f, Color.rgb(255, 220, 75), true
                    )
                )
            }

            list.sortedByDescending { it.id }.forEach { t ->
                val color = if (t.type == "Income") green else red
                val symbol = if (t.type == "Income") "↗" else "↘"

                card(result, white, 5) {
                    val row = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }

                    val icon = TextView(this@MainActivity).apply {
                        text = symbol
                        textSize = 22f
                        gravity = Gravity.CENTER
                        setTextColor(white)
                        background = rounded(color, 30)
                        setPadding(dp(12), dp(8), dp(12), dp(8))
                    }

                    row.addView(icon)

                    val details = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(10), 0, 0, 0)
                        addView(makeText(t.category, 15f, navy, true))
                        addView(makeText(t.date, 12f, Color.GRAY))
                    }

                    row.addView(
                        details,
                        LinearLayout.LayoutParams(0, -2, 1f)
                    )

                    addView(row)

                    addView(
                        makeText(
                            "${t.type}: ₹${money(t.amount)}",
                            17f, color, true
                        )
                    )

                    if (t.note.isNotBlank()) {
                        addView(makeText(t.note, 13f, Color.GRAY))
                    }

                    addView(button("DELETE", red) {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("Delete transaction?")
                            .setMessage("Are you sure you want to delete this entry?")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Delete") { _, _ ->
                                transactions.removeAll { it.id == t.id }
                                saveData()
                                showHistory()
                            }
                            .show()
                    })
                }
            }
        }

        showTransactions(
            transactions.sortedByDescending { it.id }.take(5),
            "LATEST 5 TRANSACTIONS"
        )

        addSpace(content, 15)

        content.addView(
            makeText("MONTH-WISE HISTORY", 17f, navy, true)
        )

        val cal = Calendar.getInstance()

        val monthSpinner = Spinner(this)
        monthSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            monthNames
        )
        monthSpinner.setSelection(cal.get(Calendar.MONTH))

        val years = (
            (cal.get(Calendar.YEAR) - 5)..(cal.get(Calendar.YEAR) + 1)
        ).map { it.toString() }.toTypedArray()

        val yearSpinner = Spinner(this)
        yearSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            years
        )
        yearSpinner.setSelection(
            years.indexOf(cal.get(Calendar.YEAR).toString())
        )

        content.addView(makeText("Select Month", 14f, navy, true))
        content.addView(monthSpinner)

        content.addView(makeText("Select Year", 14f, navy, true))
        content.addView(yearSpinner)

        content.addView(
            button("VIEW MONTHLY HISTORY", blue) {
                val month = monthSpinner.selectedItemPosition + 1
                val year = yearSpinner.selectedItem.toString().toInt()

                showTransactions(
                    monthTransactions(month, year),
                    "${monthNames[month - 1]} $year"
                )
            }
        )

        addSpace(content, 10)

        content.addView(
            button("SELECT A DATE", purple) {
                val now = Calendar.getInstance()

                DatePickerDialog(
                    this,
                    { _, year, month, day ->
                        val date = String.format(
                            Locale.US,
                            "%02d-%02d-%04d",
                            day, month + 1, year
                        )

                        val filtered = transactions.filter {
                            it.date == date
                        }

                        showTransactions(filtered, "HISTORY: $date")
                    },
                    now.get(Calendar.YEAR),
                    now.get(Calendar.MONTH),
                    now.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
        )

        addSpace(content, 10)

        content.addView(
            button("SHOW LATEST 5", green) {
                showTransactions(
                    transactions.sortedByDescending { it.id }.take(5),
                    "LATEST 5 TRANSACTIONS"
                )
            }
        )

        addSpace(content, 10)

        content.addView(
            button("DOWNLOAD MONTHLY REPORT PDF", navy) {
                val month = monthSpinner.selectedItemPosition + 1
                val year = yearSpinner.selectedItem.toString().toInt()

                pendingPdfMonth = month
                pendingPdfYear = year

                val filename = String.format(
                    Locale.US,
                    "DAILY_HISAB_%04d_%02d.pdf",
                    year, month
                )

                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_TITLE, filename)
                }

                startActivityForResult(intent, pdfRequestCode)
            }
        )

        addBack(content)
    }

    private fun addCategoryReport(
        result: LinearLayout,
        list: List<Transaction>,
        type: String,
        total: Double,
        color: Int
    ) {
        result.addView(
            makeText(
                if (type == "Income") "INCOME BY CATEGORY"
                else "EXPENSE BY CATEGORY",
                18f, navy, true
            )
        )

        val grouped = list
            .filter { it.type == type }
            .groupBy { it.category }
            .mapValues { entry ->
                entry.value.sumOf { it.amount }
            }
            .toList()
            .sortedByDescending { it.second }

        if (grouped.isEmpty()) {
            result.addView(
                makeText(
                    "No ${type.lowercase(Locale.getDefault())} in this month.",
                    14f, Color.GRAY
                )
            )
        }

        grouped.forEach { (name, value) ->
            val percent = if (total > 0) {
                (value / total * 100).toInt().coerceIn(0, 100)
            } else 0

            card(result, white, 4) {
                addView(makeText(name, 14f, navy, true))
                addView(
                    makeText(
                        "₹ ${money(value)}  ($percent%)",
                        14f, color, true
                    )
                )

                val bar = ProgressBar(
                    this@MainActivity,
                    null,
                    android.R.attr.progressBarStyleHorizontal
                )

                bar.max = 100
                bar.progress = percent
                bar.progressTintList = ColorStateList.valueOf(color)

                addView(
                    bar,
                    LinearLayout.LayoutParams(-1, dp(12))
                )
            }
        }

        addSpace(result, 12)
    }

    private fun showReport() {
        val (_, content) = showPage("MONTHLY REPORT")

        val cal = Calendar.getInstance()

        val monthSpinner = Spinner(this)
        monthSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            monthNames
        )
        monthSpinner.setSelection(cal.get(Calendar.MONTH))

        val years = (
            (cal.get(Calendar.YEAR) - 5)..(cal.get(Calendar.YEAR) + 1)
        ).map { it.toString() }.toTypedArray()

        val yearSpinner = Spinner(this)
        yearSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            years
        )
        yearSpinner.setSelection(
            years.indexOf(cal.get(Calendar.YEAR).toString())
        )

        content.addView(makeText("SELECT MONTH", 14f, navy, true))
        content.addView(monthSpinner)

        content.addView(makeText("SELECT YEAR", 14f, navy, true))
        content.addView(yearSpinner)

        addSpace(content)

        val result = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(result)

        fun updateReport() {
            result.removeAllViews()

            val month = monthSpinner.selectedItemPosition + 1
            val year = yearSpinner.selectedItem.toString().toInt()

            val list = monthTransactions(month, year)

            val income = list.filter { it.type == "Income" }
                .sumOf { it.amount }

            val expense = list.filter { it.type == "Expense" }
                .sumOf { it.amount }

            val savings = income - expense

            card(result, white) {
                addView(makeText("TOTAL INCOME", 13f, green, true))
                addView(makeText("₹ ${money(income)}", 21f, green, true))
            }

            card(result, white) {
                addView(makeText("TOTAL EXPENSE", 13f, red, true))
                addView(makeText("₹ ${money(expense)}", 21f, red, true))
            }

            card(result, navy) {
                addView(makeText("SAVINGS", 13f, white, true))
                addView(
                    makeText(
                        "₹ ${money(savings)}",
                        23f, Color.rgb(255, 220, 75), true
                    )
                )
            }

            addSpace(result, 12)

            addCategoryReport(result, list, "Income", income, green)
            addCategoryReport(result, list, "Expense", expense, red)
        }

        content.addView(
            button("↻   SHOW REPORT", blue) {
                updateReport()
            }
        )

        updateReport()
        addBack(content)
    }

    private fun showCategories() {
        val (_, content) = showPage("MANAGE CATEGORIES")

        content.addView(
            makeText("INCOME CATEGORIES", 18f, green, true)
        )

        categorySection(content, incomeCategories, "Income")

        addSpace(content, 20)

        content.addView(
            makeText("EXPENSE CATEGORIES", 18f, red, true)
        )

        categorySection(content, expenseCategories, "Expense")

        addBack(content)
    }

    private fun categorySection(
        layout: LinearLayout,
        list: MutableList<String>,
        type: String
    ) {
        layout.addView(
            button("＋  ADD $type CATEGORY", green) {
                editCategory(list, null, type)
            }
        )

        addSpace(layout, 8)

        list.toList().forEach { name ->
            card(layout, white, 3) {
                val row = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                row.addView(
                    makeText(name, 14f, navy, true),
                    LinearLayout.LayoutParams(0, -2, 1f)
                )

                val edit = TextView(this@MainActivity).apply {
                    text = "EDIT"
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(blue)
                    setPadding(dp(8), dp(12), dp(8), dp(12))
                    setOnClickListener {
                        editCategory(list, name, type)
                    }
                }
                row.addView(edit)

                val delete = TextView(this@MainActivity).apply {
                    text = "DELETE"
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(red)
                    setPadding(dp(8), dp(12), dp(8), dp(12))

                    setOnClickListener {
                        if (list.size <= 1) {
                            Toast.makeText(
                                this@MainActivity,
                                "At least one category is required",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            AlertDialog.Builder(this@MainActivity)
                                .setTitle("Delete category?")
                                .setMessage(
                                    "Old transactions will keep their category name."
                                )
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Delete") { _, _ ->
                                    list.remove(name)
                                    saveData()
                                    showCategories()
                                }
                                .show()
                        }
                    }
                }

                row.addView(delete)
                addView(row)
            }
        }
    }

    private fun editCategory(
        list: MutableList<String>,
        oldName: String?,
        type: String
    ) {
        val input = EditText(this).apply {
            hint = "Category name"
            setText(oldName ?: "")
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }

        AlertDialog.Builder(this)
            .setTitle(
                if (oldName == null) "Add Category" else "Edit Category"
            )
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val newName = input.text.toString().trim()

                if (newName.isBlank()) {
                    Toast.makeText(
                        this,
                        "Enter category name",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                if (list.any {
                        it.equals(newName, ignoreCase = true) &&
                                it != oldName
                    }) {
                    Toast.makeText(
                        this,
                        "Category already exists",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                if (oldName == null) {
                    list.add(newName)
                } else {
                    val index = list.indexOf(oldName)

                    if (index >= 0) {
                        list[index] = newName
                    }

                    for (i in transactions.indices) {
                        val t = transactions[i]

                        if (t.type == type && t.category == oldName) {
                            transactions[i] = t.copy(category = newName)
                        }
                    }
                }

                saveData()
                showCategories()
            }
            .show()
    }

    // BACKUP & RESTORE

    private fun showBackupRestore() {
        val (_, content) = showPage("BACKUP & RESTORE")

        content.addView(
            makeText("SAFEGUARD YOUR FINANCIAL DATA", 17f, navy, true)
        )

        addSpace(content, 8)

        card(content, white) {
            addView(
                makeText(
                    "Backup-এ আপনার সমস্ত Transaction, Income Category, Expense Category এবং Monthly Budget থাকবে।",
                    14f, textColor
                )
            )
        }

        addSpace(content, 12)

        content.addView(
            button("💾  CREATE BACKUP FILE", green) {
                val filename = "DAILY_HISAB_BACKUP_${today().replace("-", "_")}.json"

                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                    putExtra(Intent.EXTRA_TITLE, filename)
                }

                startActivityForResult(intent, backupRequestCode)
            }
        )

        addSpace(content, 12)

        content.addView(
            button("📂  RESTORE FROM BACKUP", blue) {
                AlertDialog.Builder(this)
                    .setTitle("Restore Backup")
                    .setMessage(
                        "Restore করলে বর্তমান অ্যাপের হিসাব Backup ফাইলের ডেটা দিয়ে প্রতিস্থাপিত হবে। আগে বর্তমান ডেটার Backup করে নিন।"
                    )
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Choose File") { _, _ ->
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "application/json"
                        }
                        startActivityForResult(intent, restoreRequestCode)
                    }
                    .show()
            }
        )

        addSpace(content, 14)

        card(content, white) {
            addView(makeText("IMPORTANT", 14f, red, true))
            addView(
                makeText(
                    "Backup JSON ফাইলটি আপনার ফোনের নিরাপদ কোনো ফোল্ডারে বা Google Drive-এ রেখে দিন। অ্যাপ Uninstall করলে ফোনের ভিতরের অ্যাপ ডেটা মুছে যেতে পারে।",
                    13f, textColor
                )
            )
        }

        addBack(content)
    }

    private fun createBackup(uri: Uri) {
        val backup = JSONObject()

        backup.put("app", "DAILY HISAB")
        backup.put("backupVersion", 1)
        backup.put(
            "createdAt",
            SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.getDefault()
            ).format(Calendar.getInstance().time)
        )

        backup.put(
            "transactions",
            JSONArray(prefs.getString("transactions", "[]"))
        )

        backup.put(
            "income_categories",
            JSONArray(prefs.getString("income_categories", "[]"))
        )

        backup.put(
            "expense_categories",
            JSONArray(prefs.getString("expense_categories", "[]"))
        )

        backup.put(
            "monthly_budgets",
            JSONObject(prefs.getString("monthly_budgets", "{}") ?: "{}")
        )

        contentResolver.openOutputStream(uri)?.use { output ->
            output.write(backup.toString(2).toByteArray(Charsets.UTF_8))
            output.flush()
        } ?: throw IOException("Cannot open backup file")
    }

    private fun restoreBackup(uri: Uri) {
        val jsonText = contentResolver.openInputStream(uri)?.bufferedReader()
            ?.use { it.readText() }
            ?: throw IOException("Cannot read backup file")

        val backup = JSONObject(jsonText)

        if (backup.optString("app") != "DAILY HISAB") {
            throw IllegalArgumentException("This is not a DAILY HISAB backup file")
        }

        if (!backup.has("transactions") ||
            !backup.has("income_categories") ||
            !backup.has("expense_categories") ||
            !backup.has("monthly_budgets")
        ) {
            throw IllegalArgumentException("Backup file is incomplete")
        }

        val transactionArray = backup.getJSONArray("transactions")
        val incomeArray = backup.getJSONArray("income_categories")
        val expenseArray = backup.getJSONArray("expense_categories")
        val budgetsObject = backup.getJSONObject("monthly_budgets")

        val restoredTransactions = mutableListOf<Transaction>()

        for (i in 0 until transactionArray.length()) {
            val item = transactionArray.getJSONObject(i)

            val type = item.getString("type")
            val amount = item.getDouble("amount")

            if (type != "Income" && type != "Expense") {
                throw IllegalArgumentException("Invalid transaction type in backup")
            }

            if (!amount.isFinite() || amount < 0) {
                throw IllegalArgumentException("Invalid transaction amount in backup")
            }

            restoredTransactions.add(
                Transaction(
                    item.getLong("id"),
                    type,
                    amount,
                    item.getString("category"),
                    item.optString("note", ""),
                    item.getString("date")
                )
            )
        }

        val restoredIncomeCategories = mutableListOf<String>()
        for (i in 0 until incomeArray.length()) {
            val name = incomeArray.getString(i).trim()
            if (name.isNotBlank()) restoredIncomeCategories.add(name)
        }

        val restoredExpenseCategories = mutableListOf<String>()
        for (i in 0 until expenseArray.length()) {
            val name = expenseArray.getString(i).trim()
            if (name.isNotBlank()) restoredExpenseCategories.add(name)
        }

        if (restoredIncomeCategories.isEmpty() ||
            restoredExpenseCategories.isEmpty()
        ) {
            throw IllegalArgumentException("Backup categories are missing")
        }

        AlertDialog.Builder(this)
            .setTitle("Confirm Restore")
            .setMessage(
                "Backup-এ ${restoredTransactions.size}টি transaction পাওয়া গেছে।\n\nRestore করলে বর্তমান হিসাব, Category এবং Budget প্রতিস্থাপিত হবে। আপনি কি এগোতে চান?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Restore") { _, _ ->
                try {
                    val editor = prefs.edit()

                    editor.putString(
                        "transactions",
                        transactionArray.toString()
                    )
                    editor.putString(
                        "income_categories",
                        incomeArray.toString()
                    )
                    editor.putString(
                        "expense_categories",
                        expenseArray.toString()
                    )
                    editor.putString(
                        "monthly_budgets",
                        budgetsObject.toString()
                    )

                    val success = editor.commit()

                    if (!success) {
                        throw IOException("Could not save restored data")
                    }

                    transactions.clear()
                    transactions.addAll(restoredTransactions)

                    incomeCategories.clear()
                    incomeCategories.addAll(restoredIncomeCategories)

                    expenseCategories.clear()
                    expenseCategories.addAll(restoredExpenseCategories)

                    Toast.makeText(
                        this,
                        "Backup restored successfully",
                        Toast.LENGTH_LONG
                    ).show()

                    showHome()

                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        "Restore failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .show()
    }

    // PDF EXPORT AND FILE RESULT

    @Suppress("DEPRECATION")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK || data?.data == null) return

        val uri = data.data!!

        if (requestCode == pdfRequestCode) {
            try {
                createMonthlyPdf(
                    uri,
                    pendingPdfMonth,
                    pendingPdfYear
                )

                Toast.makeText(
                    this,
                    "PDF saved successfully",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "PDF creation failed: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        if (requestCode == backupRequestCode) {
            try {
                createBackup(uri)

                Toast.makeText(
                    this,
                    "Backup created successfully",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Backup failed: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        if (requestCode == restoreRequestCode) {
            try {
                restoreBackup(uri)

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Invalid backup: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun createMonthlyPdf(
        uri: Uri,
        month: Int,
        year: Int
    ) {
        val list = monthTransactions(month, year)
            .sortedBy { it.id }

        val income = list.filter { it.type == "Income" }
            .sumOf { it.amount }

        val expense = list.filter { it.type == "Expense" }
            .sumOf { it.amount }

        val document = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12f
            color = Color.BLACK
        }

        var pageNumber = 1
        var y = 50f

        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null

        fun newPage() {
            val info = PdfDocument.PageInfo.Builder(
                pageWidth, pageHeight, pageNumber
            ).create()

            page = document.startPage(info)
            canvas = page!!.canvas
            y = 50f
            pageNumber++
        }

        fun finishPage() {
            page?.let { document.finishPage(it) }
            page = null
            canvas = null
        }

        fun line(
            text: String,
            size: Float = 12f,
            bold: Boolean = false
        ) {
            if (y > 790f) {
                finishPage()
                newPage()
            }

            paint.textSize = size
            paint.typeface = if (bold) {
                Typeface.DEFAULT_BOLD
            } else {
                Typeface.DEFAULT
            }

            canvas?.drawText(
                text.take(85),
                35f,
                y,
                paint
            )

            y += size + 10f
        }

        try {
            newPage()

            line("DAILY HISAB", 24f, true)
            line("MONTHLY FINANCIAL REPORT", 16f, true)
            line("${monthNames[month - 1]} $year", 14f, true)

            y += 15f

            line("TOTAL INCOME: Rs. ${money(income)}", 14f, true)
            line("TOTAL EXPENSE: Rs. ${money(expense)}", 14f, true)
            line("SAVINGS: Rs. ${money(income - expense)}", 14f, true)

            y += 20f

            line("INCOME BY CATEGORY", 16f, true)

            list.filter { it.type == "Income" }
                .groupBy { it.category }
                .forEach { (category, entries) ->
                    line("$category: Rs. ${money(entries.sumOf { it.amount })}")
                }

            y += 15f

            line("EXPENSE BY CATEGORY", 16f, true)

            list.filter { it.type == "Expense" }
                .groupBy { it.category }
                .forEach { (category, entries) ->
                    line("$category: Rs. ${money(entries.sumOf { it.amount })}")
                }

            y += 20f

            line("TRANSACTION DETAILS", 16f, true)

            list.forEach { t ->
                line("${t.date} | ${t.type} | ${t.category}")
                line("Amount: Rs. ${money(t.amount)}")

                if (t.note.isNotBlank()) {
                    line("Note: ${t.note}")
                }

                y += 5f
            }

            finishPage()

            contentResolver.openOutputStream(uri)?.use { output ->
                document.writeTo(output)
            } ?: throw IOException("Cannot open output file")

        } finally {
            if (page != null) finishPage()
            document.close()
        }
    }
}
