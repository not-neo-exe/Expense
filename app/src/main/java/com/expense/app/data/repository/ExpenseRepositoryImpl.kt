package com.expense.app.data.repository

import androidx.room.withTransaction
import androidx.sqlite.db.SimpleSQLiteQuery
import com.expense.app.data.local.ExpenseDatabase
import com.expense.app.data.local.dao.CategoryTotalRow
import com.expense.app.data.local.dao.PaymentMethodTotalRow
import com.expense.app.data.local.entity.ExpenseEntity
import com.expense.app.domain.model.CategoryTotal
import com.expense.app.domain.model.DailyTotal
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.ExpenseDraft
import com.expense.app.domain.model.ExpenseFilter
import com.expense.app.domain.model.Money
import com.expense.app.domain.model.MonthReportData
import com.expense.app.domain.model.MonthSummary
import com.expense.app.domain.model.MonthTotal
import com.expense.app.domain.model.PaymentMethodTotal
import com.expense.app.domain.repository.ExpenseRepository
import com.expense.app.domain.util.Dates
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class ExpenseRepositoryImpl(
    private val database: ExpenseDatabase,
) : ExpenseRepository {

    private val expenseDao = database.expenseDao()
    private val categoryDao = database.categoryDao()

    override fun observeMonthSummary(month: YearMonth): Flow<MonthSummary> {
        val start = Dates.startEpochDay(month)
        val end = Dates.endEpochDay(month)
        return combine(
            expenseDao.observeTotal(start, end),
            expenseDao.observeCount(start, end),
        ) { total, count ->
            MonthSummary(
                month = month,
                totalPaise = total,
                transactionCount = count,
                averageDays = Dates.averageDays(month),
            )
        }
    }

    override fun observeCategoryTotals(month: YearMonth): Flow<List<CategoryTotal>> {
        val start = Dates.startEpochDay(month)
        val end = Dates.endEpochDay(month)
        return expenseDao.observeCategoryTotals(start, end).map { rows ->
            rows.map(CategoryTotalRow::toDomain)
        }
    }

    override fun observePaymentTotals(month: YearMonth): Flow<List<PaymentMethodTotal>> {
        val start = Dates.startEpochDay(month)
        val end = Dates.endEpochDay(month)
        return expenseDao.observePaymentTotals(start, end).map { rows ->
            rows.map(PaymentMethodTotalRow::toDomain)
        }
    }

    override fun observeDailyTotals(month: YearMonth): Flow<List<DailyTotal>> {
        val start = Dates.startEpochDay(month)
        val end = Dates.endEpochDay(month)
        return expenseDao.observeDailyTotals(start, end).map { rows ->
            rows.map { row ->
                DailyTotal(
                    date = LocalDate.ofEpochDay(row.dateEpochDay),
                    totalPaise = row.totalPaise,
                    transactionCount = row.transactionCount,
                )
            }
        }
    }

    override fun observeRecent(month: YearMonth, limit: Int): Flow<List<Expense>> {
        val start = Dates.startEpochDay(month)
        val end = Dates.endEpochDay(month)
        return expenseDao.observeRecent(start, end, limit).map { rows ->
            rows.map(ExpenseEntity::toDomain)
        }
    }

    override fun observeFiltered(filter: ExpenseFilter): Flow<List<Expense>> =
        expenseDao.observeFiltered(buildFilterQuery(filter)).map { rows ->
            rows.map(ExpenseEntity::toDomain)
        }

    override fun observeEarliestMonth(): Flow<YearMonth?> =
        expenseDao.observeEarliestEpochDay().map { epochDay ->
            epochDay?.let { YearMonth.from(LocalDate.ofEpochDay(it)) }
        }

    override fun observeMonthlyTotals(months: List<YearMonth>): Flow<List<MonthTotal>> {
        if (months.isEmpty()) return flowOf(emptyList())
        val sorted = months.sorted()
        val start = Dates.startEpochDay(sorted.first())
        val end = Dates.endEpochDay(sorted.last())
        return expenseDao.observeDailyTotals(start, end).map { rows ->
            val totals = rows.groupBy { YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) }
                .mapValues { (_, monthRows) -> monthRows.sumOf { it.totalPaise } }
            sorted.map { month -> MonthTotal(month, totals[month] ?: 0L) }
        }
    }

    override fun observeExpense(id: Long): Flow<Expense?> =
        expenseDao.observeById(id).map { it?.toDomain() }

    override suspend fun getExpense(id: Long): Expense? = expenseDao.getById(id)?.toDomain()

    override suspend fun addExpense(draft: ExpenseDraft): Long {
        val validated = validate(draft)
        return database.withTransaction {
            val category = categoryDao.getById(validated.categoryId)
                ?: throw IllegalArgumentException("Choose a category that still exists.")
            val now = System.currentTimeMillis()
            expenseDao.insert(
                ExpenseEntity(
                    amountPaise = validated.amountPaise,
                    description = validated.description,
                    categoryId = category.id,
                    categoryNameSnapshot = category.name,
                    paymentMethod = validated.paymentMethod,
                    dateEpochDay = validated.date.toEpochDay(),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }
    }

    override suspend fun updateExpense(id: Long, draft: ExpenseDraft) {
        val validated = validate(draft)
        database.withTransaction {
            val existing = expenseDao.getById(id)
                ?: throw IllegalStateException("This expense no longer exists.")
            val category = categoryDao.getById(validated.categoryId)
                ?: throw IllegalArgumentException("Choose a category that still exists.")
            expenseDao.update(
                existing.copy(
                    amountPaise = validated.amountPaise,
                    description = validated.description,
                    categoryId = category.id,
                    categoryNameSnapshot = category.name,
                    paymentMethod = validated.paymentMethod,
                    dateEpochDay = validated.date.toEpochDay(),
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun deleteExpense(id: Long) {
        expenseDao.deleteById(id)
    }

    override suspend fun loadMonthReport(month: YearMonth): MonthReportData =
        database.withTransaction {
            val start = Dates.startEpochDay(month)
            val end = Dates.endEpochDay(month)
            val total = expenseDao.getTotal(start, end)
            val count = expenseDao.getCount(start, end)
            val categories = expenseDao.getCategoryTotals(start, end).map(CategoryTotalRow::toDomain)
            val methods = expenseDao.getPaymentTotals(start, end).map(PaymentMethodTotalRow::toDomain)
            val expenses = expenseDao.getForRange(start, end).map(ExpenseEntity::toDomain)
            MonthReportData(
                month = month,
                summary = MonthSummary(
                    month = month,
                    totalPaise = total,
                    transactionCount = count,
                    averageDays = Dates.averageDays(month),
                ),
                categoryTotals = categories,
                paymentTotals = methods,
                expenses = expenses,
            )
        }

    override suspend fun getMonthExpenses(month: YearMonth): List<Expense> =
        expenseDao.getForRange(Dates.startEpochDay(month), Dates.endEpochDay(month))
            .map(ExpenseEntity::toDomain)

    override suspend fun getAllExpenses(): List<Expense> =
        expenseDao.getAllAscending().map(ExpenseEntity::toDomain)

    private fun validate(draft: ExpenseDraft): ExpenseDraft {
        val amount = draft.amountPaise
        require(amount in 1..Money.MAX_AMOUNT_PAISE) { "Enter an amount greater than zero." }
        val description = draft.description.trim()
        require(description.isNotEmpty()) { "Add a short description." }
        require(description.length <= 120) { "Keep the description under 120 characters." }
        val paymentMethod = draft.paymentMethod.trim()
        require(paymentMethod.isNotEmpty()) { "Choose a payment method." }
        require(paymentMethod.length <= 40) { "Keep the payment method name under 40 characters." }
        require(draft.categoryId > 0) { "Choose a category." }
        require(!draft.date.isAfter(LocalDate.now().plusDays(1))) {
            "Choose today or an earlier date."
        }
        return draft.copy(description = description, paymentMethod = paymentMethod)
    }

    private fun buildFilterQuery(filter: ExpenseFilter): SimpleSQLiteQuery {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<Any?>()

        filter.month?.let { month ->
            clauses += "dateEpochDay BETWEEN ? AND ?"
            args += Dates.startEpochDay(month)
            args += Dates.endEpochDay(month)
        }
        filter.categoryId?.let { categoryId ->
            clauses += "categoryId = ?"
            args += categoryId
        }
        filter.paymentMethod?.let { method ->
            clauses += "paymentMethod = ?"
            args += method
        }
        val query = filter.query.trim()
        if (query.isNotEmpty()) {
            clauses += "description LIKE ? ESCAPE '\\'"
            args += "%${escapeLike(query)}%"
        }

        val where = if (clauses.isEmpty()) "" else " WHERE " + clauses.joinToString(" AND ")
        val order = if (filter.sortAscending) {
            "dateEpochDay ASC, createdAt ASC, id ASC"
        } else {
            "dateEpochDay DESC, createdAt DESC, id DESC"
        }
        return SimpleSQLiteQuery(
            "SELECT * FROM expenses$where ORDER BY $order",
            args.toTypedArray(),
        )
    }

    private fun escapeLike(value: String): String = buildString {
        for (character in value) {
            when (character) {
                '\\' -> append("\\\\")
                '%' -> append("\\%")
                '_' -> append("\\_")
                else -> append(character)
            }
        }
    }
}

private fun CategoryTotalRow.toDomain(): CategoryTotal = CategoryTotal(
    categoryId = categoryId,
    name = categoryName,
    totalPaise = totalPaise,
    transactionCount = transactionCount,
)

private fun PaymentMethodTotalRow.toDomain(): PaymentMethodTotal = PaymentMethodTotal(
    paymentMethod = paymentMethod,
    totalPaise = totalPaise,
    transactionCount = transactionCount,
)
