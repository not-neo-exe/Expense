package com.expense.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expense.app.domain.model.PaymentMethodOption
import com.expense.app.domain.repository.PaymentMethodRepository
import com.expense.app.ui.MessageBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ManagePaymentMethodsUiState(
    val methods: List<PaymentMethodOption> = emptyList(),
    val isWorking: Boolean = false,
)

class ManagePaymentMethodsViewModel(
    private val paymentMethodRepository: PaymentMethodRepository,
    private val messenger: MessageBus,
) : ViewModel() {

    private val _isWorking = MutableStateFlow(false)

    val uiState: StateFlow<ManagePaymentMethodsUiState> = combine(
        paymentMethodRepository.observeAll().catch { emit(emptyList()) },
        _isWorking,
    ) { methods, working ->
        ManagePaymentMethodsUiState(methods = methods, isWorking = working)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ManagePaymentMethodsUiState(),
    )

    fun add(name: String, onResult: (String?) -> Unit = {}) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                paymentMethodRepository.add(name)
                messenger.show("Payment method added")
                onResult(null)
            } catch (exception: Exception) {
                val message = exception.message ?: "Couldn't add that payment method."
                messenger.error(message)
                onResult(message)
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun update(id: Long, name: String, onResult: (String?) -> Unit = {}) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                paymentMethodRepository.update(id, name)
                messenger.show("Payment method updated")
                onResult(null)
            } catch (exception: Exception) {
                val message = exception.message ?: "Couldn't update that payment method."
                messenger.error(message)
                onResult(message)
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun delete(id: Long) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                paymentMethodRepository.delete(id)
                messenger.show("Payment method removed. Past expenses are unchanged.")
            } catch (exception: Exception) {
                messenger.error(exception.message ?: "Couldn't remove that payment method.")
            } finally {
                _isWorking.value = false
            }
        }
    }
}
