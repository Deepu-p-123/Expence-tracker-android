package com.example.expencetracker.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.expencetracker.data.Transaction
import com.example.expencetracker.viewmodel.ExpenseViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    viewModel: ExpenseViewModel,
    onNavigateBack: () -> Unit,
    editTransaction: Transaction? = null
) {
    val context = LocalContext.current
    val currency by viewModel.currencySymbol.collectAsState()

    var type by remember { mutableStateOf(editTransaction?.type ?: "Expense") }
    var title by remember { mutableStateOf(editTransaction?.title ?: "") }
    var amountStr by remember { mutableStateOf(editTransaction?.amount?.toString() ?: "") }

    val expenseCategories = listOf("Food", "Transport", "Shopping", "Bills", "Rent", "Health", "Entertainment", "Education", "Other")
    val incomeCategories = listOf("Salary", "Business", "Freelance", "Gift", "Other")

    val currentCategories = if (type == "Expense") expenseCategories else incomeCategories
    var category by remember { mutableStateOf(editTransaction?.category ?: currentCategories.first()) }

    var dateMillis by remember { mutableStateOf(editTransaction?.date ?: System.currentTimeMillis()) }
    var note by remember { mutableStateOf(editTransaction?.note ?: "") }

    val paymentMethods = listOf("Cash", "UPI", "Card", "Bank")
    var paymentMethod by remember { mutableStateOf(editTransaction?.paymentMethod ?: "Cash") }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Update default category if type changes and current category is not in list
    LaunchedEffect(type) {
        val list = if (type == "Expense") expenseCategories else incomeCategories
        if (!list.contains(category)) {
            category = list.first()
        }
    }

    val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance().apply {
                set(year, month, dayOfMonth)
            }
            dateMillis = cal.timeInMillis
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editTransaction == null) "Add Transaction" else "Edit Transaction") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Income / Expense Toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == "Expense",
                    onClick = { type = "Expense" },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Expense")
                }
                SegmentedButton(
                    selected = type == "Income",
                    onClick = { type = "Income" },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Income")
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it },
                label = { Text("Amount ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Title / Description
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title / Payee") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Category Selection
            Text("Category", style = MaterialTheme.typography.titleSmall)
            ScrollableCategorySelector(
                categories = currentCategories,
                selectedCategory = category,
                onSelect = { category = it }
            )

            // Date Picker
            OutlinedButton(
                onClick = { datePickerDialog.show() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text("Date: ${dateFormat.format(Date(dateMillis))}")
            }

            // Payment Method
            Text("Payment Method", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Optional Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Optional Note") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Save Button
            Button(
                onClick = {
                    val amount = amountStr.toDoubleOrNull()
                    if (amount == null || amount <= 0) {
                        errorMessage = "Please enter a valid amount greater than 0"
                        return@Button
                    }
                    if (title.isBlank()) {
                        title = category // Default title to category if empty
                    }

                    if (editTransaction == null) {
                        viewModel.addTransaction(
                            Transaction(
                                title = title,
                                amount = amount,
                                type = type,
                                category = category,
                                date = dateMillis,
                                note = note,
                                paymentMethod = paymentMethod
                            )
                        )
                    } else {
                        viewModel.updateTransaction(
                            editTransaction.copy(
                                title = title,
                                amount = amount,
                                type = type,
                                category = category,
                                date = dateMillis,
                                note = note,
                                paymentMethod = paymentMethod
                            )
                        )
                    }
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (editTransaction == null) "Save Transaction" else "Update Transaction")
            }
        }
    }
}

@Composable
fun ScrollableCategorySelector(
    categories: List<String>,
    selectedCategory: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // We can display filter chips or horizontal scroll
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories.size) { index ->
                val cat = categories[index]
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelect(cat) },
                    label = { Text(cat) }
                )
            }
        }
    }
}
