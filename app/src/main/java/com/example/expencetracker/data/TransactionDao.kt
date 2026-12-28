package com.example.expencetracker.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

class TransactionDao(context: Context) {
    private val dbHelper = AppDatabase(context)

    private val _transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())
    val transactionsFlow: StateFlow<List<Transaction>> = _transactionsFlow.asStateFlow()

    init {
        refreshTransactions()
    }

    fun refreshTransactions() {
        _transactionsFlow.value = getAllTransactions()
    }

    fun getAllTransactions(): List<Transaction> {
        val list = mutableListOf<Transaction>()
        val db = dbHelper.readableCursor()
        val cursor: Cursor = db.rawQuery("SELECT * FROM transactions ORDER BY date DESC", null)
        cursor.use {
            if (it.moveToFirst()) {
                do {
                    list.add(
                        Transaction(
                            id = it.getLong(it.getColumnIndexOrThrow("id")),
                            title = it.getString(it.getColumnIndexOrThrow("title")),
                            amount = it.getDouble(it.getColumnIndexOrThrow("amount")),
                            type = it.getString(it.getColumnIndexOrThrow("type")),
                            category = it.getString(it.getColumnIndexOrThrow("category")),
                            date = it.getLong(it.getColumnIndexOrThrow("date")),
                            note = it.getString(it.getColumnIndexOrThrow("note")) ?: "",
                            paymentMethod = it.getString(it.getColumnIndexOrThrow("payment_method"))
                        )
                    )
                } while (it.moveToNext())
            }
        }
        db.close()
        return list
    }

    fun insert(transaction: Transaction): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("title", transaction.title)
            put("amount", transaction.amount)
            put("type", transaction.type)
            put("category", transaction.category)
            put("date", transaction.date)
            put("note", transaction.note)
            put("payment_method", transaction.paymentMethod)
        }
        val id = db.insert("transactions", null, values)
        db.close()
        refreshTransactions()
        return id
    }

    fun update(transaction: Transaction) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("title", transaction.title)
            put("amount", transaction.amount)
            put("type", transaction.type)
            put("category", transaction.category)
            put("date", transaction.date)
            put("note", transaction.note)
            put("payment_method", transaction.paymentMethod)
        }
        db.update("transactions", values, "id = ?", arrayOf(transaction.id.toString()))
        db.close()
        refreshTransactions()
    }

    fun delete(id: Long) {
        val db = dbHelper.writableDatabase
        db.delete("transactions", "id = ?", arrayOf(id.toString()))
        db.close()
        refreshTransactions()
    }

    fun deleteAll() {
        val db = dbHelper.writableDatabase
        db.delete("transactions", null, null)
        db.close()
        refreshTransactions()
    }
}
