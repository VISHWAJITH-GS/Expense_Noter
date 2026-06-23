package com.example.exepensenoter.model

import java.util.UUID

data class BankAccount(
    val id: String = UUID.randomUUID().toString(),
    val bankName: String,
    val accountNumber: String,
    val balance: Double
)
