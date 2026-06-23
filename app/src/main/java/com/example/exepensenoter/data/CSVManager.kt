package com.example.exepensenoter.data

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.exepensenoter.model.PaymentMethod
import com.example.exepensenoter.model.Transaction
import com.example.exepensenoter.model.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class CSVManager(private val context: Context) {
    private val defaultFileName = "expenses.csv"
    private val header = "ID,Timestamp,Type,Amount,Note,Method,AccountID"

    // Get the URI from SharedPreferences (if the user has selected one)
    private var persistedUri: Uri?
        get() {
            val uriString = context.getSharedPreferences("prefs", Context.MODE_PRIVATE).getString("csv_uri", null)
            return uriString?.toUri()
        }
        set(value) {
            context.getSharedPreferences("prefs", Context.MODE_PRIVATE).edit {
                putString("csv_uri", value?.toString())
            }
        }

    init {
        initFile()
    }

    private fun initFile() {
        val uri = persistedUri
        if (uri == null) {
            val file = File(context.filesDir, defaultFileName)
            if (!file.exists()) {
                try {
                    file.writeText("$header\n")
                } catch (e: IOException) { e.printStackTrace() }
            }
        } else {
            // Check if file exists at URI, if not, create it
            try {
                context.contentResolver.openInputStream(uri)?.use { it.close() }
            } catch (_: Exception) {
                try {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { 
                        it.write("$header\n".toByteArray())
                    }
                } catch (ioe: IOException) { ioe.printStackTrace() }
            }
        }
    }

    fun setCustomUri(uri: Uri) {
        persistedUri = uri
        initFile()
    }

    fun addTransaction(transaction: Transaction) {
        val line = "${transaction.id},${transaction.timestamp},${transaction.type.name},${transaction.amount},\"${transaction.note.replace("\"", "\"\"")}\",${transaction.method.name},${transaction.accountId ?: ""}\n"
        val uri = persistedUri
        try {
            if (uri == null) {
                val file = File(context.filesDir, defaultFileName)
                FileOutputStream(file, true).use { it.write(line.toByteArray()) }
            } else {
                context.contentResolver.openOutputStream(uri, "wa")?.use { 
                    it.write(line.toByteArray())
                }
            }
        } catch (e: IOException) { e.printStackTrace() }
    }

    fun readTransactions(): List<Transaction> {
        val transactions = mutableListOf<Transaction>()
        val uri = persistedUri
        var needsMigration = false
        
        try {
            val inputStream = if (uri == null) {
                val file = File(context.filesDir, defaultFileName)
                if (!file.exists()) return emptyList()
                file.inputStream()
            } else {
                context.contentResolver.openInputStream(uri)
            }

            inputStream?.bufferedReader()?.useLines { lines ->
                lines.forEachIndexed { index, line ->
                    if (index == 0) {
                        if (line != header) needsMigration = true
                        return@forEachIndexed
                    }
                    val parts = parseCsvLine(line)
                    if (parts.size >= 7) {
                        try {
                            transactions.add(Transaction(
                                id = parts[0],
                                timestamp = parts[1],
                                type = TransactionType.valueOf(parts[2]),
                                amount = parts[3].toDouble(),
                                note = parts[4],
                                method = try { 
                                    val m = parts[5]
                                    if (m == "BANK") PaymentMethod.GPAY else PaymentMethod.valueOf(m) 
                                } catch(_: Exception) { PaymentMethod.CASH },
                                accountId = parts[6].ifBlank { null }
                            ))
                        } catch (_: Exception) {}
                    } else if (parts.size == 6) {
                        try {
                            transactions.add(Transaction(
                                id = parts[0],
                                timestamp = parts[1],
                                type = TransactionType.valueOf(parts[2]),
                                amount = parts[3].toDouble(),
                                note = parts[4],
                                method = PaymentMethod.CASH
                            ))
                        } catch (_: Exception) {}
                    } else if (parts.size == 4) {
                        // Compatibility for old format without ID
                        try {
                            // Use a deterministic ID for migration consistency
                            val deterministicId = "migrated_${parts[0].hashCode()}_${parts[2].hashCode()}_${parts[3].hashCode()}"
                            transactions.add(Transaction(
                                id = deterministicId,
                                timestamp = parts[0],
                                type = TransactionType.valueOf(parts[1]),
                                amount = parts[2].toDouble(),
                                note = parts[3],
                                method = PaymentMethod.CASH
                            ))
                        } catch (_: Exception) {}
                    }
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
        
        if (needsMigration && transactions.isNotEmpty()) {
            // Save in new format to persist the generated IDs
            saveAllTransactions(transactions)
        }
        
        return transactions.reversed()
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '\"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '\"') {
                    current.append('\"'); i++
                } else inQuotes = !inQuotes
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString()); current = StringBuilder()
            } else current.append(c)
            i++
        }
        result.add(current.toString())
        return result
    }

    fun importTransactions(fromUri: Uri) {
        try {
            context.contentResolver.openInputStream(fromUri)?.bufferedReader()?.useLines { lines ->
                lines.drop(1).forEach { line ->
                    val parts = parseCsvLine(line)
                    if (parts.size >= 7) {
                        try {
                            val transaction = Transaction(
                                id = parts[0],
                                timestamp = parts[1],
                                type = TransactionType.valueOf(parts[2]),
                                amount = parts[3].toDouble(),
                                note = parts[4],
                                method = try { 
                                    val m = parts[5]
                                    if (m == "BANK") PaymentMethod.GPAY else PaymentMethod.valueOf(m)
                                } catch(_: Exception) { PaymentMethod.CASH },
                                accountId = parts[6].ifBlank { null }
                            )
                            addTransaction(transaction)
                        } catch (_: Exception) {}
                    } else if (parts.size >= 6) {
                        try {
                            val transaction = Transaction(
                                id = parts[0],
                                timestamp = parts[1],
                                type = TransactionType.valueOf(parts[2]),
                                amount = parts[3].toDouble(),
                                note = parts[4],
                                method = PaymentMethod.CASH
                            )
                            addTransaction(transaction)
                        } catch (_: Exception) {}
                    } else if (parts.size == 4) {
                        try {
                            val transaction = Transaction(
                                timestamp = parts[0],
                                type = TransactionType.valueOf(parts[1]),
                                amount = parts[2].toDouble(),
                                note = parts[3],
                                method = PaymentMethod.CASH
                            )
                            addTransaction(transaction)
                        } catch (_: Exception) {}
                    }
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    fun exportTransactions(toUri: Uri) {
        val all = readTransactions().reversed() // Reversed because readTransactions returns newest first
        try {
            context.contentResolver.openOutputStream(toUri, "wt")?.use { output ->
                output.write("$header\n".toByteArray())
                all.forEach { transaction ->
                    val line = "${transaction.id},${transaction.timestamp},${transaction.type.name},${transaction.amount},\"${transaction.note.replace("\"", "\"\"")}\",${transaction.method.name},${transaction.accountId ?: ""}\n"
                    output.write(line.toByteArray())
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    fun deleteTransaction(transactionId: String) {
        val all = readTransactions().reversed().toMutableList()
        all.removeAll { it.id == transactionId }
        saveAllTransactions(all)
    }

    fun updateTransaction(updatedTransaction: Transaction) {
        val all = readTransactions().reversed().toMutableList()
        val index = all.indexOfFirst { it.id == updatedTransaction.id }
        if (index != -1) {
            all[index] = updatedTransaction
            saveAllTransactions(all)
        }
    }

    private fun saveAllTransactions(transactions: List<Transaction>) {
        val uri = persistedUri
        try {
            val outputStream = if (uri == null) {
                val file = File(context.filesDir, defaultFileName)
                FileOutputStream(file, false)
            } else {
                context.contentResolver.openOutputStream(uri, "wt")
            }

            outputStream?.use { output ->
                output.write("$header\n".toByteArray())
                transactions.forEach { transaction ->
                    val line = "${transaction.id},${transaction.timestamp},${transaction.type.name},${transaction.amount},\"${transaction.note.replace("\"", "\"\"")}\",${transaction.method.name},${transaction.accountId ?: ""}\n"
                    output.write(line.toByteArray())
                }
            }
        } catch (e: IOException) { e.printStackTrace() }
    }

    fun clearData() {
        val uri = persistedUri
        try {
            if (uri == null) {
                val file = File(context.filesDir, defaultFileName)
                file.writeText("$header\n")
            } else {
                context.contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write("$header\n".toByteArray())
                }
            }
        } catch (e: IOException) { e.printStackTrace() }
    }
}
