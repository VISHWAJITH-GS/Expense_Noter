package com.example.exepensenoter.model

import java.util.UUID

data class Loan(
    val id: String = UUID.randomUUID().toString(),
    val bankName: String,
    val loanType: LoanType,
    val principalAmount: Double,
    val interestRate: Double,
    val emiAmount: Double,
    val startDate: String, // Storing as String for CSV consistency (yyyy-MM-dd)
    val dueDate: Int // Day of month (1-31)
)
