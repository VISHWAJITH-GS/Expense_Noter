package com.example.exepensenoter.model

import java.util.UUID

enum class TransactionType {
    INCOME, EXPENSE
}

enum class PaymentMethod {
    GPAY, CASH
}

data class Transaction(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val type: TransactionType,
    val amount: Double,
    val note: String,
    val method: PaymentMethod = PaymentMethod.CASH,
    val accountId: String? = null
)
