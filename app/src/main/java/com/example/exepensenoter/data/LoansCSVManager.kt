package com.example.exepensenoter.data

import android.content.Context
import com.example.exepensenoter.model.Loan
import com.example.exepensenoter.model.LoanType
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class LoansCSVManager(private val context: Context) {
    private val fileName = "loans.csv"
    private val header = "ID,BankName,LoanType,PrincipalAmount,InterestRate,EMIAmount,StartDate,DueDate"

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

    fun addLoan(loan: Loan) {
        val line = "${loan.id},${loan.bankName},${loan.loanType.name},${loan.principalAmount},${loan.interestRate},${loan.emiAmount},${loan.startDate},${loan.dueDate}\n"
        val file = File(context.filesDir, fileName)
        try {
            FileOutputStream(file, true).use { it.write(line.toByteArray()) }
        } catch (e: IOException) { e.printStackTrace() }
    }

    fun readLoans(): List<Loan> {
        val loans = mutableListOf<Loan>()
        val file = File(context.filesDir, fileName)
        if (!file.exists()) return emptyList()

        try {
            file.inputStream().bufferedReader().useLines { lines ->
                lines.forEachIndexed { index, line ->
                    if (index == 0) return@forEachIndexed
                    val parts = line.split(",")
                    if (parts.size >= 8) {
                        try {
                            loans.add(Loan(
                                id = parts[0],
                                bankName = parts[1],
                                loanType = LoanType.valueOf(parts[2]),
                                principalAmount = parts[3].toDouble(),
                                interestRate = parts[4].toDouble(),
                                emiAmount = parts[5].toDouble(),
                                startDate = parts[6],
                                dueDate = parts[7].toInt()
                            ))
                        } catch (_: Exception) {}
                    }
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
        return loans
    }

    fun updateLoan(updatedLoan: Loan) {
        val all = readLoans().toMutableList()
        val index = all.indexOfFirst { it.id == updatedLoan.id }
        if (index != -1) {
            all[index] = updatedLoan
            saveAllLoans(all)
        }
    }

    fun deleteLoan(loanId: String) {
        val all = readLoans().toMutableList()
        all.removeAll { it.id == loanId }
        saveAllLoans(all)
    }

    private fun saveAllLoans(loans: List<Loan>) {
        val file = File(context.filesDir, fileName)
        try {
            FileOutputStream(file, false).use { output ->
                output.write("$header\n".toByteArray())
                loans.forEach { loan ->
                    val line = "${loan.id},${loan.bankName},${loan.loanType.name},${loan.principalAmount},${loan.interestRate},${loan.emiAmount},${loan.startDate},${loan.dueDate}\n"
                    output.write(line.toByteArray())
                }
            }
        } catch (e: IOException) { e.printStackTrace() }
    }
}
