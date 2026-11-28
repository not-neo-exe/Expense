package com.expense.app.domain.repository

import com.expense.app.domain.model.Category
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    suspend fun getAll(): List<Category>
    suspend fun getById(id: Long): Category?
    suspend fun add(name: String, iconKey: String): Long
    suspend fun update(id: Long, name: String, iconKey: String)
    suspend fun delete(id: Long)
}
