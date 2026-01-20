package com.example.expensetracker

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.time.LocalDate
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
import android.graphics.Color

class MainActivity : AppCompatActivity() {

    private val expenseList = mutableListOf<Expense>()
    private lateinit var adapter: ExpenseAdapter
    private var totalAmount = 0.0
    private lateinit var tvTotal: TextView
    private lateinit var tvMonthlySummary: TextView
    private lateinit var pieChart: PieChart

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize UI components
        val etTitle = findViewById<EditText>(R.id.etTitle)
        val etAmount = findViewById<EditText>(R.id.etAmount)
        val btnAdd = findViewById<Button>(R.id.btnAdd)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val spinnerCategory = findViewById<Spinner>(R.id.spinnerCategory)
        tvTotal = findViewById(R.id.tvTotal)
        tvMonthlySummary = findViewById(R.id.tvMonthlySummary)
        pieChart = findViewById(R.id.pieChart)

        // Set up Category Spinner using the array from resources
        val spinnerAdapter = ArrayAdapter.createFromResource(
            this,
            R.array.categories,
            android.R.layout.simple_spinner_item
        )
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = spinnerAdapter

        // Initialize adapter and RecyclerView
        adapter = ExpenseAdapter(expenseList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Load saved expenses
        loadExpenses()

        // Handle adding new expense
        btnAdd.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val amountText = etAmount.text.toString().trim()

            if (title.isEmpty() || amountText.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amount = amountText.toDoubleOrNull()
            if (amount == null) {
                Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val category = spinnerCategory.selectedItem.toString()
            val expense = Expense(title, amount, LocalDate.now().toString(), category)

            // Add expense to list
            expenseList.add(expense)

            // Save and refresh UI
            saveExpenses()
            refreshUI()

            // Clear input fields
            etTitle.text.clear()
            etAmount.text.clear()
        }
    }

    private fun refreshUI() {
        totalAmount = expenseList.sumOf { it.amount }
        tvTotal.text = "Total: ₦$totalAmount"

        updateMonthlySummary()
        updateChart()

        adapter.notifyDataSetChanged()
    }

    private fun updateChart() {
        val currentMonth = LocalDate.now().monthValue
        val currentYear = LocalDate.now().year

        val monthlyExpenses = expenseList.filter {
            val parts = it.date.split("-")
            if (parts.size >= 2) {
                parts[0].toIntOrNull() == currentYear && parts[1].toIntOrNull() == currentMonth
            } else {
                false
            }
        }

        val categoryMap = monthlyExpenses.groupBy { it.category }

        val entries = categoryMap.map { (category, expenses) ->
            PieEntry(
                expenses.sumOf { it.amount }.toFloat(),
                category
            )
        }

        if (entries.isEmpty()) {
            pieChart.clear()
            return
        }

        val dataSet = PieDataSet(entries, "Expenses by Category")
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toList()
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.BLACK

        val data = PieData(dataSet)

        pieChart.data = data
        pieChart.description.isEnabled = false
        pieChart.setUsePercentValues(true)
        pieChart.centerText = "Monthly Expenses"
        pieChart.animateY(800)

        pieChart.invalidate()
    }

    // Update the monthly summary per category
    private fun updateMonthlySummary() {
        val currentMonth = LocalDate.now().monthValue
        val currentYear = LocalDate.now().year

        val monthlyExpenses = expenseList.filter {
            val parts = it.date.split("-")
            if (parts.size >= 2) {
                val year = parts[0].toIntOrNull() ?: 0
                val month = parts[1].toIntOrNull() ?: 0
                year == currentYear && month == currentMonth
            } else {
                false
            }
        }

        val monthlyTotal = monthlyExpenses.sumOf { it.amount }
        val expenseCount = monthlyExpenses.size

        // Group by category
        val categoryTotals = monthlyExpenses.groupBy { it.category }
            .map { (category, list) -> "$category: ₦${list.sumOf { it.amount }}" }
            .joinToString(", ")

        tvMonthlySummary.text =
            "Monthly Summary: $expenseCount expenses, Total: ₦$monthlyTotal\nCategory Totals: $categoryTotals"
    }

    // Save expenses to SharedPreferences
    private fun saveExpenses() {
        val prefs = getSharedPreferences("expenses_prefs", MODE_PRIVATE)
        val editor = prefs.edit()

        val data = expenseList.joinToString("|") {
            "${it.title},${it.amount},${it.date},${it.category}"
        }

        editor.putString("expenses", data)
        editor.apply()
    }

    // Load expenses from SharedPreferences
    private fun loadExpenses() {
        val prefs = getSharedPreferences("expenses_prefs", MODE_PRIVATE)
        val data = prefs.getString("expenses", null)

        expenseList.clear()

        if (!data.isNullOrEmpty()) {
            val items = data.split("|")
            for (item in items) {
                val parts = item.split(",")
                if (parts.size == 4) {
                    val title = parts[0]
                    val amount = parts[1].toDoubleOrNull() ?: 0.0
                    val date = parts[2]
                    val category = parts[3]
                    expenseList.add(Expense(title, amount, date, category))
                }
            }
        }

        refreshUI() // Ensure UI reflects loaded data
    }
}
