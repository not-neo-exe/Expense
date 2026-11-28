package com.expense.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val isDefault: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
)

@Entity(
    tableName = "payment_methods",
    indices = [Index(value = ["name"], unique = true)],
)
data class PaymentMethodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isDefault: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("dateEpochDay"),
        Index("categoryId"),
        Index("paymentMethod"),
    ],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountPaise: Long,
    val description: String,
    val categoryId: Long?,
    val categoryNameSnapshot: String,
    val paymentMethod: String,
    val dateEpochDay: Long,
    val createdAt: Long,
    val updatedAt: Long,
)
