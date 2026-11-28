package com.expense.app.ui.screens.pdf

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expense.app.data.prefs.AppPreferences
import com.expense.app.domain.repository.ExpenseRepository
import com.expense.app.domain.util.Dates
import com.expense.app.pdf.PdfFiles
import com.expense.app.pdf.PdfReportData
import com.expense.app.pdf.PdfReportGenerator
import com.expense.app.ui.MessageBus
import com.expense.app.util.DocumentFiles
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PdfPreviewUiState {
    data object Loading : PdfPreviewUiState
    data class Ready(val bytes: ByteArray) : PdfPreviewUiState
    data class Error(val message: String) : PdfPreviewUiState
}

class PdfPreviewViewModel(
    private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val pdfReportGenerator: PdfReportGenerator,
    private val preferences: AppPreferences,
    private val messenger: MessageBus,
) : ViewModel() {

    val month: YearMonth = Dates.parseMonthKey(savedStateHandle.get<String>("month"))
        ?: YearMonth.now()

    private val _state = MutableStateFlow<PdfPreviewUiState>(PdfPreviewUiState.Loading)
    val state: StateFlow<PdfPreviewUiState> = _state.asStateFlow()

    init {
        generate()
    }

    fun retry() {
        generate()
    }

    fun fileName(): String = PdfFiles.fileName(month)

    fun saveTo(uri: Uri) {
        val bytes = (_state.value as? PdfPreviewUiState.Ready)?.bytes ?: return
        viewModelScope.launch {
            try {
                DocumentFiles.writeBytes(context, uri, bytes)
                messenger.show("PDF report saved")
            } catch (_: Exception) {
                messenger.error("Couldn't save the PDF. Please try again.")
            }
        }
    }

    private fun generate() {
        _state.value = PdfPreviewUiState.Loading
        viewModelScope.launch {
            try {
                val report = expenseRepository.loadMonthReport(month)
                val bytes = withContext(Dispatchers.IO) {
                    pdfReportGenerator.generate(
                        PdfReportData(
                            month = report.month,
                            summary = report.summary,
                            categoryTotals = report.categoryTotals,
                            paymentTotals = report.paymentTotals,
                            expenses = report.expenses,
                            currency = preferences.currency.value,
                        ),
                    )
                }
                _state.value = PdfPreviewUiState.Ready(bytes)
            } catch (_: Exception) {
                _state.value = PdfPreviewUiState.Error(
                    "Couldn't create the PDF report. Please try again.",
                )
            }
        }
    }
}
