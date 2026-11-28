package com.expense.app.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.expense.app.data.local.ExpenseDatabase
import com.expense.app.data.local.entity.CategoryEntity
import com.expense.app.data.local.entity.ExpenseEntity
import com.expense.app.data.local.entity.PaymentMethodEntity
import com.expense.app.data.prefs.AppPreferences
import com.expense.app.data.repository.toDomain
import com.expense.app.domain.model.Currency
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RestoreSummary(
    val expenses: Int,
    val categories: Int,
    val paymentMethods: Int,
)

object BackupFiles {
    fun fileName(today: LocalDate = LocalDate.now()): String =
        "Expense_Backup_${today.year}-${today.monthValue.toString().padStart(2, '0')}-" +
            "${today.dayOfMonth.toString().padStart(2, '0')}.json"
}

class BackupManager(
    context: Context,
    private val database: ExpenseDatabase,
    private val preferences: AppPreferences,
    private val appVersion: String,
) {
    private val appContext = context.applicationContext

    suspend fun createBackup(): BackupFile = withContext(Dispatchers.IO) {
        val categories = database.categoryDao().getAll().map(CategoryEntity::toDomain)
        val paymentMethods = database.paymentMethodDao().getAll().map(PaymentMethodEntity::toDomain)
        val expenses = database.expenseDao().getAllAscending().map(ExpenseEntity::toDomain)
        BackupCodec.fromDomain(
            categories = categories,
            paymentMethods = paymentMethods,
            expenses = expenses,
            currency = preferences.currency.value,
            appVersion = appVersion,
            exportedAt = Instant.now().toString(),
        )
    }

    fun encode(file: BackupFile): String = BackupCodec.encode(file)

    suspend fun readBackup(uri: Uri): BackupFile = withContext(Dispatchers.IO) {
        val bytes = try {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                readLimited(stream, BackupCodec.MAX_FILE_BYTES)
            } ?: throw BackupException("Couldn't open that file.")
        } catch (exception: BackupException) {
            throw exception
        } catch (_: SecurityException) {
            throw BackupException("Expense doesn't have access to that file.")
        } catch (_: IOException) {
            throw BackupException("Couldn't read that file. Please try again.")
        }
        val text = bytes.toString(Charsets.UTF_8)
        BackupCodec.decode(text)
    }

    suspend fun restore(file: BackupFile): RestoreSummary = withContext(Dispatchers.IO) {
        val validated = BackupCodec.validate(file)
        database.withTransaction {
            val expenseDao = database.expenseDao()
            val categoryDao = database.categoryDao()
            val methodDao = database.paymentMethodDao()

            expenseDao.deleteAll()
            categoryDao.deleteAll()
            methodDao.deleteAll()

            categoryDao.insertAll(
                validated.categories.map {
                    CategoryEntity(
                        id = it.id,
                        name = it.name.trim(),
                        iconKey = it.iconKey,
                        isDefault = it.isDefault,
                        sortOrder = it.sortOrder,
                        createdAt = it.createdAt,
                    )
                },
            )
            methodDao.insertAll(
                validated.paymentMethods.map {
                    PaymentMethodEntity(
                        id = it.id,
                        name = it.name.trim(),
                        isDefault = it.isDefault,
                        sortOrder = it.sortOrder,
                        createdAt = it.createdAt,
                    )
                },
            )
            expenseDao.insertAll(
                validated.transactions.map {
                    ExpenseEntity(
                        id = it.id,
                        amountPaise = it.amountPaise,
                        description = it.description.trim(),
                        categoryId = it.categoryId,
                        categoryNameSnapshot = it.categoryNameSnapshot.trim(),
                        paymentMethod = it.paymentMethod.trim(),
                        dateEpochDay = it.dateEpochDay,
                        createdAt = it.createdAt,
                        updatedAt = it.updatedAt,
                    )
                },
            )
        }
        preferences.setCurrency(Currency.fromCode(validated.currency))
        RestoreSummary(
            expenses = validated.transactions.size,
            categories = validated.categories.size,
            paymentMethods = validated.paymentMethods.size,
        )
    }

    private fun readLimited(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) {
                throw BackupException("This backup is too large to restore.")
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
