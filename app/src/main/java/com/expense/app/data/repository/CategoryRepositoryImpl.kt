package com.expense.app.data.repository

import androidx.room.withTransaction
import com.expense.app.data.local.ExpenseDatabase
import com.expense.app.data.local.entity.CategoryEntity
import com.expense.app.domain.model.Category
import com.expense.app.domain.repository.CategoryRepository
import com.expense.app.domain.util.CategoryIconCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CategoryRepositoryImpl(
    private val database: ExpenseDatabase,
) : CategoryRepository {

    private val categoryDao = database.categoryDao()
    private val expenseDao = database.expenseDao()

    override fun observeAll(): Flow<List<Category>> =
        categoryDao.observeAll().map { rows -> rows.map(CategoryEntity::toDomain) }

    override suspend fun getAll(): List<Category> =
        categoryDao.getAll().map(CategoryEntity::toDomain)

    override suspend fun getById(id: Long): Category? =
        categoryDao.getById(id)?.toDomain()

    override suspend fun add(name: String, iconKey: String): Long {
        val cleanName = normalizeName(name)
        ensureUnique(cleanName, excludingId = null)
        return categoryDao.insert(
            CategoryEntity(
                name = cleanName,
                iconKey = CategoryIconCatalog.normalize(iconKey),
                isDefault = false,
                sortOrder = 100,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun update(id: Long, name: String, iconKey: String) {
        val cleanName = normalizeName(name)
        database.withTransaction {
            val existing = categoryDao.getById(id)
                ?: throw IllegalStateException("This category no longer exists.")
            ensureUnique(cleanName, excludingId = id)
            categoryDao.update(
                existing.copy(
                    name = cleanName,
                    iconKey = CategoryIconCatalog.normalize(iconKey),
                ),
            )
            if (cleanName != existing.name) {
                // Keep historical reports coherent with the category's current name.
                expenseDao.updateCategorySnapshot(
                    categoryId = id,
                    newName = cleanName,
                    updatedAt = System.currentTimeMillis(),
                )
            }
        }
    }

    override suspend fun delete(id: Long) {
        database.withTransaction {
            val existing = categoryDao.getById(id)
                ?: throw IllegalStateException("This category no longer exists.")
            if (existing.isDefault) {
                throw IllegalArgumentException("Built-in categories can't be removed.")
            }
            // Explicitly detach history first. The snapshot name remains on every expense.
            expenseDao.clearCategoryReference(id)
            categoryDao.deleteById(id)
        }
    }

    private suspend fun ensureUnique(name: String, excludingId: Long?) {
        val existing = categoryDao.findByName(name)
        if (existing != null && existing.id != excludingId) {
            throw IllegalArgumentException("A category called \"$name\" already exists.")
        }
    }

    private fun normalizeName(name: String): String {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) throw IllegalArgumentException("Enter a category name.")
        if (clean.length > 40) throw IllegalArgumentException("Keep the name under 40 characters.")
        return clean
    }
}
