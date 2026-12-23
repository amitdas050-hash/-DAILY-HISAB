
package com.dailyhisab.app

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import android.app.DatePickerDialog
import android.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val navy = Color.rgb(25, 45, 85)
    private val green = Color.rgb(22, 155, 105)
    private val red = Color.rgb(220, 75, 75)
    private val bg = Color.rgb(242, 246, 252)
    private val prefs by lazy { getSharedPreferences("daily_hisab", MODE_PRIVATE) }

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
            // Keep default categories if stored data is unavailable.
        }
    }

    private fun loadCategories(key: String, list: MutableList<String>) {
        val arr = prefs.getString(key, null) ?: return
        val json = JSONArray(arr)
        list.clear()
        for (i in 0 until json.length()) list.add(json.getString(i))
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
        color: Int = Color.DKGRAY,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(5, 7, 5, 7)
        }
    }

    private fun button(
        value: String,
        color: Int = navy,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = value
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(color)
            setOnClickListener { action() }
        }
    }

    private fun showPage(title: String): Pair<LinearLayout, LinearLayout> {
        val root = makeRoot()

        val header = TextView(this).apply {
            text = title
            textSize = 22f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundColor(navy)
            setPadding(12, 22, 12, 22)
        }
        root.addView(header)

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 20)
        }
        scroll.addView(content)
        root.addView(scroll)

        setContentView(root)
        return Pair(root, content)
    }

    private fun addSpace(layout: LinearLayout, height: Int = 10) {
        layout.addView(View(this), LinearLayout.LayoutParams(
            1, height
        ))
    }

    private fun addBack(layout: LinearLayout) {
        addSpace(layout, 15)
        layout.addView(button("← BACK TO HOME") { showHome() })
    }

    private fun showHome() {
        val (_, content) = showPage("DAILY HISAB")

        val subtitle = makeText(
            "DAILY INCOME & EXPENSE MANAGER",
            13f, navy, true
        )
        subtitle.gravity = Gravity.CENTER
        content.addView(subtitle)

        addSpace(content, 10)

        val income = transactions.filter { it.type == "Income" }.sumOf { it.amount }
        val expense = transactions.filter { it.type == "Expense" }.sumOf { it.amount }
        val balance = income - expense

        summaryCard(content, "TOTAL INCOME", income, green)
        summaryCard(content, "TOTAL EXPENSE", expense, red)
        summaryCard(
            content, "CURRENT BALANCE", balance,
            if (balance >= 0) navy else red
        )

        addSpace(content, 12)

        content.addView(button("＋ ADD INCOME", green) {
            showEntry("Income")
        })
        addSpace(content)

        content.addView(button("－ ADD EXPENSE", red) {
            showEntry("Expense")
        })
        addSpace(content)

        content.addView(button("TRANSACTION HISTORY") {
            showHistory()
        })
        addSpace(content)

        content.addView(button("MONTHLY REPORT") {
            showReport()
        })
        addSpace(content)

        content.addView(button("MANAGE CATEGORIES") {
            showCategories()
        })

        addSpace(content, 20)
        val footer = makeText(
            "DAILY HISAB • YOUR MONEY, YOUR CONTROL",
            12f, Color.GRAY
        )
        footer.gravity = Gravity.CENTER
        content.addView(footer)
    }

    private fun summaryCard(
        layout: LinearLayout,
        title: String,
        amount: Double,
        color: Int
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 12, 18, 12)
            setBackgroundColor(Color.WHITE)
        }

        card.addView(makeText(title, 13f, color, true))
        card.addView(makeText(
            "₹ ${money(amount)}", 25f, color, true
        ))

        val p = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, -2
        )
        p.setMargins(0, 6, 0, 6)
        layout.addView(card, p)
    }

    private fun money(value: Double): String =
        String.format(Locale.getDefault(), "%,.2f", value)

    private fun showEntry(type: String) {
        val (_, content) = showPage("ADD $type")

        var category = if (type == "Income")
            incomeCategories.first() else expenseCategories.first()

        selectedDate = today()

        content.addView(makeText("Amount (₹)", 15f, navy, true))
        val amount = EditText(this).apply {
            hint = "Enter amount"
            inputType = 8194
            textSize = 18f
            setSingleLine()
        }
        content.addView(amount)

        addSpace(content)

        content.addView(makeText("Category", 15f, navy, true))

        val categories = if (type == "Income")
            incomeCategories else expenseCategories

        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )
        content.addView(spinner)

        content.addView(makeText("Date", 15f, navy, true))
        val dateButton = button(selectedDate) {
            chooseDate {
                selectedDate = it
                dateButtonTextPlaceholder()
            }
        }
        // Date button is refreshed by the date picker callback below.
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
            textSize = 16f
        }
        content.addView(note)

        addSpace(content, 15)

        content.addView(button("SAVE $type", if (type == "Income") green else red) {
            val value = amount.text.toString().toDoubleOrNull()
            if (value == null || value <= 0) {
                amount.error = "Enter a valid amount"
                return@button
            }

            val selected = spinner.selectedItem?.toString() ?: categories.first()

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
            Toast.makeText(this, "$type saved successfully", Toast.LENGTH_SHORT).show()
            showHome()
        })

        addBack(content)
    }

    private fun dateButtonTextPlaceholder() {
        // Date text is updated directly by the date button.
    }

    private fun chooseDate(onSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val date = String.format(
                    Locale.getDefault(),
                    "%02d-%02d-%04d", day, month + 1, year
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
            content.addView(makeText("No transactions yet.", 16f))
        }

        transactions.sortedByDescending { it.id }.forEach { t ->
            val color = if (t.type == "Income") green else red
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(12, 10, 12, 10)
                setBackgroundColor(Color.WHITE)
            }

            card.addView(makeText(
                "${t.category}  •  ${t.date}", 15f, navy, true
            ))
            card.addView(makeText(
                "${t.type}: ₹${money(t.amount)}", 18f, color, true
            ))
            if (t.note.isNotBlank()) {
                card.addView(makeText(t.note, 13f))
            }

            card.addView(button("DELETE", red) {
                AlertDialog.Builder(this)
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

            val p = LinearLayout.LayoutParams(-1, -2)
            p.setMargins(0, 5, 0, 8)
            content.addView(card, p)
        }

        addBack(content)
    }

    private fun showReport() {
        val (_, content) = showPage("MONTHLY REPORT")

        val cal = Calendar.getInstance()
        val months = (1..12).map {
            String.format(Locale.getDefault(), "%02d", it)
        }.toTypedArray()

        val monthSpinner = Spinner(this)
        monthSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, months
        )
        monthSpinner.setSelection(cal.get(Calendar.MONTH))

        val years = ((cal.get(Calendar.YEAR) - 5)..(cal.get(Calendar.YEAR) + 1))
            .map { it.toString() }.toTypedArray()

        val yearSpinner = Spinner(this)
        yearSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, years
        )
        yearSpinner.setSelection(years.indexOf(cal.get(Calendar.YEAR).toString()))

        content.addView(makeText("Select Month", 15f, navy, true))
        content.addView(monthSpinner)
        content.addView(makeText("Select Year", 15f, navy, true))
        content.addView(yearSpinner)

        val result = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(result)

        fun updateReport() {
            result.removeAllViews()
            val month = monthSpinner.selectedItem.toString()
            val year = yearSpinner.selectedItem.toString()
            val key = "-$month-$year"

            val list = transactions.filter { it.date.endsWith(key) }
            val income = list.filter { it.type == "Income" }.sumOf { it.amount }
            val expense = list.filter { it.type == "Expense" }.sumOf { it.amount }

            addSpace(result, 12)
            result.addView(makeText("TOTAL INCOME: ₹${money(income)}", 18f, green, true))
            result.addView(makeText("TOTAL EXPENSE: ₹${money(expense)}", 18f, red, true))
            result.addView(makeText(
                "SAVINGS: ₹${money(income - expense)}", 18f, navy, true
            ))

            addSpace(result, 15)
            result.addView(makeText("EXPENSE BY CATEGORY", 18f, navy, true))

            val expenses = list.filter { it.type == "Expense" }
                .groupBy { it.category }
                .mapValues { entry -> entry.value.sumOf { it.amount } }
                .toList()
                .sortedByDescending { it.second }

            if (expenses.isEmpty()) {
                result.addView(makeText("No expenses in this month.", 14f))
            }

            expenses.forEach { (name, value) ->
                val percent = if (expense > 0)
                    (value / expense * 100).toInt() else 0

                result.addView(makeText(
                    "$name: ₹${money(value)} ($percent%)",
                    15f, red, true
                ))

                val bar = ProgressBar(
                    this, null, android.R.attr.progressBarStyleHorizontal
                )
                bar.max = 100
                bar.progress = percent
                bar.progressTintList =
                    android.content.res.ColorStateList.valueOf(red)

                result.addView(bar, LinearLayout.LayoutParams(-1, 18))
                addSpace(result, 5)
            }
        }

        val refresh = button("SHOW REPORT") {
            updateReport()
        }
        content.addView(refresh)
        updateReport()
        addBack(content)
    }

    private fun showCategories() {
        val (_, content) = showPage("MANAGE CATEGORIES")

        content.addView(makeText("INCOME CATEGORIES", 18f, green, true))
        categorySection(content, incomeCategories, "Income")

        addSpace(content, 20)
        content.addView(makeText("EXPENSE CATEGORIES", 18f, red, true))
        categorySection(content, expenseCategories, "Expense")

        addBack(content)
    }

    private fun categorySection(
        layout: LinearLayout,
        list: MutableList<String>,
        type: String
    ) {
        layout.addView(button("＋ ADD $type CATEGORY", green) {
            editCategory(list, null, type)
        })
        addSpace(layout)

        list.toList().forEach { name ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.WHITE)
                setPadding(8, 4, 8, 4)
            }

            val label = makeText(name, 15f, navy, true)
            row.addView(label, LinearLayout.LayoutParams(0, -2, 1f))

            val edit = TextView(this).apply {
                text = "EDIT"
                setTextColor(navy)
                setPadding(8, 12, 8, 12)
                setOnClickListener { editCategory(list, name, type) }
            }
            row.addView(edit)

            val delete = TextView(this).apply {
                text = "DELETE"
                setTextColor(red)
                setPadding(8, 12, 8, 12)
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
                            .setMessage("Old transactions will keep their category name.")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Delete") { _, _ ->
                                list.remove(name)
                                saveData()
                                showCategories()
                            }.show()
                    }
                }
            }
            row.addView(delete)

            val p = LinearLayout.LayoutParams(-1, -2)
            p.setMargins(0, 4, 0, 4)
            layout.addView(row, p)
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
            setPadding(25, 15, 25, 15)
        }

        AlertDialog.Builder(this)
            .setTitle(if (oldName == null) "Add Category" else "Edit Category")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isBlank()) return@setPositiveButton

                if (list.any {
                        it.equals(newName, ignoreCase = true) && it != oldName
                    }) {
                    Toast.makeText(
                        this, "Category already exists", Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                if (oldName == null) {
                    list.add(newName)
                } else {
                    val index = list.indexOf(oldName)
                    if (index >= 0) list[index] = newName

                    for (i in transactions.indices) {
                        val t = transactions[i]
                        if (t.type == type && t.category == oldName) {
                            transactions[i] = t.copy(category = newName)
                        }
                    }
                }

                saveData()
                showCategories()
            }.show()
    }
}
