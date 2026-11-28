package com.expense.app.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import com.expense.app.data.local.dao.CategoryDao
import com.expense.app.data.local.dao.ExpenseDao
import com.expense.app.data.local.dao.PaymentMethodDao
import com.expense.app.data.local.entity.CategoryEntity
import com.expense.app.data.local.entity.ExpenseEntity
import com.expense.app.data.local.entity.PaymentMethodEntity

@Database(
    entities = [
        ExpenseEntity::class,
        CategoryEntity::class,
        PaymentMethodEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun paymentMethodDao(): PaymentMethodDao

    companion object {
        const val NAME = "expense.db"

        /**
         * Every schema change must add a non-destructive migration here. The app never uses
         * destructive fallbacks, so a user's financial records are preserved across updates.
         */
        val MIGRATIONS: Array<Migration> = emptyArray()

        fun create(context: Context): ExpenseDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ExpenseDatabase::class.java,
                NAME,
            )
                .addMigrations(*MIGRATIONS)
                .addCallback(SeedCallback())
                .build()
    }
}

internal class SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()

        val categories = listOf(
            SeedCategory(1, "Food & Groceries", "restaurant", 0),
            SeedCategory(2, "Transportation", "directions_bus", 1),
            SeedCategory(3, "Utilities", "bolt", 2),
            SeedCategory(4, "Shopping", "shopping_bag", 3),
            SeedCategory(5, "Healthcare", "medical_services", 4),
            SeedCategory(6, "Education", "school", 5),
            SeedCategory(7, "Household", "home", 6),
            SeedCategory(8, "Entertainment", "movie", 7),
            SeedCategory(9, "Other", "category", 8),
        )
        categories.forEach { category ->
            db.execSQL(
                "INSERT INTO categories (id, name, iconKey, isDefault, sortOrder, createdAt) " +
                    "VALUES (?, ?, ?, 1, ?, ?)",
                arrayOf(category.id, category.name, category.iconKey, category.sortOrder, now),
            )
        }

        val methods = listOf(
            SeedMethod(1, "Cash", 0),
            SeedMethod(2, "UPI", 1),
            SeedMethod(3, "Debit Card", 2),
            SeedMethod(4, "Credit Card", 3),
            SeedMethod(5, "Bank Transfer", 4),
            SeedMethod(6, "Other", 5),
        )
        methods.forEach { method ->
            db.execSQL(
                "INSERT INTO payment_methods (id, name, isDefault, sortOrder, createdAt) " +
                    "VALUES (?, ?, 1, ?, ?)",
                arrayOf(method.id, method.name, method.sortOrder, now),
            )
        }
    }

    private data class SeedCategory(
        val id: Long,
        val name: String,
        val iconKey: String,
        val sortOrder: Int,
    )

    private data class SeedMethod(
        val id: Long,
        val name: String,
        val sortOrder: Int,
    )
}
