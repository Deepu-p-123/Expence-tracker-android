package com.example.expencetracker.data

data class Transaction(
    val id: Long = 0L,
    val title: String,
    val amount: Double,
    val type: String, // "Income" or "Expense"
    val category: String,
    val date: Long, // Epoch millis
    val note: String = "",
    val paymentMethod: String // "Cash", "UPI", "Card", "Bank"
)
