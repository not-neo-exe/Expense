package com.expense.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expense.app.ui.ExpenseRoot
import com.expense.app.ui.theme.ExpenseTheme
import com.expense.app.ui.theme.LocalCurrency

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                Color.parseColor("#F5F2EA"),
                Color.parseColor("#F5F2EA"),
            ),
        )
        setContent {
            val container = (application as ExpenseApp).container
            val currency by container.preferences.currency.collectAsStateWithLifecycle()
            ExpenseTheme {
                CompositionLocalProvider(LocalCurrency provides currency) {
                    ExpenseRoot(container = container)
                }
            }
        }
    }
}
