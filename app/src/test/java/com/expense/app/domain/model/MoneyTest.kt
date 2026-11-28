package com.expense.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {
    @Test
    fun formatUsesIndianGrouping() {
        assertEquals("₹1,23,456.78", Money.format(12_345_678L, Currency.INR))
        assertEquals("₹1,000.00", Money.format(100_000L, Currency.INR))
    }

    @Test
    fun formatSupportsOtherCurrencies() {
        assertEquals("$1,234.56", Money.format(123_456L, Currency.USD))
        assertEquals("€1,234.56", Money.format(123_456L, Currency.EUR))
    }

    @Test
    fun parseToPaiseHandlesValidInput() {
        assertEquals(123_45L, Money.parseToPaise("123.45"))
        assertEquals(123_00L, Money.parseToPaise("123"))
        assertEquals(5L, Money.parseToPaise(".05"))
        assertEquals(100_000L, Money.parseToPaise("₹1,000.00"))
    }

    @Test
    fun parseToPaiseRejectsInvalidInput() {
        assertNull(Money.parseToPaise(""))
        assertNull(Money.parseToPaise("-1"))
        assertNull(Money.parseToPaise("1.234"))
        assertNull(Money.parseToPaise("abc"))
    }

    @Test
    fun sanitizeInputLimitsDecimalsAndDigits() {
        assertEquals("123.45", Money.sanitizeInput("123.456"))
        assertEquals("0.50", Money.sanitizeInput(".5,0"))
        assertEquals("123456789", Money.sanitizeInput("1234567890123"))
    }

    @Test
    fun plainFormatsWithoutSymbolOrGrouping() {
        assertEquals("123456.78", Money.plain(12_345_678L))
    }
}
