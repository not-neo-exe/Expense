package com.expense.app.domain.repository

import com.expense.app.domain.model.CategoryTotal
import com.expense.app.domain.model.DailyTotal
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.ExpenseDraft
import com.expense.app.domain.model.ExpenseFilter
import com.expense.app.domain.model.MonthReportData
import com.expense.app.domain.model.MonthSummary
import com.expense.app.domain.model.MonthTotal
import com.expense.app.domain.model.PaymentMethodTotal
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {
    fun observeMonthSummary(month: YearMonth): Flow<MonthSummary>
    fun observeCategoryTotals(month: YearMonth): Flow<List<CategoryTotal>>
    fun observePaymentTotals(month: YearMonth): Flow<List<PaymentMethodTotal>>
    fun observeDailyTotals(month: YearMonth): Flow<List<DailyTotal>>
    fun observeRecent(month: YearMonth, limit: Int): Flow<List<Expense>>
    fun observeFiltered(filter: ExpenseFilter): Flow<List<Expense>>
    fun observeEarliestMonth(): Flow<YearMonth?>
    fun observeMonthlyTotals(months: List<YearMonth>): Flow<List<MonthTotal>>
    fun observeExpense(id: Long): Flow<Expense?>

    suspend fun getExpense(id: Long): Expense?
    suspend fun addExpense(draft: ExpenseDraft): Long
    suspend fun updateExpense(id: Long, draft: ExpenseDraft)
    suspend fun deleteExpense(id: Long)

    suspend fun loadMonthReport(month: YearMonth): MonthReportData
    suspend fun getMonthExpenses(month: YearMonth): List<Expense>
    suspend fun getAllExpenses(): List<Expense>
}
