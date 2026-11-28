package com.expense.app.data.prefs

import android.content.Context
import com.expense.app.domain.model.Currency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "expense_preferences",
        Context.MODE_PRIVATE,
    )

    private val _currency = MutableStateFlow(
        Currency.fromCode(preferences.getString(KEY_CURRENCY, Currency.INR.code)),
    )
    val currency: StateFlow<Currency> = _currency.asStateFlow()

    private val _lastCategoryId = MutableStateFlow(
        preferences.getLong(KEY_LAST_CATEGORY, -1L).takeIf { it > 0L },
    )
    val lastCategoryId: StateFlow<Long?> = _lastCategoryId.asStateFlow()

    private val _lastPaymentMethod = MutableStateFlow(
        preferences.getString(KEY_LAST_PAYMENT, null)?.takeIf { it.isNotBlank() },
    )
    val lastPaymentMethod: StateFlow<String?> = _lastPaymentMethod.asStateFlow()

    fun setCurrency(currency: Currency) {
        preferences.edit().putString(KEY_CURRENCY, currency.code).apply()
        _currency.value = currency
    }

    fun setLastCategoryId(id: Long?) {
        if (id == null) {
            preferences.edit().remove(KEY_LAST_CATEGORY).apply()
        } else {
            preferences.edit().putLong(KEY_LAST_CATEGORY, id).apply()
        }
        _lastCategoryId.value = id
    }

    fun setLastPaymentMethod(method: String?) {
        if (method.isNullOrBlank()) {
            preferences.edit().remove(KEY_LAST_PAYMENT).apply()
        } else {
            preferences.edit().putString(KEY_LAST_PAYMENT, method).apply()
        }
        _lastPaymentMethod.value = method
    }

    private companion object {
        const val KEY_CURRENCY = "currency"
        const val KEY_LAST_CATEGORY = "last_category_id"
        const val KEY_LAST_PAYMENT = "last_payment_method"
    }
}
