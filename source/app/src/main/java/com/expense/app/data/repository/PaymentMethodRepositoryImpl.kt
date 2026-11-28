package com.expense.app.data.repository

import androidx.room.withTransaction
import com.expense.app.data.local.ExpenseDatabase
import com.expense.app.data.local.entity.PaymentMethodEntity
import com.expense.app.domain.model.PaymentMethodOption
import com.expense.app.domain.repository.PaymentMethodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PaymentMethodRepositoryImpl(
    private val database: ExpenseDatabase,
) : PaymentMethodRepository {

    private val methodDao = database.paymentMethodDao()
    private val expenseDao = database.expenseDao()

    override fun observeAll(): Flow<List<PaymentMethodOption>> =
        methodDao.observeAll().map { rows -> rows.map(PaymentMethodEntity::toDomain) }

    override suspend fun getAll(): List<PaymentMethodOption> =
        methodDao.getAll().map(PaymentMethodEntity::toDomain)

    override suspend fun add(name: String): Long {
        val cleanName = normalizeName(name)
        ensureUnique(cleanName, excludingId = null)
        return methodDao.insert(
            PaymentMethodEntity(
                name = cleanName,
                isDefault = false,
                sortOrder = 100,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun update(id: Long, name: String) {
        val cleanName = normalizeName(name)
        database.withTransaction {
            val existing = methodDao.getById(id)
                ?: throw IllegalStateException("This payment method no longer exists.")
            ensureUnique(cleanName, excludingId = id)
            methodDao.update(existing.copy(name = cleanName))
            if (cleanName != existing.name) {
                // Payment methods are stored as readable snapshots on each expense. Renaming
                // updates them together so monthly totals never split into duplicate rows.
                expenseDao.updatePaymentMethodName(
                    oldName = existing.name,
                    newName = cleanName,
                    updatedAt = System.currentTimeMillis(),
                )
            }
        }
    }

    override suspend fun delete(id: Long) {
        val existing = methodDao.getById(id)
            ?: throw IllegalStateException("This payment method no longer exists.")
        if (existing.isDefault) {
            throw IllegalArgumentException("Built-in payment methods can't be removed.")
        }
        methodDao.deleteById(id)
    }

    private suspend fun ensureUnique(name: String, excludingId: Long?) {
        val existing = methodDao.findByName(name)
        if (existing != null && existing.id != excludingId) {
            throw IllegalArgumentException("A payment method called \"$name\" already exists.")
        }
    }

    private fun normalizeName(name: String): String {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) throw IllegalArgumentException("Enter a payment method name.")
        if (clean.length > 30) throw IllegalArgumentException("Keep the name under 30 characters.")
        return clean
    }
}
