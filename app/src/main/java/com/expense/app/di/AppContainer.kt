package com.expense.app.di

import android.content.Context
import com.expense.app.BuildConfig
import com.expense.app.backup.BackupManager
import com.expense.app.data.local.ExpenseDatabase
import com.expense.app.data.prefs.AppPreferences
import com.expense.app.data.repository.CategoryRepositoryImpl
import com.expense.app.data.repository.ExpenseRepositoryImpl
import com.expense.app.data.repository.PaymentMethodRepositoryImpl
import com.expense.app.domain.repository.CategoryRepository
import com.expense.app.domain.repository.ExpenseRepository
import com.expense.app.domain.repository.PaymentMethodRepository
import com.expense.app.export.CsvExporter
import com.expense.app.pdf.PdfReportGenerator
import com.expense.app.ui.MessageBus

/**
 * Small, explicit dependency graph. The app has one database and a handful of repositories,
 * so a manual container keeps startup simple and predictable.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val database: ExpenseDatabase = ExpenseDatabase.create(appContext)
    val preferences = AppPreferences(appContext)

    val expenseRepository: ExpenseRepository = ExpenseRepositoryImpl(database)
    val categoryRepository: CategoryRepository = CategoryRepositoryImpl(database)
    val paymentMethodRepository: PaymentMethodRepository = PaymentMethodRepositoryImpl(database)

    val backupManager = BackupManager(
        context = appContext,
        database = database,
        preferences = preferences,
        appVersion = BuildConfig.VERSION_NAME,
    )

    val pdfReportGenerator = PdfReportGenerator()
    val csvExporter = CsvExporter
    val messenger = MessageBus()
    val appVersion: String = BuildConfig.VERSION_NAME
}
