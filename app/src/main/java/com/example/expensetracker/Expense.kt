package com.example.expensetracker

data class Expense(
    val title: String,
    val amount: Double,
    val date: String,       // Format: "YYYY-MM-DD"
    val category: String    // e.g. Food, Transport
)
