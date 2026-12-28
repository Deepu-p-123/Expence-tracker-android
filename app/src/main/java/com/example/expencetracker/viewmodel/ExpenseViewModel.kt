package com.example.expencetracker.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.expencetracker.data.Transaction
import com.example.expencetracker.data.TransactionDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = TransactionDao(application)

    val transactions: StateFlow<List<Transaction>> = dao.transactionsFlow

    // Month Selector: Calendar instance set to current year and month (0-11)
    private val _selectedMonth = MutableStateFlow(Calendar.getInstance())
    val selectedMonth: StateFlow<Calendar> = _selectedMonth.asStateFlow()

    // Search and Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterType = MutableStateFlow("All") // "All", "Income", "Expense"
    val filterType: StateFlow<String> = _filterType.asStateFlow()

    private val _filterCategory = MutableStateFlow("All")
    val filterCategory: StateFlow<String> = _filterCategory.asStateFlow()

    // Settings
    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _currencySymbol = MutableStateFlow("₹")
    val currencySymbol: StateFlow<String> = _currencySymbol.asStateFlow()

    fun setDarkMode(dark: Boolean) {
        _isDarkMode.value = dark
    }

    fun setCurrency(symbol: String) {
        _currencySymbol.value = symbol
    }

    fun previousMonth() {
        val cal = (_selectedMonth.value.clone() as Calendar)
        cal.add(Calendar.MONTH, -1)
        _selectedMonth.value = cal
    }

    fun nextMonth() {
        val cal = (_selectedMonth.value.clone() as Calendar)
        cal.add(Calendar.MONTH, 1)
        _selectedMonth.value = cal
    }

    fun setSelectedMonth(year: Int, month: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        _selectedMonth.value = cal
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterType(type: String) {
        _filterType.value = type
    }

    fun setFilterCategory(category: String) {
        _filterCategory.value = category
    }

    fun addTransaction(transaction: Transaction) {
        viewModelScope.launch {
            dao.insert(transaction)
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch {
            dao.update(transaction)
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            dao.delete(id)
        }
    }

    fun addSampleData() {
        viewModelScope.launch {
            dao.deleteAll()
            val cal = Calendar.getInstance()
            val now = cal.timeInMillis

            // Generate sample data for last 6 months
            val categoriesExpense = listOf("Food", "Transport", "Shopping", "Bills", "Rent", "Health", "Entertainment", "Education", "Other")
            val categoriesIncome = listOf("Salary", "Business", "Freelance", "Gift", "Other")
            val paymentMethods = listOf("Cash", "UPI", "Card", "Bank")

            for (i in 5 downTo 0) {
                cal.timeInMillis = now
                cal.add(Calendar.MONTH, -i)

                // Add Income
                dao.insert(
                    Transaction(
                        title = "Monthly Salary",
                        amount = 45000.0 + (i * 1000),
                        type = "Income",
                        category = "Salary",
                        date = cal.timeInMillis,
                        note = "Regular salary",
                        paymentMethod = "Bank"
                    )
                )

                // Add 4-6 Expenses per month
                for (j in 1..5) {
                    cal.add(Calendar.DAY_OF_MONTH, -j * 3)
                    val cat = categoriesExpense[(j + i) % categoriesExpense.size]
                    dao.insert(
                        Transaction(
                            title = "$cat Expense $j",
                            amount = 500.0 * (j + i % 3 + 1),
                            type = "Expense",
                            category = cat,
                            date = cal.timeInMillis,
                            note = "Sample $cat note",
                            paymentMethod = paymentMethods[j % paymentMethods.size]
                        )
                    )
                }
            }
        }
    }

    // Filtered transactions for selected month
    val monthTransactions: StateFlow<List<Transaction>> = combine(
        transactions,
        selectedMonth
    ) { txs, cal ->
        val targetYear = cal.get(Calendar.YEAR)
        val targetMonth = cal.get(Calendar.MONTH)
        txs.filter { tx ->
            val txCal = Calendar.getInstance().apply { timeInMillis = tx.date }
            txCal.get(Calendar.YEAR) == targetYear && txCal.get(Calendar.MONTH) == targetMonth
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered transactions for Transactions screen (search + type + category)
    val filteredTransactions: StateFlow<List<Transaction>> = combine(
        transactions,
        searchQuery,
        filterType,
        filterCategory
    ) { txs, query, type, cat ->
        txs.filter { tx ->
            val matchesQuery = query.isBlank() || tx.title.contains(query, ignoreCase = true) || tx.category.contains(query, ignoreCase = true) || tx.note.contains(query, ignoreCase = true)
            val matchesType = type == "All" || tx.type.equals(type, ignoreCase = true)
            val matchesCat = cat == "All" || tx.category.equals(cat, ignoreCase = true)
            matchesQuery && matchesType && matchesCat
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Summary for selected month
    val totalIncome: StateFlow<Double> = monthTransactions.combine(MutableStateFlow(Unit)) { txs, _ ->
        txs.filter { it.type == "Income" }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalExpense: StateFlow<Double> = monthTransactions.combine(MutableStateFlow(Unit)) { txs, _ ->
        txs.filter { it.type == "Expense" }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalBalance: StateFlow<Double> = combine(totalIncome, totalExpense) { inc, exp ->
        inc - exp
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // CSV Export
    fun exportCsv(context: Context): Uri? {
        try {
            val file = File(context.cacheDir, "transactions_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.csv")
            file.printWriter().use { out ->
                out.println("ID,Title,Amount,Type,Category,Date,Note,PaymentMethod")
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                transactions.value.forEach { tx ->
                    out.println("${tx.id},\"${tx.title}\",${tx.amount},${tx.type},${tx.category},${sdf.format(Date(tx.date))},\"${tx.note}\",${tx.paymentMethod}")
                }
            }
            return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}
