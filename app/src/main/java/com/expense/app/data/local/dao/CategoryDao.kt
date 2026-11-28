package com.expense.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.expense.app.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Insert
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

    @Query(
        "SELECT * FROM categories ORDER BY isDefault DESC, sortOrder ASC, " +
            "name COLLATE NOCASE ASC"
    )
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query(
        "SELECT * FROM categories ORDER BY isDefault DESC, sortOrder ASC, " +
            "name COLLATE NOCASE ASC"
    )
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}
