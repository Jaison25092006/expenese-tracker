package com.example.personalexpensetracker.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.personalexpensetracker.data.local.dao.CategoryTotal
import com.example.personalexpensetracker.data.local.entity.TransactionWithCategory
import com.example.personalexpensetracker.data.model.TransactionType
import com.example.personalexpensetracker.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class ChartPoint(
    val label: String,
    val value: Float
)

data class AnalyticsUiState(
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val totalBalance: Double = 0.0,
    val selectedPeriodLabel: String = "",
    val isWeekly: Boolean = false,
    val chartData: List<ChartPoint> = emptyList(),
    val incomeVsExpense: Pair<Double, Double> = Pair(0.0, 0.0),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _isWeekly = MutableStateFlow(false)
    val isWeekly: StateFlow<Boolean> = _isWeekly.asStateFlow()

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        loadAnalytics()
    }

    fun setReportPeriod(isWeekly: Boolean) {
        _isWeekly.value = isWeekly
    }

    private fun loadAnalytics() {
        _isWeekly.flatMapLatest { isWeekly ->
            val (start, end) = if (isWeekly) getWeeklyRange() else getMonthlyRange()
            val sdf = SimpleDateFormat(if (isWeekly) "dd MMM" else "MMMM yyyy", Locale.getDefault())
            val periodLabel = if (isWeekly) {
                "Weekly: ${sdf.format(Date(start))} - ${sdf.format(Date(end))}"
            } else {
                sdf.format(Date(start))
            }

            combine(
                repository.getCategoryTotals(start, end),
                repository.getMonthlyIncomeTotal(start, end),
                repository.getMonthlyExpenseTotal(start, end),
                repository.totalBalance,
                repository.getTransactionsByDateRange(start, end)
            ) { cats, income, expense, balance, transactions ->
                val chartPoints = if (isWeekly) {
                    calculateWeeklyPoints(transactions)
                } else {
                    calculateMonthlyPoints(transactions)
                }

                AnalyticsUiState(
                    categoryTotals = cats,
                    monthlyIncome = income,
                    monthlyExpense = expense,
                    totalBalance = balance,
                    selectedPeriodLabel = periodLabel,
                    isWeekly = isWeekly,
                    chartData = chartPoints,
                    incomeVsExpense = Pair(income, expense),
                    isLoading = false
                )
            }
        }.onEach { state ->
            _uiState.value = state
        }.launchIn(viewModelScope)
    }

    private fun getWeeklyRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis

        val calEnd = Calendar.getInstance()
        calEnd.set(Calendar.HOUR_OF_DAY, 23)
        calEnd.set(Calendar.MINUTE, 59)
        calEnd.set(Calendar.SECOND, 59)
        calEnd.set(Calendar.MILLISECOND, 999)
        val end = calEnd.timeInMillis

        return Pair(start, end)
    }

    private fun getMonthlyRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis

        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val end = cal.timeInMillis

        return Pair(start, end)
    }

    private fun calculateWeeklyPoints(transactions: List<TransactionWithCategory>): List<ChartPoint> {
        val points = mutableListOf<ChartPoint>()
        val sdf = SimpleDateFormat("EEE", Locale.getDefault())

        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -i)
            }
            val label = sdf.format(cal.time)

            val startOfDay = cal.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val endOfDay = cal.apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val dayExpense = transactions.filter {
                it.transaction.transactionType == TransactionType.EXPENSE &&
                        it.transaction.date in startOfDay..endOfDay
            }.sumOf { it.transaction.amount }

            points.add(ChartPoint(label, dayExpense.toFloat()))
        }
        return points
    }

    private fun calculateMonthlyPoints(transactions: List<TransactionWithCategory>): List<ChartPoint> {
        val points = mutableListOf<ChartPoint>()
        val cal = Calendar.getInstance()
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val intervals = listOf(
            Pair(1, 6) to "1-6",
            Pair(7, 12) to "7-12",
            Pair(13, 18) to "13-18",
            Pair(19, 24) to "19-24",
            Pair(25, maxDays) to "25+"
        )

        for (interval in intervals) {
            val startDay = interval.first.first
            val endDay = interval.first.second
            val label = interval.second

            val calStart = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, startDay)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val calEnd = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, endDay)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val periodExpense = transactions.filter {
                it.transaction.transactionType == TransactionType.EXPENSE &&
                        it.transaction.date in calStart..calEnd
            }.sumOf { it.transaction.amount }

            points.add(ChartPoint(label, periodExpense.toFloat()))
        }
        return points
    }
}
