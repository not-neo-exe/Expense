package com.expense.app.ui.screens.expense

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expense.app.data.prefs.AppPreferences
import com.expense.app.domain.model.Category
import com.expense.app.domain.model.ExpenseDraft
import com.expense.app.domain.model.Money
import com.expense.app.domain.model.PaymentMethodOption
import com.expense.app.domain.repository.CategoryRepository
import com.expense.app.domain.repository.ExpenseRepository
import com.expense.app.domain.repository.PaymentMethodRepository
import com.expense.app.ui.MessageBus
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExpenseFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val amountInput: String = "",
    val description: String = "",
    val selectedCategoryId: Long? = null,
    val selectedPaymentMethod: String? = null,
    val date: LocalDate = LocalDate.now(),
    val categories: List<Category> = emptyList(),
    val paymentMethods: List<PaymentMethodOption> = emptyList(),
    val amountError: String? = null,
    val descriptionError: String? = null,
    val categoryError: String? = null,
    val paymentError: String? = null,
    val dateError: String? = null,
    val generalError: String? = null,
)

sealed interface FormEvent {
    data object Saved : FormEvent
}

class ExpenseFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val paymentMethodRepository: PaymentMethodRepository,
    private val preferences: AppPreferences,
    private val messenger: MessageBus,
) : ViewModel() {

    private val expenseId: Long? = savedStateHandle.get<Long>("expenseId")?.takeIf { it > 0L }
    private val editing = expenseId != null

    private val _state = MutableStateFlow(
        ExpenseFormUiState(
            isEditing = editing,
            date = LocalDate.now(),
        ),
    )
    val state: StateFlow<ExpenseFormUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<FormEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<FormEvent> = _events.asSharedFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val categories = categoryRepository.observeAll().first()
                val methods = paymentMethodRepository.observeAll().first()
                val expense = expenseId?.let { expenseRepository.getExpense(it) }

                if (editing && expense == null) {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            generalError = "This expense no longer exists.",
                        )
                    }
                    return@launch
                }

                val availableCategories = categories
                val availableMethods = methods.toMutableList()
                if (expense != null) {
                    val existingMethod = expense.paymentMethod
                    if (availableMethods.none { it.name == existingMethod }) {
                        availableMethods += PaymentMethodOption(
                            id = -1,
                            name = existingMethod,
                            isDefault = false,
                            sortOrder = 1000,
                            createdAt = 0,
                        )
                    }
                }

                val defaultCategoryId = preferences.lastCategoryId.value
                    ?.takeIf { id -> availableCategories.any { it.id == id } }
                    ?: availableCategories.firstOrNull()?.id
                val defaultMethod = preferences.lastPaymentMethod.value
                    ?.takeIf { name -> availableMethods.any { it.name == name } }
                    ?: availableMethods.firstOrNull()?.name

                val selectedCategory = when {
                    expense?.categoryId != null &&
                        availableCategories.any { it.id == expense.categoryId } -> expense.categoryId
                    else -> defaultCategoryId
                }

                _state.update {
                    it.copy(
                        isLoading = false,
                        amountInput = expense?.let { item -> Money.plain(item.amountPaise) } ?: "",
                        description = expense?.description ?: "",
                        selectedCategoryId = selectedCategory,
                        selectedPaymentMethod = expense?.paymentMethod ?: defaultMethod,
                        date = expense?.date ?: LocalDate.now(),
                        categories = availableCategories,
                        paymentMethods = availableMethods,
                        generalError = null,
                    )
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        generalError = "Couldn't prepare this expense. Please try again.",
                    )
                }
            }
        }
    }

    fun onAmountChange(raw: String) {
        _state.update {
            it.copy(
                amountInput = Money.sanitizeInput(raw),
                amountError = null,
            )
        }
    }

    fun onDescriptionChange(value: String) {
        _state.update {
            it.copy(
                description = value.take(120),
                descriptionError = null,
            )
        }
    }

    fun onCategorySelected(categoryId: Long) {
        _state.update { it.copy(selectedCategoryId = categoryId, categoryError = null) }
    }

    fun onPaymentMethodSelected(method: String) {
        _state.update { it.copy(selectedPaymentMethod = method, paymentError = null) }
    }

    fun onDateSelected(date: LocalDate) {
        _state.update {
            it.copy(
                date = date,
                dateError = if (date.isAfter(LocalDate.now())) {
                    "Choose today or an earlier date."
                } else {
                    null
                },
            )
        }
    }

    fun save() {
        val current = _state.value
        if (current.isSaving || current.isLoading) return

        val amount = Money.parseToPaise(current.amountInput)
        val amountError = if (amount == null || amount <= 0L) {
            "Enter an amount greater than zero."
        } else {
            null
        }
        val descriptionError = if (current.description.trim().isEmpty()) {
            "Add a short description."
        } else {
            null
        }
        val categoryError = if (current.selectedCategoryId == null ||
            current.categories.none { it.id == current.selectedCategoryId }
        ) {
            "Choose a category."
        } else {
            null
        }
        val paymentError = if (current.selectedPaymentMethod.isNullOrBlank() ||
            current.paymentMethods.none { it.name == current.selectedPaymentMethod }
        ) {
            "Choose a payment method."
        } else {
            null
        }
        val dateError = if (current.date.isAfter(LocalDate.now())) {
            "Choose today or an earlier date."
        } else {
            null
        }

        if (amountError != null || descriptionError != null || categoryError != null ||
            paymentError != null || dateError != null
        ) {
            _state.update {
                it.copy(
                    amountError = amountError,
                    descriptionError = descriptionError,
                    categoryError = categoryError,
                    paymentError = paymentError,
                    dateError = dateError,
                )
            }
            messenger.error("Please check the highlighted fields.")
            return
        }

        val draft = ExpenseDraft(
            amountPaise = amount ?: return,
            description = current.description,
            categoryId = current.selectedCategoryId ?: return,
            paymentMethod = current.selectedPaymentMethod ?: return,
            date = current.date,
        )

        _state.update { it.copy(isSaving = true, generalError = null) }
        viewModelScope.launch {
            try {
                if (expenseId != null) {
                    expenseRepository.updateExpense(expenseId, draft)
                } else {
                    expenseRepository.addExpense(draft)
                }
                preferences.setLastCategoryId(draft.categoryId)
                preferences.setLastPaymentMethod(draft.paymentMethod)
                messenger.show(if (editing) "Expense updated" else "Expense saved")
                _events.tryEmit(FormEvent.Saved)
            } catch (exception: Exception) {
                val message = exception.message
                    ?.takeIf { it.isNotBlank() }
                    ?: "Couldn't save this expense. Please try again."
                _state.update {
                    it.copy(
                        isSaving = false,
                        generalError = message,
                    )
                }
                messenger.error(message)
            }
        }
    }

    fun deleteExpense() {
        val id = expenseId ?: return
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true, generalError = null) }
        viewModelScope.launch {
            try {
                expenseRepository.deleteExpense(id)
                messenger.show("Expense deleted")
                _events.tryEmit(FormEvent.Saved)
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        generalError = "Couldn't delete this expense. Please try again.",
                    )
                }
                messenger.error("Couldn't delete this expense. Please try again.")
            }
        }
    }
}
