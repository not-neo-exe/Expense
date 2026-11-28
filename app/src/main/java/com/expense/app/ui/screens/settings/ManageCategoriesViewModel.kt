package com.expense.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expense.app.domain.model.Category
import com.expense.app.domain.repository.CategoryRepository
import com.expense.app.ui.MessageBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ManageCategoriesUiState(
    val categories: List<Category> = emptyList(),
    val isWorking: Boolean = false,
)

class ManageCategoriesViewModel(
    private val categoryRepository: CategoryRepository,
    private val messenger: MessageBus,
) : ViewModel() {

    private val _isWorking = MutableStateFlow(false)

    val uiState: StateFlow<ManageCategoriesUiState> = combine(
        categoryRepository.observeAll().catch { emit(emptyList()) },
        _isWorking,
    ) { categories, working ->
        ManageCategoriesUiState(categories = categories, isWorking = working)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ManageCategoriesUiState(),
    )

    fun add(name: String, iconKey: String, onResult: (String?) -> Unit = {}) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                categoryRepository.add(name, iconKey)
                messenger.show("Category added")
                onResult(null)
            } catch (exception: Exception) {
                val message = exception.message ?: "Couldn't add that category."
                messenger.error(message)
                onResult(message)
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun update(id: Long, name: String, iconKey: String, onResult: (String?) -> Unit = {}) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                categoryRepository.update(id, name, iconKey)
                messenger.show("Category updated")
                onResult(null)
            } catch (exception: Exception) {
                val message = exception.message ?: "Couldn't update that category."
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
                categoryRepository.delete(id)
                messenger.show("Category removed. Past expenses keep their recorded name.")
            } catch (exception: Exception) {
                messenger.error(exception.message ?: "Couldn't remove that category.")
            } finally {
                _isWorking.value = false
            }
        }
    }
}
