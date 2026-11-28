package com.expense.app.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expense.app.domain.model.Category
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.ExpenseFilter
import com.expense.app.domain.model.PaymentMethodOption
import com.expense.app.domain.repository.CategoryRepository
import com.expense.app.domain.repository.ExpenseRepository
import com.expense.app.domain.repository.PaymentMethodRepository
import com.expense.app.domain.util.Dates
import com.expense.app.ui.MessageBus
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryFilters(
    val month: YearMonth? = null,
    val categoryId: Long? = null,
    val paymentMethod: String? = null,
    val sortAscending: Boolean = false,
)

data class HistoryUiState(
    val filters: HistoryFilters = HistoryFilters(),
    val queryInput: String = "",
    val expenses: List<Expense> = emptyList(),
    val categories: List<Category> = emptyList(),
    val paymentMethods: List<PaymentMethodOption> = emptyList(),
    val monthOptions: List<YearMonth> = emptyList(),
    val isLoading: Boolean = true,
) {
    val hasActiveFilters: Boolean
        get() = filters.month != null ||
            filters.categoryId != null ||
            filters.paymentMethod != null ||
            queryInput.isNotBlank()
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HistoryViewModel(
    private val expenseRepository: ExpenseRepository,
    categoryRepository: CategoryRepository,
    paymentMethodRepository: PaymentMethodRepository,
    private val messenger: MessageBus,
) : ViewModel() {

    private val _filters = MutableStateFlow(HistoryFilters())
    private val _queryInput = MutableStateFlow("")

    private val debouncedQuery = _queryInput
        .debounce(250)
        .distinctUntilChanged()

    private val expensesFlow = combine(_filters, debouncedQuery) { filters, query ->
        ExpenseFilter(
            month = filters.month,
            categoryId = filters.categoryId,
            paymentMethod = filters.paymentMethod,
            query = query,
            sortAscending = filters.sortAscending,
        )
    }
        .flatMapLatest { filter -> expenseRepository.observeFiltered(filter) }
        .catch {
            messenger.error("Couldn't load your transactions.")
            emit(emptyList())
        }

    private val monthOptionsFlow = combine(
        _filters,
        expenseRepository.observeEarliestMonth().catch { emit(null) },
    ) { filters, earliest ->
        val now = YearMonth.now()
        val months = if (earliest == null) {
            mutableListOf(now)
        } else {
            Dates.monthsBetween(earliest, now).toMutableList().also {
                if (it.isEmpty()) it += now
            }
        }
        filters.month?.let { selected ->
            if (selected !in months) months += selected
        }
        months.distinct().sortedDescending()
    }

    private val metadataFlow = combine(
        categoryRepository.observeAll().catch { emit(emptyList()) },
        paymentMethodRepository.observeAll().catch { emit(emptyList()) },
        monthOptionsFlow,
    ) { categories, methods, months ->
        Metadata(categories, methods, months)
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        _filters,
        _queryInput,
        expensesFlow,
        metadataFlow,
    ) { filters, query, expenses, metadata ->
        HistoryUiState(
            filters = filters,
            queryInput = query,
            expenses = expenses,
            categories = metadata.categories,
            paymentMethods = metadata.methods,
            monthOptions = metadata.months,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(isLoading = true),
    )

    fun setQuery(value: String) {
        _queryInput.value = value
    }

    fun setMonth(month: YearMonth?) {
        _filters.value = _filters.value.copy(month = month)
    }

    fun setCategory(categoryId: Long?) {
        _filters.value = _filters.value.copy(categoryId = categoryId)
    }

    fun setPaymentMethod(method: String?) {
        _filters.value = _filters.value.copy(paymentMethod = method)
    }

    fun toggleSort() {
        _filters.value = _filters.value.copy(sortAscending = !_filters.value.sortAscending)
    }

    fun clearFilters() {
        _filters.value = HistoryFilters()
        _queryInput.value = ""
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            try {
                expenseRepository.deleteExpense(id)
                messenger.show("Expense deleted")
            } catch (_: Exception) {
                messenger.error("Couldn't delete that expense. Please try again.")
            }
        }
    }

    private data class Metadata(
        val categories: List<Category>,
        val methods: List<PaymentMethodOption>,
        val months: List<YearMonth>,
    )
}
