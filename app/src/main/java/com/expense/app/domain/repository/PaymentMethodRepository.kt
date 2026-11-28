package com.expense.app.domain.repository

import com.expense.app.domain.model.PaymentMethodOption
import kotlinx.coroutines.flow.Flow

interface PaymentMethodRepository {
    fun observeAll(): Flow<List<PaymentMethodOption>>
    suspend fun getAll(): List<PaymentMethodOption>
    suspend fun add(name: String): Long
    suspend fun update(id: Long, name: String)
    suspend fun delete(id: Long)
}
