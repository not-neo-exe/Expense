package com.expense.app.ui.screens.reports

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expense.app.domain.model.Category
import com.expense.app.domain.model.CategoryTotal
import com.expense.app.domain.model.DailyTotal
import com.expense.app.domain.model.MonthSummary
import com.expense.app.domain.model.MonthTotal
import com.expense.app.domain.model.PaymentMethodTotal
import com.expense.app.domain.repository.CategoryRepository
import com.expense.app.domain.repository.ExpenseRepository
import com.expense.app.domain.util.Dates
import com.expense.app.export.CsvExporter
import com.expense.app.ui.MessageBus
import com.expense.app.util.DocumentFiles
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReportsUiState(
    val month: YearMonth,
    val summary: MonthSummary,
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val paymentTotals: List<PaymentMethodTotal> = emptyList(),
    val dailyTotals: List<DailyTotal> = emptyList(),
    val monthlyTotals: List<MonthTotal> = emptyList(),
    val categories: List<Category> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
) {
    val previousMonthTotal: Long
        get() = monthlyTotals.firstOrNull { it.month == month.minusMonths(1) }?.totalPaise ?: 0L

    val largestCategory: Long
        get() = categoryTotals.maxOfOrNull { it.totalPaise } ?: 0L
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    private val context: Context,
    private val savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    categoryRepository: CategoryRepository,
    private val messenger: MessageBus,
) : ViewModel() {

    private val initialMonth = Dates.parseMonthKey(savedStateHandle[KEY_MONTH])
        ?: YearMonth.now()
    private val _month = MutableStateFlow(initialMonth)
    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val reportFlow = _month.flatMapLatest { month ->
        val months = Dates.lastMonthsEndingAt(month, 6)
        combine(
            expenseRepository.observeMonthSummary(month),
            expenseRepository.observeCategoryTotals(month),
            expenseRepository.observePaymentTotals(month),
            expenseRepository.observeDailyTotals(month),
            expenseRepository.observeMonthlyTotals(months),
        ) { summary, categories, methods, daily, monthly ->
            ReportsUiState(
                month = month,
                summary = summary,
                categoryTotals = categories,
                paymentTotals = methods,
                dailyTotals = daily,
                monthlyTotals = monthly,
                isLoading = false,
            )
        }
    }

    val uiState: StateFlow<ReportsUiState> = combine(
        reportFlow,
        categoryRepository.observeAll().catch { emit(emptyList()) },
    ) { report, categories ->
        report.copy(categories = categories)
    }.catch {
        messenger.error("Couldn't load this month's report.")
        emit(
            ReportsUiState(
                month = _month.value,
                summary = MonthSummary(_month.value, 0, 0, 1),
                isLoading = false,
                error = "Couldn't load this month's report. Please try again.",
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState(
            month = initialMonth,
            summary = MonthSummary(initialMonth, 0, 0, 1),
            isLoading = true,
        ),
    )

    fun previousMonth() {
        selectMonth(_month.value.minusMonths(1))
    }

    fun nextMonth() {
        val next = _month.value.plusMonths(1)
        if (!next.isAfter(YearMonth.now())) selectMonth(next)
    }

    fun selectMonth(month: YearMonth) {
        if (month.isAfter(YearMonth.now())) return
        _month.value = month
        savedStateHandle[KEY_MONTH] = Dates.monthKey(month)
    }

    suspend fun buildCsv(): String {
        val expenses = expenseRepository.getMonthExpenses(_month.value)
        return CsvExporter.generate(expenses)
    }

    fun csvFileName(): String = CsvExporter.fileName(_month.value)

    fun exportCsv(uri: Uri) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val expenses = expenseRepository.getMonthExpenses(_month.value)
                DocumentFiles.writeText(context, uri, CsvExporter.generate(expenses))
                messenger.show(
                    if (expenses.size == 1) "Saved 1 transaction as CSV" else
                        "Saved ${expenses.size} transactions as CSV",
                )
            } catch (_: Exception) {
                messenger.error("Couldn't save the CSV file. Please try again.")
            } finally {
                _isExporting.value = false
            }
        }
    }

    private companion object {
        const val KEY_MONTH = "reports_month"
    }
}
