package com.expense.app.export

import com.expense.app.domain.model.Expense
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {
    @Test
    fun generateEscapesAndGuardsFormulas() {
        val csv = CsvExporter.generate(
            listOf(
                Expense(
                    id = 1,
                    amountPaise = 12345,
                    description = "=SUM(A1:A2), \"quoted\"",
                    categoryId = 1,
                    categoryName = "Food & Groceries",
                    paymentMethod = "Cash",
                    date = LocalDate.of(2026, 1, 2),
                    createdAt = 1,
                    updatedAt = 1,
                ),
            ),
        )
        assertTrue(csv.contains("\"'=SUM(A1:A2), \"\"quoted\"\"\""))
        assertTrue(csv.contains("Amount (Paise)"))
        assertTrue(csv.contains("123.45,12345"))
    }
}
