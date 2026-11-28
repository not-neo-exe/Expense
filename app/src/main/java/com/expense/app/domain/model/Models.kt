package com.expense.app.domain.model

import java.time.LocalDate
import java.time.YearMonth

data class Expense(
    val id: Long,
    val amountPaise: Long,
    val description: String,
    val categoryId: Long?,
    val categoryName: String,
    val paymentMethod: String,
    val date: LocalDate,
    val createdAt: Long,
    val updatedAt: Long,
)

data class Category(
    val id: Long,
    val name: String,
    val iconKey: String,
    val isDefault: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
)

data class PaymentMethodOption(
    val id: Long,
    val name: String,
    val isDefault: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
)

data class CategoryTotal(
    val categoryId: Long?,
    val name: String,
    val totalPaise: Long,
    val transactionCount: Int,
)

data class PaymentMethodTotal(
    val paymentMethod: String,
    val totalPaise: Long,
    val transactionCount: Int,
)

data class DailyTotal(
    val date: LocalDate,
    val totalPaise: Long,
    val transactionCount: Int,
)

data class MonthSummary(
    val month: YearMonth,
    val totalPaise: Long,
    val transactionCount: Int,
    val averageDays: Int,
) {
    val averagePerDayPaise: Long
        get() = if (averageDays <= 0) 0L else totalPaise / averageDays
}

data class MonthTotal(
    val month: YearMonth,
    val totalPaise: Long,
)

data class ExpenseDraft(
    val amountPaise: Long,
    val description: String,
    val categoryId: Long,
    val paymentMethod: String,
    val date: LocalDate,
)

data class ExpenseFilter(
    val month: YearMonth? = null,
    val categoryId: Long? = null,
    val paymentMethod: String? = null,
    val query: String = "",
    val sortAscending: Boolean = false,
)

data class MonthReportData(
    val month: YearMonth,
    val summary: MonthSummary,
    val categoryTotals: List<CategoryTotal>,
    val paymentTotals: List<PaymentMethodTotal>,
    val expenses: List<Expense>,
)
