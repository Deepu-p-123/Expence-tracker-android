package com.example.expencetracker.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expencetracker.data.Transaction
import com.example.expencetracker.viewmodel.ExpenseViewModel
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ChartsScreen(viewModel: ExpenseViewModel) {
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val monthTransactions by viewModel.monthTransactions.collectAsState()
    val allTransactions by viewModel.transactions.collectAsState()
    val currency by viewModel.currencySymbol.collectAsState()

    var chartType by remember { mutableStateOf("Expense") } // "Expense" or "Income"

    val colors = listOf(
        Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800),
        Color(0xFFE91E63), Color(0xFF9C27B0), Color(0xFF00BCD4),
        Color(0xFFFFEB3B), Color(0xFF795548), Color(0xFF607D8B)
    )

    val decimalFormat = DecimalFormat("#,##0.00")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Financial Charts",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // Pie Chart Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = chartType == "Expense",
                            onClick = { chartType = "Expense" },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text("Expense")
                        }
                        SegmentedButton(
                            selected = chartType == "Income",
                            onClick = { chartType = "Income" },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text("Income")
                        }
                    }
                }

                val filteredForPie = monthTransactions.filter { it.type == chartType }
                val categorySums = filteredForPie.groupBy { it.category }
                    .mapValues { entry -> entry.value.sumOf { it.amount } }
                val totalSum = categorySums.values.sum()

                if (categorySums.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No data available for $chartType this month")
                    }
                } else {
                    // Draw Pie Chart using Compose Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(180.dp)) {
                            var startAngle = 0f
                            categorySums.entries.forEachIndexed { index, entry ->
                                val sweepAngle = if (totalSum > 0) (entry.value / totalSum * 360f).toFloat() else 0f
                                val color = colors[index % colors.size]
                                drawArc(
                                    color = color,
                                    startAngle = startAngle,
                                    sweepAngle = sweepAngle,
                                    useCenter = true,
                                    size = Size(size.width, size.height)
                                )
                                startAngle += sweepAngle
                            }
                        }
                    }

                    // Legend
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        categorySums.entries.forEachIndexed { index, entry ->
                            val percentage = if (totalSum > 0) (entry.value / totalSum * 100) else 0.0
                            val color = colors[index % colors.size]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(color, shape = RoundedCornerShape(2.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = entry.key, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    text = "$currency${decimalFormat.format(entry.value)} (${String.format(Locale.getDefault(), "%.1f", percentage)}%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bar Chart Section (Last 6 Months Income vs Expense)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Income vs Expense (Last 6 Months)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                // Compute last 6 months data
                val cal = Calendar.getInstance()
                val monthDataList = mutableListOf<Triple<String, Double, Double>>() // Month Name, Income, Expense
                val monthFormat = SimpleDateFormat("MMM", Locale.getDefault())

                for (i in 5 downTo 0) {
                    val targetCal = (Calendar.getInstance() as Calendar).apply {
                        add(Calendar.MONTH, -i)
                    }
                    val yr = targetCal.get(Calendar.YEAR)
                    val mth = targetCal.get(Calendar.MONTH)
                    val monthName = monthFormat.format(targetCal.time)

                    val monthTxs = allTransactions.filter { tx ->
                        val txCal = Calendar.getInstance().apply { timeInMillis = tx.date }
                        txCal.get(Calendar.YEAR) == yr && txCal.get(Calendar.MONTH) == mth
                    }

                    val inc = monthTxs.filter { it.type == "Income" }.sumOf { it.amount }
                    val exp = monthTxs.filter { it.type == "Expense" }.sumOf { it.amount }
                    monthDataList.add(Triple(monthName, inc, exp))
                }

                val maxVal = monthDataList.maxOf { maxOf(it.second, it.third) }.coerceAtLeast(1.0)

                // Draw Bar Chart using Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height - 30f // leave room for labels
                        val barGroupWidth = canvasWidth / monthDataList.size
                        val barWidth = barGroupWidth / 3f

                        monthDataList.forEachIndexed { index, data ->
                            val incomeHeight = (data.second / maxVal * canvasHeight).toFloat()
                            val expenseHeight = (data.third / maxVal * canvasHeight).toFloat()

                            val startX = index * barGroupWidth + barWidth / 2f

                            // Income Bar (Green)
                            drawRect(
                                color = Color(0xFF4CAF50),
                                topLeft = Offset(startX, canvasHeight - incomeHeight),
                                size = Size(barWidth, incomeHeight)
                            )

                            // Expense Bar (Red)
                            drawRect(
                                color = Color(0xFFE53935),
                                topLeft = Offset(startX + barWidth + 4f, canvasHeight - expenseHeight),
                                size = Size(barWidth, expenseHeight)
                            )

                            // Month Label
                            drawContext.canvas.nativeCanvas.drawText(
                                data.first,
                                startX + barWidth,
                                size.height - 10f,
                                android.graphics.Paint().apply {
                                    color = android.graphics.Color.GRAY
                                    textSize = 32f
                                    textAlign = android.graphics.Paint.Align.CENTER
                                }
                            )
                        }
                    }
                }

                // Legend for Bar Chart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).background(Color(0xFF4CAF50), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Income", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).background(Color(0xFFE53935), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Expense", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
