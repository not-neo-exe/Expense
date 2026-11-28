package com.expense.app.domain.util

/**
 * Stable identifiers for the small set of icons a category can use. Keeping the keys in the
 * domain layer means stored categories never depend on Compose classes.
 */
object CategoryIconCatalog {
    const val DEFAULT = "category"

    val keys: List<String> = listOf(
        "restaurant",
        "directions_bus",
        "bolt",
        "shopping_bag",
        "medical_services",
        "school",
        "home",
        "movie",
        "category",
        "local_cafe",
        "local_gas_station",
        "flight",
        "pets",
        "fitness_center",
        "phone_android",
        "checkroom",
        "savings",
        "card_giftcard",
        "subscriptions",
        "work",
    )

    fun normalize(key: String?): String =
        if (key != null && key in keys) key else DEFAULT
}
