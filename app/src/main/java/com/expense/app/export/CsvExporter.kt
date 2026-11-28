package com.expense.app.export

import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.Money
import com.expense.app.domain.util.Dates
import java.time.LocalDate
import java.time.YearMonth

/**
 * CSV output is UTF-8, uses CRLF line endings, escapes quotes/commas/newlines and guards
 * against spreadsheet formula injection in text fields.
 */
object CsvExporter {
    private const val BOM = "\uFEFF"

    fun generate(expenses: List<Expense>, includeBom: Boolean = true): String {
        val sorted = expenses.sortedWith(
            compareBy<Expense>({ it.date }, { it.createdAt }, { it.id }),
        )
        val builder = StringBuilder()
        if (includeBom) builder.append(BOM)
        builder.append("Date,Description,Category,Payment Method,Amount (INR),Amount (Paise)")
            .append("\r\n")
        sorted.forEach { expense ->
            builder
                .append(escape(Dates.isoDate(expense.date))).append(',')
                .append(escape(expense.description)).append(',')
                .append(escape(expense.categoryName)).append(',')
                .append(escape(expense.paymentMethod)).append(',')
                .append(Money.plain(expense.amountPaise)).append(',')
                .append(expense.amountPaise)
                .append("\r\n")
        }
        return builder.toString()
    }

    fun escape(value: String): String {
        val dangerousStart = value.trimStart().firstOrNull()
        val safe = if (dangerousStart == '=' || dangerousStart == '+' ||
            dangerousStart == '-' || dangerousStart == '@'
        ) {
            "'$value"
        } else {
            value
        }
        val needsQuotes = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        val quoted = if (needsQuotes) "\"${safe.replace("\"", "\"\"")}\"" else safe
        return quoted
    }

    fun fileName(month: YearMonth?, today: LocalDate = LocalDate.now()): String =
        if (month != null) {
            "Expense_Transactions_${Dates.fileNameMonth(month)}.csv"
        } else {
            "Expense_All_Transactions_${Dates.isoDate(today)}.csv"
        }
}
