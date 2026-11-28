package com.expense.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import com.expense.app.data.local.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE id = :id")
    fun observeById(id: Long): Flow<ExpenseEntity?>

    @Query("SELECT * FROM expenses ORDER BY dateEpochDay ASC, createdAt ASC, id ASC")
    suspend fun getAllAscending(): List<ExpenseEntity>

    @Query(
        "SELECT * FROM expenses WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "ORDER BY dateEpochDay ASC, createdAt ASC, id ASC"
    )
    suspend fun getForRange(startEpochDay: Long, endEpochDay: Long): List<ExpenseEntity>

    @RawQuery(observedEntities = [ExpenseEntity::class])
    fun observeFiltered(query: SupportSQLiteQuery): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT COALESCE(SUM(amountPaise), 0) FROM expenses " +
            "WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay"
    )
    fun observeTotal(startEpochDay: Long, endEpochDay: Long): Flow<Long>

    @Query(
        "SELECT COUNT(*) FROM expenses " +
            "WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay"
    )
    fun observeCount(startEpochDay: Long, endEpochDay: Long): Flow<Int>

    @Query(
        "SELECT COALESCE(SUM(amountPaise), 0) FROM expenses " +
            "WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay"
    )
    suspend fun getTotal(startEpochDay: Long, endEpochDay: Long): Long

    @Query(
        "SELECT COUNT(*) FROM expenses " +
            "WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay"
    )
    suspend fun getCount(startEpochDay: Long, endEpochDay: Long): Int

    @Query(
        "SELECT * FROM expenses " +
            "WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "ORDER BY dateEpochDay DESC, createdAt DESC, id DESC LIMIT :limit"
    )
    fun observeRecent(startEpochDay: Long, endEpochDay: Long, limit: Int): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT categoryId, categoryNameSnapshot, SUM(amountPaise) AS totalPaise, " +
            "COUNT(*) AS txnCount FROM expenses " +
            "WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "GROUP BY categoryId, categoryNameSnapshot ORDER BY totalPaise DESC"
    )
    fun observeCategoryTotals(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<CategoryTotalRow>>

    @Query(
        "SELECT categoryId, categoryNameSnapshot, SUM(amountPaise) AS totalPaise, " +
            "COUNT(*) AS txnCount FROM expenses " +
            "WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "GROUP BY categoryId, categoryNameSnapshot ORDER BY totalPaise DESC"
    )
    suspend fun getCategoryTotals(
        startEpochDay: Long,
        endEpochDay: Long,
    ): List<CategoryTotalRow>

    @Query(
        "SELECT paymentMethod, SUM(amountPaise) AS totalPaise, COUNT(*) AS txnCount " +
            "FROM expenses WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "GROUP BY paymentMethod ORDER BY totalPaise DESC"
    )
    fun observePaymentTotals(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<PaymentMethodTotalRow>>

    @Query(
        "SELECT paymentMethod, SUM(amountPaise) AS totalPaise, COUNT(*) AS txnCount " +
            "FROM expenses WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "GROUP BY paymentMethod ORDER BY totalPaise DESC"
    )
    suspend fun getPaymentTotals(
        startEpochDay: Long,
        endEpochDay: Long,
    ): List<PaymentMethodTotalRow>

    @Query(
        "SELECT dateEpochDay, SUM(amountPaise) AS totalPaise, COUNT(*) AS txnCount " +
            "FROM expenses WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "GROUP BY dateEpochDay ORDER BY dateEpochDay ASC"
    )
    fun observeDailyTotals(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<DailyTotalRow>>

    @Query(
        "SELECT dateEpochDay, SUM(amountPaise) AS totalPaise, COUNT(*) AS txnCount " +
            "FROM expenses WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "GROUP BY dateEpochDay ORDER BY dateEpochDay ASC"
    )
    suspend fun getDailyTotals(
        startEpochDay: Long,
        endEpochDay: Long,
    ): List<DailyTotalRow>

    @Query("SELECT MIN(dateEpochDay) FROM expenses")
    fun observeEarliestEpochDay(): Flow<Long?>

    @Query("SELECT DISTINCT paymentMethod FROM expenses ORDER BY paymentMethod COLLATE NOCASE ASC")
    fun observeDistinctPaymentMethods(): Flow<List<String>>

    @Query(
        "UPDATE expenses SET categoryNameSnapshot = :newName, updatedAt = :updatedAt " +
            "WHERE categoryId = :categoryId"
    )
    suspend fun updateCategorySnapshot(categoryId: Long, newName: String, updatedAt: Long)

    @Query("UPDATE expenses SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun clearCategoryReference(categoryId: Long)

    @Query(
        "UPDATE expenses SET paymentMethod = :newName, updatedAt = :updatedAt " +
            "WHERE paymentMethod = :oldName"
    )
    suspend fun updatePaymentMethodName(oldName: String, newName: String, updatedAt: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
