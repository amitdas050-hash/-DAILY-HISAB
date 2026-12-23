
package com.dailyhisab.app

import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.graphics.Typeface
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.rgb(241, 245, 252))
        root.setPadding(20, 30, 20, 20)

        val title = TextView(this)
        title.text = "DAILY HISAB"
        title.textSize = 28f
        title.setTextColor(Color.WHITE)
        title.gravity = Gravity.CENTER
        title.typeface = Typeface.DEFAULT_BOLD
        title.setBackgroundColor(Color.rgb(25, 59, 112))
        title.setPadding(10, 25, 10, 25)
        root.addView(title)

        val subtitle = TextView(this)
        subtitle.text = "Daily Income & Expense Manager"
        subtitle.textSize = 16f
        subtitle.gravity = Gravity.CENTER
        subtitle.setTextColor(Color.DKGRAY)
        subtitle.setPadding(10, 20, 10, 20)
        root.addView(subtitle)

        addButton("ADD INCOME")
        addButton("ADD EXPENSE")
        addButton("TRANSACTION HISTORY")
        addButton("REPORTS")

        setContentView(root)
    }

    private fun addButton(text: String) {
        val button = Button(this)
        button.text = text
        button.textSize = 16f
        button.setOnClickListener {
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            65
        )
        params.setMargins(0, 10, 0, 10)
        root.addView(button, params)
    }
}
total 
