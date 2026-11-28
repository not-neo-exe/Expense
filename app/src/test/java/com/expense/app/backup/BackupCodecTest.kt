package com.expense.app.backup

import com.expense.app.domain.model.Category
import com.expense.app.domain.model.Currency
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.PaymentMethodOption
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {
    @Test
    fun roundTripPreservesData() {
        val file = BackupCodec.fromDomain(
            categories = listOf(Category(1, "Food", "restaurant", true, 0, 1)),
            paymentMethods = listOf(PaymentMethodOption(1, "Cash", true, 0, 1)),
            expenses = listOf(
                Expense(1, 1234, "Tea", 1, "Food", "Cash", LocalDate.of(2026, 1, 1), 1, 1),
            ),
            currency = Currency.INR,
            appVersion = "1.0.0",
            exportedAt = "2026-01-01T00:00:00Z",
        )
        val decoded = BackupCodec.decode(BackupCodec.encode(file))
        assertEquals(file, decoded)
    }

    @Test
    fun rejectsUnsupportedVersion() {
        val file = BackupFile(
            version = 99,
            exportedAt = "2026-01-01T00:00:00Z",
            appVersion = "1.0.0",
            currency = "INR",
            categories = listOf(BackupCategory(1, "Food", "restaurant", true, 0, 1)),
            paymentMethods = listOf(BackupPaymentMethod(1, "Cash", true, 0, 1)),
            transactions = emptyList(),
        )
        assertThrows(BackupException::class.java) {
            BackupCodec.validate(file)
        }
    }
}
