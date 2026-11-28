package com.expense.app.ui.screens.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expense.app.domain.model.Category
import com.expense.app.domain.model.CategoryTotal
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.MonthSummary
import com.expense.app.domain.repository.CategoryRepository
import com.expense.app.domain.repository.ExpenseRepository
import com.expense.app.domain.util.Dates
import com.expense.app.ui.MessageBus
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val month: YearMonth,
    val summary: MonthSummary,
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val recent: List<Expense> = emptyList(),
    val categories: List<Category> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val messenger: MessageBus,
) : ViewModel() {

    private val initialMonth = Dates.parseMonthKey(savedStateHandle[KEY_MONTH])
        ?: YearMonth.now()

    private val _month = MutableStateFlow(initialMonth)
    val month: StateFlow<YearMonth> = _month

    val uiState: StateFlow<HomeUiState> = _month
        .flatMapLatest { month ->
            combine(
                expenseRepository.observeMonthSummary(month),
                expenseRepository.observeCategoryTotals(month),
                expenseRepository.observeRecent(month, 5),
                categoryRepository.observeAll().catch { emit(emptyList()) },
            ) { summary, categories, recent, allCategories ->
                HomeUiState(
                    month = month,
                    summary = summary,
                    categoryTotals = categories,
                    recent = recent,
                    categories = allCategories,
                    isLoading = false,
                )
            }.catch {
                messenger.error("Couldn't load this month's expenses.")
                emit(
                    HomeUiState(
                        month = month,
                        summary = MonthSummary(month, 0, 0, 1),
                        isLoading = false,
                        error = "Couldn't load this month's expenses. Please try again.",
                    ),
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(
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

    private companion object {
        const val KEY_MONTH = "home_month"
    }
}
