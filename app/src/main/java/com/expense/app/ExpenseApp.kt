package com.expense.app

import android.app.Application
import com.expense.app.di.AppContainer

class ExpenseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
