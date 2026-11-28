package com.expense.app.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expense.app.backup.BackupException
import com.expense.app.backup.BackupFile
import com.expense.app.backup.BackupFiles
import com.expense.app.backup.BackupManager
import com.expense.app.data.prefs.AppPreferences
import com.expense.app.domain.model.Category
import com.expense.app.domain.model.Currency
import com.expense.app.domain.model.PaymentMethodOption
import com.expense.app.domain.repository.CategoryRepository
import com.expense.app.domain.repository.ExpenseRepository
import com.expense.app.domain.repository.PaymentMethodRepository
import com.expense.app.export.CsvExporter
import com.expense.app.ui.MessageBus
import com.expense.app.util.DocumentFiles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingRestore(
    val file: BackupFile,
    val expenseCount: Int,
    val categoryCount: Int,
    val paymentMethodCount: Int,
)

data class SettingsUiState(
    val currency: Currency = Currency.INR,
    val categories: List<Category> = emptyList(),
    val paymentMethods: List<PaymentMethodOption> = emptyList(),
    val appVersion: String = "",
    val isWorking: Boolean = false,
    val pendingRestore: PendingRestore? = null,
    val errorDialog: String? = null,
)

class SettingsViewModel(
    private val context: Context,
    private val preferences: AppPreferences,
    private val expenseRepository: ExpenseRepository,
    categoryRepository: CategoryRepository,
    paymentMethodRepository: PaymentMethodRepository,
    private val backupManager: BackupManager,
    private val appVersion: String,
    private val messenger: MessageBus,
) : ViewModel() {

    private val _isWorking = MutableStateFlow(false)
    private val _pendingRestore = MutableStateFlow<PendingRestore?>(null)
    private val _errorDialog = MutableStateFlow<String?>(null)

    private val dataFlow = combine(
        preferences.currency,
        categoryRepository.observeAll().catch { emit(emptyList()) },
        paymentMethodRepository.observeAll().catch { emit(emptyList()) },
    ) { currency, categories, methods ->
        SettingsUiState(
            currency = currency,
            categories = categories,
            paymentMethods = methods,
            appVersion = appVersion,
        )
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        dataFlow,
        _isWorking,
        _pendingRestore,
        _errorDialog,
    ) { data, working, pending, error ->
        data.copy(
            isWorking = working,
            pendingRestore = pending,
            errorDialog = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(appVersion = appVersion),
    )

    fun setCurrency(currency: Currency) {
        preferences.setCurrency(currency)
    }

    fun backupFileName(): String = BackupFiles.fileName()

    fun csvFileName(): String = CsvExporter.fileName(null)

    fun writeBackup(uri: Uri) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                val backup = backupManager.createBackup()
                val text = backupManager.encode(backup)
                DocumentFiles.writeText(context, uri, text)
                messenger.show("Backup saved with ${backup.transactions.size} expenses")
            } catch (_: Exception) {
                _errorDialog.value = "Couldn't save the backup. Please try again."
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun readBackup(uri: Uri) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                val file = backupManager.readBackup(uri)
                _pendingRestore.value = PendingRestore(
                    file = file,
                    expenseCount = file.transactions.size,
                    categoryCount = file.categories.size,
                    paymentMethodCount = file.paymentMethods.size,
                )
            } catch (exception: BackupException) {
                _errorDialog.value = exception.message ?: "This backup couldn't be read."
            } catch (_: Exception) {
                _errorDialog.value = "This backup couldn't be read. Please try again."
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun confirmRestore() {
        val pending = _pendingRestore.value ?: return
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                val summary = backupManager.restore(pending.file)
                _pendingRestore.value = null
                messenger.show(
                    "Restored ${summary.expenses} expenses and ${summary.categories} categories",
                )
            } catch (_: Exception) {
                _errorDialog.value = "Couldn't restore that backup. Your current data is unchanged."
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun cancelRestore() {
        _pendingRestore.value = null
    }

    fun exportAllCsv(uri: Uri) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            try {
                val expenses = expenseRepository.getAllExpenses()
                DocumentFiles.writeText(context, uri, CsvExporter.generate(expenses))
                messenger.show("Exported ${expenses.size} expenses")
            } catch (_: Exception) {
                _errorDialog.value = "Couldn't export your transactions. Please try again."
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun dismissErrorDialog() {
        _errorDialog.value = null
    }

    fun refreshDefaultsAfterRestore() {
        _pendingRestore.value = null
    }
}
