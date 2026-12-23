 
package com.dailyhisab.app

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import android.app.DatePickerDialog
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.text.InputType
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadData()
        showHome()
    }

    private fun today(): String =
        SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            .format(Calendar.getInstance().time)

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

            loadCategories("income_categories", incomeCategories)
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
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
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

        val scroll = ScrollView(this)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(root)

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

    private fun summaryCard(
        layout: LinearLayout,
        title: String,
        amount: Double,
        color: Int,
        symbol: String
    ) {
        card(layout, color, 5) {
            addView(makeText(symbol, 22f, white, true))
            addView(makeText(title, 12f, white, true))
            addView(
                makeText("₹ ${money(amount)}", 20f, white, true)
            )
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

        val income = transactions
            .filter { it.type == "Income" }
            .sumOf { it.amount }

        val expense = transactions
            .filter { it.type == "Expense" }
            .sumOf { it.amount }

        val balance = income - expense

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        fun miniSummary(
            title: String,
            amount: Double,
            color: Int,
            symbol: String
        ) {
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
            row.addView(item, p)
        }

        miniSummary("INCOME", income, green, "↗")
        miniSummary("EXPENSE", expense, red, "↘")

        content.addView(row)

        addSpace(content, 10)

        card(content, navy, 4) {
            addView(makeText("CURRENT BALANCE", 13f, white, true))
            addView(
                makeText(
                    "₹ ${money(balance)}",
                    27f,
                    Color.rgb(255, 220, 75),
                    true
                )
            )
        }

        addSpace(content, 16)

        content.addView(
            button("＋   ADD INCOME", green) {
                showEntry("Income")
            }
        )

        addSpace(content, 9)

        content.addView(
            button("－   ADD EXPENSE", red) {
                showEntry("Expense")
            }
        )

        addSpace(content, 9)

        content.addView(
            button("◷   TRANSACTION HISTORY", blue) {
                showHistory()
            }
        )

        addSpace(content, 9)

        content.addView(
            button("▥   MONTHLY REPORT", purple) {
                showReport()
            }
        )

        addSpace(content, 9)

        content.addView(
            button("⚙   MANAGE CATEGORIES", navy) {
                showCategories()
            }
        )

        addSpace(content, 22)

        val footer = makeText(
            "DAILY HISAB  •  YOUR MONEY, YOUR CONTROL",
            11f, Color.GRAY, true
        )
        footer.gravity = Gravity.CENTER
        content.addView(footer)
    }

    private fun showEntry(type: String) {
        val (_, content) = showPage("ADD $type")

        selectedDate = today()

        val categories = if (type == "Income")
            incomeCategories else expenseCategories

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

        val dateButton = button(selectedDate, blue) {
            chooseDate {
                selectedDate = it
                dateButtonTextPlaceholder()
            }
        }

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
            minHeight = dp(55)
        }

        content.addView(note)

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

    private fun dateButtonTextPlaceholder() {
        // Date button is updated directly by its callback.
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

        if (transactions.isEmpty()) {
            card(content) {
                addView(
                    makeText(
                        "No transactions yet.",
                        16f, Color.GRAY
                    )
                )
            }
        }

        transactions.sortedByDescending { it.id }.forEach { t ->

            val color = if (t.type == "Income") green else red
            val symbol = if (t.type == "Income") "↗" else "↘"

            card(content, white, 6) {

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
                    addView(
                        makeText(t.category, 15f, navy, true)
                    )
                    addView(
                        makeText(t.date, 12f, Color.GRAY)
                    )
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

                val delete = button("DELETE", red) {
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
                }

                addView(delete)
            }
        }

        addBack(content)
    }

    private fun showReport() {
        val (_, content) = showPage("MONTHLY REPORT")

        val cal = Calendar.getInstance()

        val months = (1..12).map {
            String.format(Locale.US, "%02d", it)
        }.toTypedArray()

        val monthSpinner = Spinner(this)
        monthSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            months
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

            val month = monthSpinner.selectedItem.toString()
            val year = yearSpinner.selectedItem.toString()
            val key = "-$month-$year"

            val list = transactions.filter {
                it.date.endsWith(key)
            }

            val income = list
                .filter { it.type == "Income" }
                .sumOf { it.amount }

            val expense = list
                .filter { it.type == "Expense" }
                .sumOf { it.amount }

            val savings = income - expense

            card(result, white) {
                addView(
                    makeText(
                        "TOTAL INCOME",
                        13f, green, true
                    )
                )
                addView(
                    makeText(
                        "₹ ${money(income)}",
                        21f, green, true
                    )
                )
            }

            card(result, white) {
                addView(
                    makeText(
                        "TOTAL EXPENSE",
                        13f, red, true
                    )
                )
                addView(
                    makeText(
                        "₹ ${money(expense)}",
                        21f, red, true
                    )
                )
            }

            card(result, navy) {
                addView(
                    makeText("SAVINGS", 13f, white, true)
                )
                addView(
                    makeText(
                        "₹ ${money(savings)}",
                        23f, Color.rgb(255, 220, 75), true
                    )
                )
            }

            addSpace(result, 12)

            result.addView(
                makeText(
                    "EXPENSE BY CATEGORY",
                    18f, navy, true
                )
            )

            val expenses = list
                .filter { it.type == "Expense" }
                .groupBy { it.category }
                .mapValues { entry ->
                    entry.value.sumOf { it.amount }
                }
                .toList()
                .sortedByDescending { it.second }

            if (expenses.isEmpty()) {
                result.addView(
                    makeText(
                        "No expenses in this month.",
                        14f, Color.GRAY
                    )
                )
            }

            expenses.forEach { (name, value) ->

                val percent = if (expense > 0) {
                    (value / expense * 100).toInt()
                } else 0

                card(result, white, 4) {

                    addView(
                        makeText(
                            name,
                            14f, navy, true
                        )
                    )

                    addView(
                        makeText(
                            "₹ ${money(value)}  ($percent%)",
                            14f, red, true
                        )
                    )

                    val bar = ProgressBar(
                        this@MainActivity,
                        null,
                        android.R.attr.progressBarStyleHorizontal
                    )

                    bar.max = 100
                    bar.progress = percent
                    bar.progressTintList =
                        ColorStateList.valueOf(red)

                    addView(
                        bar,
                        LinearLayout.LayoutParams(-1, dp(12))
                    )
                }
            }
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
            makeText(
                "INCOME CATEGORIES",
                18f, green, true
            )
        )

        categorySection(content, incomeCategories, "Income")

        addSpace(content, 20)

        content.addView(
            makeText(
                "EXPENSE CATEGORIES",
                18f, red, true
            )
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
                            transactions[i] = t.copy(
                                category = newName
                            )
                        }
                    }
                }

                saveData()
                showCategories()
            }
            .show()
    }
}
