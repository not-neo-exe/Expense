package com.expense.app.data.repository

import com.expense.app.data.local.entity.CategoryEntity
import com.expense.app.data.local.entity.ExpenseEntity
import com.expense.app.data.local.entity.PaymentMethodEntity
import com.expense.app.domain.model.Category
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.PaymentMethodOption
import java.time.LocalDate

fun ExpenseEntity.toDomain(): Expense = Expense(
    id = id,
    amountPaise = amountPaise,
    description = description,
    categoryId = categoryId,
    categoryName = categoryNameSnapshot,
    paymentMethod = paymentMethod,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    iconKey = iconKey,
    isDefault = isDefault,
    sortOrder = sortOrder,
    createdAt = createdAt,
)

fun PaymentMethodEntity.toDomain(): PaymentMethodOption = PaymentMethodOption(
    id = id,
    name = name,
    isDefault = isDefault,
    sortOrder = sortOrder,
    createdAt = createdAt,
)
