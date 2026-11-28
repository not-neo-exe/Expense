package com.expense.app.data.local.dao

import androidx.room.ColumnInfo

data class CategoryTotalRow(
    @ColumnInfo(name = "categoryId") val categoryId: Long?,
    @ColumnInfo(name = "categoryNameSnapshot") val categoryName: String,
    @ColumnInfo(name = "totalPaise") val totalPaise: Long,
    @ColumnInfo(name = "txnCount") val transactionCount: Int,
)

data class PaymentMethodTotalRow(
    @ColumnInfo(name = "paymentMethod") val paymentMethod: String,
    @ColumnInfo(name = "totalPaise") val totalPaise: Long,
    @ColumnInfo(name = "txnCount") val transactionCount: Int,
)

data class DailyTotalRow(
    @ColumnInfo(name = "dateEpochDay") val dateEpochDay: Long,
    @ColumnInfo(name = "totalPaise") val totalPaise: Long,
    @ColumnInfo(name = "txnCount") val transactionCount: Int,
)
