package com.example.exepensenoter.model

enum class LoanType {
    HOME_LOAN,
    GOLD_LOAN,
    PERSONAL_LOAN,
    VEHICLE_LOAN,
    EDUCATION_LOAN,
    BUSINESS_LOAN,
    OTHER;

    fun getDisplayName(): String {
        return name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
    }
}
