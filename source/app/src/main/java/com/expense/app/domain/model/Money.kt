package com.expense.app.domain.model

import java.util.Locale

enum class Currency(
    val code: String,
    val symbol: String,
    val displayName: String,
    val indianGrouping: Boolean,
) {
    INR("INR", "₹", "Indian Rupee", true),
    USD("USD", "$", "US Dollar", false),
    EUR("EUR", "€", "Euro", false),
    GBP("GBP", "£", "British Pound", false);

    val label: String
        get() = "$displayName ($symbol)"

    companion object {
        fun fromCode(code: String?): Currency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INR
    }
}

/**
 * All monetary values in Expense are stored as paise (1 rupee = 100 paise).
 * Formatting is deliberately separate from storage so the display symbol can change
 * without ever changing the underlying amount.
 */
object Money {
    const val MAX_AMOUNT_PAISE: Long = 99_999_999_999L
    private const val MAX_INTEGER_DIGITS = 9

    fun format(
        paise: Long,
        currency: Currency = Currency.INR,
        withSymbol: Boolean = true,
        withDecimals: Boolean = true,
    ): String {
        val negative = paise < 0
        val absolute = if (negative) -paise else paise
        val rupees = absolute / 100
        val fraction = (absolute % 100).toInt()
        val grouped = groupDigits(rupees.toString(), currency.indianGrouping)
        val number = if (withDecimals) {
            "$grouped.${fraction.toString().padStart(2, '0')}"
        } else {
            grouped
        }
        val sign = if (negative) "-" else ""
        return sign + (if (withSymbol) currency.symbol else "") + number
    }

    /** Plain decimal value suitable for CSV, without grouping or a currency symbol. */
    fun plain(paise: Long): String {
        val negative = paise < 0
        val absolute = if (negative) -paise else paise
        val value = "${absolute / 100}.${(absolute % 100).toString().padStart(2, '0')}"
        return if (negative) "-$value" else value
    }

    fun groupDigits(digits: String, indianGrouping: Boolean): String {
        if (digits.length <= 3) return digits
        if (!indianGrouping) {
            return digits.reversed().chunked(3).joinToString(",").reversed()
        }
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    /**
     * Parses a user-entered amount. Returns null for malformed values or values above the
     * supported maximum. Zero parses successfully; required-field validation rejects it.
     */
    fun parseToPaise(input: String): Long? {
        var value = input.trim().replace(",", "").replace(" ", "")
        Currency.entries.forEach { currency ->
            value = value.removePrefix(currency.symbol)
        }
        if (value.isEmpty()) return null
        if (value.startsWith(".")) value = "0$value"
        if (!Regex("^\\d+(\\.\\d{1,2})?$").matches(value)) return null
        val parts = value.split(".")
        val rupees = parts[0].toLongOrNull() ?: return null
        if (rupees > MAX_AMOUNT_PAISE / 100) return null
        val fraction = parts.getOrNull(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
        val total = rupees * 100 + fraction
        return if (total <= MAX_AMOUNT_PAISE) total else null
    }

    /**
     * Keeps amount entry friendly: digits, one decimal point, at most two decimals and a
     * generous nine-digit rupee limit. Invalid characters are simply ignored.
     */
    fun sanitizeInput(raw: String): String {
        val builder = StringBuilder()
        var decimalSeen = false
        var integerDigits = 0
        var fractionDigits = 0
        for (character in raw) {
            when {
                character.isDigit() && !decimalSeen -> {
                    if (integerDigits < MAX_INTEGER_DIGITS) {
                        builder.append(character)
                        integerDigits++
                    }
                }

                character.isDigit() && decimalSeen -> {
                    if (fractionDigits < 2) {
                        builder.append(character)
                        fractionDigits++
                    }
                }

                (character == '.' || character == ',') && !decimalSeen -> {
                    if (integerDigits == 0) {
                        builder.append('0')
                        integerDigits = 1
                    }
                    builder.append('.')
                    decimalSeen = true
                }
            }
        }
        return builder.toString()
    }

    fun formatForPdf(paise: Long, currency: Currency): String = format(paise, currency)
}

fun Long.toRupeeString(): String = Money.format(this)
