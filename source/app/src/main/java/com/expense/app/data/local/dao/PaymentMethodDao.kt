package com.expense.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.expense.app.data.local.entity.PaymentMethodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentMethodDao {

    @Insert
    suspend fun insert(method: PaymentMethodEntity): Long

    @Insert
    suspend fun insertAll(methods: List<PaymentMethodEntity>)

    @Update
    suspend fun update(method: PaymentMethodEntity)

    @Query("DELETE FROM payment_methods WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM payment_methods")
    suspend fun deleteAll()

    @Query(
        "SELECT * FROM payment_methods ORDER BY isDefault DESC, " +
            "sortOrder ASC, createdAt ASC, name COLLATE NOCASE ASC"
    )
    fun observeAll(): Flow<List<PaymentMethodEntity>>

    @Query(
        "SELECT * FROM payment_methods ORDER BY isDefault DESC, " +
            "sortOrder ASC, createdAt ASC, name COLLATE NOCASE ASC"
    )
    suspend fun getAll(): List<PaymentMethodEntity>

    @Query("SELECT * FROM payment_methods WHERE id = :id")
    suspend fun getById(id: Long): PaymentMethodEntity?

    @Query("SELECT * FROM payment_methods WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): PaymentMethodEntity?

    @Query("SELECT COUNT(*) FROM payment_methods")
    suspend fun count(): Int
}
