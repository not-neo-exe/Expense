package com.expense.app.backup

import com.expense.app.domain.model.Category
import com.expense.app.domain.model.Currency
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.Money
import com.expense.app.domain.model.PaymentMethodOption
import com.expense.app.domain.util.CategoryIconCatalog
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
data class BackupFile(
    val format: String = BackupCodec.FORMAT,
    val version: Int = BackupCodec.VERSION,
    val exportedAt: String,
    val appVersion: String,
    val currency: String,
    val categories: List<BackupCategory>,
    val paymentMethods: List<BackupPaymentMethod>,
    val transactions: List<BackupTransaction>,
)

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val iconKey: String,
    val isDefault: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
)

@Serializable
data class BackupPaymentMethod(
    val id: Long,
    val name: String,
    val isDefault: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
)

@Serializable
data class BackupTransaction(
    val id: Long,
    val amountPaise: Long,
    val description: String,
    val categoryId: Long?,
    val categoryNameSnapshot: String,
    val paymentMethod: String,
    val dateEpochDay: Long,
    val createdAt: Long,
    val updatedAt: Long,
)

class BackupException(message: String) : Exception(message)

object BackupCodec {
    const val FORMAT = "expense-backup"
    const val VERSION = 1
    const val MIME_TYPE = "application/json"
    const val MAX_FILE_BYTES = 50 * 1024 * 1024

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(BackupFile.serializer(), file)

    fun decode(text: String): BackupFile {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (_: SerializationException) {
            throw BackupException("This file isn't a valid Expense backup.")
        } catch (_: IllegalArgumentException) {
            throw BackupException("This file isn't a valid Expense backup.")
        }
        return validate(file)
    }

    fun validate(file: BackupFile, today: LocalDate = LocalDate.now()): BackupFile {
        if (file.format != FORMAT) {
            throw BackupException("This file isn't an Expense backup.")
        }
        if (file.version < 1) {
            throw BackupException("This backup version isn't supported.")
        }
        if (file.version > VERSION) {
            throw BackupException(
                "This backup was made by a newer version of Expense. Update the app to restore it.",
            )
        }
        if (file.categories.isEmpty()) {
            throw BackupException("The backup contains no categories.")
        }
        if (file.paymentMethods.isEmpty()) {
            throw BackupException("The backup contains no payment methods.")
        }

        val categoryIds = HashSet<Long>()
        val categoryNames = HashSet<String>()
        file.categories.forEach { category ->
            if (category.id <= 0) throw BackupException("The backup contains an invalid category.")
            if (!categoryIds.add(category.id)) {
                throw BackupException("The backup contains duplicate category IDs.")
            }
            val name = category.name.trim()
            if (name.isEmpty() || name.length > 60) {
                throw BackupException("The backup contains an invalid category name.")
            }
            if (!categoryNames.add(name.lowercase())) {
                throw BackupException("The backup contains duplicate category names.")
            }
            if (category.iconKey.isBlank()) {
                throw BackupException("The backup contains an invalid category icon.")
            }
            if (category.createdAt <= 0) {
                throw BackupException("The backup contains an invalid category date.")
            }
        }

        val methodIds = HashSet<Long>()
        val methodNames = HashSet<String>()
        file.paymentMethods.forEach { method ->
            if (method.id <= 0) throw BackupException("The backup contains an invalid payment method.")
            if (!methodIds.add(method.id)) {
                throw BackupException("The backup contains duplicate payment method IDs.")
            }
            val name = method.name.trim()
            if (name.isEmpty() || name.length > 60) {
                throw BackupException("The backup contains an invalid payment method name.")
            }
            if (!methodNames.add(name.lowercase())) {
                throw BackupException("The backup contains duplicate payment method names.")
            }
            if (method.createdAt <= 0) {
                throw BackupException("The backup contains an invalid payment method date.")
            }
        }

        val transactionIds = HashSet<Long>()
        val earliest = LocalDate.of(1970, 1, 1).toEpochDay()
        val latest = today.plusDays(1).toEpochDay()
        file.transactions.forEach { transaction ->
            if (transaction.id <= 0) throw BackupException("The backup contains an invalid expense.")
            if (!transactionIds.add(transaction.id)) {
                throw BackupException("The backup contains duplicate expense IDs.")
            }
            if (transaction.amountPaise !in 1..Money.MAX_AMOUNT_PAISE) {
                throw BackupException("The backup contains an expense with an invalid amount.")
            }
            val description = transaction.description.trim()
            if (description.isEmpty() || description.length > 200) {
                throw BackupException("The backup contains an expense with an invalid description.")
            }
            if (transaction.categoryNameSnapshot.isBlank() ||
                transaction.categoryNameSnapshot.length > 60
            ) {
                throw BackupException("The backup contains an expense with an invalid category.")
            }
            if (transaction.paymentMethod.isBlank() || transaction.paymentMethod.length > 60) {
                throw BackupException("The backup contains an expense with an invalid payment method.")
            }
            if (transaction.dateEpochDay !in earliest..latest) {
                throw BackupException("The backup contains an expense with an invalid date.")
            }
            if (transaction.createdAt <= 0 || transaction.updatedAt <= 0) {
                throw BackupException("The backup contains an expense with an invalid timestamp.")
            }
            val categoryId = transaction.categoryId
            if (categoryId != null && categoryId !in categoryIds) {
                throw BackupException("The backup refers to a category that is missing.")
            }
        }

        return file
    }

    fun fromDomain(
        categories: List<Category>,
        paymentMethods: List<PaymentMethodOption>,
        expenses: List<Expense>,
        currency: Currency,
        appVersion: String,
        exportedAt: String,
    ): BackupFile = BackupFile(
        exportedAt = exportedAt,
        appVersion = appVersion,
        currency = currency.code,
        categories = categories.map {
            BackupCategory(
                id = it.id,
                name = it.name,
                iconKey = CategoryIconCatalog.normalize(it.iconKey),
                isDefault = it.isDefault,
                sortOrder = it.sortOrder,
                createdAt = it.createdAt,
            )
        },
        paymentMethods = paymentMethods.map {
            BackupPaymentMethod(
                id = it.id,
                name = it.name,
                isDefault = it.isDefault,
                sortOrder = it.sortOrder,
                createdAt = it.createdAt,
            )
        },
        transactions = expenses.map {
            BackupTransaction(
                id = it.id,
                amountPaise = it.amountPaise,
                description = it.description,
                categoryId = it.categoryId,
                categoryNameSnapshot = it.categoryName,
                paymentMethod = it.paymentMethod,
                dateEpochDay = it.date.toEpochDay(),
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
            )
        },
    )
}
