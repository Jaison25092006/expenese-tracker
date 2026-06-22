package com.example.personalexpensetracker.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.personalexpensetracker.data.local.dao.CategoryTotal
import com.example.personalexpensetracker.theme.ChartBar1
import com.example.personalexpensetracker.theme.ExpenseRed
import com.example.personalexpensetracker.theme.IncomeGreen
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    currencySymbol: String = "$",
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isWeekly by viewModel.isWeekly.collectAsStateWithLifecycle()

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Analytics",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = uiState.selectedPeriodLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Weekly / Monthly Period Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !isWeekly,
                    onClick = { viewModel.setReportPeriod(false) },
                    label = { Text("Monthly Report") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = isWeekly,
                    onClick = { viewModel.setReportPeriod(true) },
                    label = { Text("Weekly Report") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Summary cards row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnalyticsSummaryCard(
                    label = "Income",
                    amount = uiState.monthlyIncome,
                    currencySymbol = currencySymbol,
                    color = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsSummaryCard(
                    label = "Expense",
                    amount = uiState.monthlyExpense,
                    currencySymbol = currencySymbol,
                    color = ExpenseRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Net savings card
        item {
            val netSavings = uiState.monthlyIncome - uiState.monthlyExpense
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Net Savings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${if (netSavings >= 0) "+" else ""}$currencySymbol${String.format("%,.2f", netSavings)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (netSavings >= 0) IncomeGreen else ExpenseRed
                    )
                }
            }
        }

        // MPAndroidChart Expense Trend LineChart
        if (uiState.chartData.isNotEmpty()) {
            item {
                LineChartContainer(chartPoints = uiState.chartData)
            }
        }

        // MPAndroidChart Income vs Expense BarChart
        item {
            ComparisonBarChartContainer(
                income = uiState.monthlyIncome,
                expense = uiState.monthlyExpense,
                currencySymbol = currencySymbol
            )
        }

        // MPAndroidChart Category Spending PieChart
        if (uiState.categoryTotals.isNotEmpty()) {
            item {
                PieChartContainer(categoryTotals = uiState.categoryTotals)
            }
        }

        // Category wise spending breakdown list
        if (uiState.categoryTotals.isNotEmpty()) {
            item {
                Text(
                    text = "Spending Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(uiState.categoryTotals) { categoryTotal ->
                val fraction = if (uiState.monthlyExpense > 0)
                    (categoryTotal.total / uiState.monthlyExpense).coerceIn(0.0, 1.0).toFloat()
                else 0f

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = categoryTotal.category.icon,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = categoryTotal.category.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$currencySymbol${String.format("%,.2f", categoryTotal.total)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${String.format("%.1f", fraction * 100)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp)),
                            color = ChartBar1,
                            trackColor = ChartBar1.copy(alpha = 0.15f)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun AnalyticsSummaryCard(
    label: String,
    amount: Double,
    currencySymbol: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$currencySymbol${String.format("%,.2f", amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun LineChartContainer(
    chartPoints: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Expense Trend",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(16.dp))
            AndroidView(
                factory = { context ->
                    LineChart(context).apply {
                        description.isEnabled = false
                        setTouchEnabled(true)
                        setDrawGridBackground(false)
                        xAxis.position = XAxis.XAxisPosition.BOTTOM
                        xAxis.setDrawGridLines(false)
                        xAxis.textColor = android.graphics.Color.GRAY
                        axisRight.isEnabled = false
                        axisLeft.setDrawGridLines(true)
                        axisLeft.textColor = android.graphics.Color.GRAY
                        legend.isEnabled = false
                    }
                },
                update = { lineChart ->
                    val entries = chartPoints.mapIndexed { index, point ->
                        Entry(index.toFloat(), point.value)
                    }
                    val dataSet = LineDataSet(entries, "Expenses").apply {
                        color = android.graphics.Color.parseColor("#7B61FF")
                        setCircleColor(android.graphics.Color.parseColor("#7B61FF"))
                        lineWidth = 3f
                        circleRadius = 5f
                        setDrawCircleHole(true)
                        valueTextSize = 10f
                        valueTextColor = android.graphics.Color.GRAY
                        setDrawFilled(true)
                        fillColor = android.graphics.Color.parseColor("#7B61FF")
                        fillAlpha = 30
                    }

                    lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(chartPoints.map { it.label })
                    lineChart.xAxis.granularity = 1f

                    lineChart.data = LineData(dataSet)
                    lineChart.invalidate()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }
    }
}

@Composable
private fun ComparisonBarChartContainer(
    income: Double,
    expense: Double,
    currencySymbol: String = "$",
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                text = "Income vs Expense",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(16.dp))
            AndroidView(
                factory = { context ->
                    BarChart(context).apply {
                        description.isEnabled = false
                        setDrawGridBackground(false)
                        xAxis.position = XAxis.XAxisPosition.BOTTOM
                        xAxis.setDrawGridLines(false)
                        xAxis.textColor = android.graphics.Color.GRAY
                        axisRight.isEnabled = false
                        axisLeft.textColor = android.graphics.Color.GRAY
                        legend.isEnabled = true
                        legend.textColor = android.graphics.Color.GRAY
                    }
                },
                update = { barChart ->
                    val incomeEntry = BarEntry(0f, income.toFloat())
                    val expenseEntry = BarEntry(1f, expense.toFloat())

                    val incomeDataSet = BarDataSet(listOf(incomeEntry), "Income").apply {
                        color = android.graphics.Color.parseColor("#00C896")
                        valueTextSize = 10f
                        valueTextColor = android.graphics.Color.GRAY
                    }

                    val expenseDataSet = BarDataSet(listOf(expenseEntry), "Expense").apply {
                        color = android.graphics.Color.parseColor("#FF4D6D")
                        valueTextSize = 10f
                        valueTextColor = android.graphics.Color.GRAY
                    }

                    barChart.xAxis.valueFormatter = IndexAxisValueFormatter(listOf("Income", "Expense"))
                    barChart.xAxis.granularity = 1f

                    barChart.data = BarData(incomeDataSet, expenseDataSet)
                    barChart.invalidate()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        }
    }
}

@Composable
private fun PieChartContainer(
    categoryTotals: List<CategoryTotal>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Spending by Category",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(16.dp))
            AndroidView(
                factory = { context ->
                    PieChart(context).apply {
                        description.isEnabled = false
                        isDrawHoleEnabled = true
                        setHoleColor(android.graphics.Color.TRANSPARENT)
                        setTransparentCircleColor(android.graphics.Color.TRANSPARENT)
                        setDrawCenterText(true)
                        centerText = "Expenses"
                        setCenterTextSize(14f)
                        setCenterTextColor(android.graphics.Color.GRAY)
                        setUsePercentValues(true)
                        legend.isEnabled = true
                        legend.textColor = android.graphics.Color.GRAY
                        legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
                        legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                        legend.orientation = Legend.LegendOrientation.HORIZONTAL
                        legend.setDrawInside(false)
                        legend.isWordWrapEnabled = true
                    }
                },
                update = { pieChart ->
                    val entries = categoryTotals.map {
                        PieEntry(it.total.toFloat(), it.category.name)
                    }
                    val dataSet = PieDataSet(entries, "").apply {
                        colors = categoryTotals.map {
                            try {
                                android.graphics.Color.parseColor(it.category.color)
                            } catch (e: Exception) {
                                android.graphics.Color.BLUE
                            }
                        }
                        valueTextColor = android.graphics.Color.WHITE
                        valueTextSize = 12f
                        valueFormatter = PercentFormatter(pieChart)
                    }
                    pieChart.data = PieData(dataSet)
                    pieChart.invalidate()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )
        }
    }
}
