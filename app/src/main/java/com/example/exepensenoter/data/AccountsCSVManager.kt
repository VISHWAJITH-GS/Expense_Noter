package com.example.exepensenoter.data

import android.content.Context
import com.example.exepensenoter.model.BankAccount
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class AccountsCSVManager(private val context: Context) {
    private val fileName = "accounts.csv"
    private val header = "ID,BankName,AccountNumber,Balance"

    init {
        initFile()
    }

    private fun initFile() {
        val file = File(context.filesDir, fileName)
        if (!file.exists()) {
            try {
                file.writeText("$header\n")
            } catch (e: IOException) { e.printStackTrace() }
        }
    }

    fun addAccount(account: BankAccount) {
        val line = "${account.id},${account.bankName},${account.accountNumber},${account.balance}\n"
        val file = File(context.filesDir, fileName)
        try {
            FileOutputStream(file, true).use { it.write(line.toByteArray()) }
        } catch (e: IOException) { e.printStackTrace() }
    }

    fun readAccounts(): List<BankAccount> {
        val accounts = mutableListOf<BankAccount>()
        val file = File(context.filesDir, fileName)
        if (!file.exists()) return emptyList()

        try {
            file.inputStream().bufferedReader().useLines { lines ->
                lines.forEachIndexed { index, line ->
                    if (index == 0) return@forEachIndexed
                    val parts = line.split(",")
                    if (parts.size >= 4) {
                        try {
                            accounts.add(BankAccount(
                                id = parts[0],
                                bankName = parts[1],
                                accountNumber = parts[2],
                                balance = parts[3].toDouble()
                            ))
                        } catch (_: Exception) {}
                    }
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
        return accounts
    }

    fun updateAccount(updatedAccount: BankAccount) {
        val all = readAccounts().toMutableList()
        val index = all.indexOfFirst { it.id == updatedAccount.id }
        if (index != -1) {
            all[index] = updatedAccount
            saveAllAccounts(all)
        }
    }

    fun deleteAccount(accountId: String) {
        val all = readAccounts().toMutableList()
        all.removeAll { it.id == accountId }
        saveAllAccounts(all)
    }

    private fun saveAllAccounts(accounts: List<BankAccount>) {
        val file = File(context.filesDir, fileName)
        try {
            FileOutputStream(file, false).use { output ->
                output.write("$header\n".toByteArray())
                accounts.forEach { account ->
                    val line = "${account.id},${account.bankName},${account.accountNumber},${account.balance}\n"
                    output.write(line.toByteArray())
                }
            }
        } catch (e: IOException) { e.printStackTrace() }
    }
}
