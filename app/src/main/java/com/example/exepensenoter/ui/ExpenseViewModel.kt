package com.example.exepensenoter.ui

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.exepensenoter.data.AccountsCSVManager
import com.example.exepensenoter.data.CSVManager
import com.example.exepensenoter.data.LoansCSVManager
import com.example.exepensenoter.data.SettingsDataStore
import com.example.exepensenoter.model.BankAccount
import com.example.exepensenoter.model.Loan
import com.example.exepensenoter.model.PaymentMethod
import com.example.exepensenoter.model.Transaction
import com.example.exepensenoter.model.TransactionType
import com.example.exepensenoter.model.ViewRange
import com.example.exepensenoter.worker.EMIWorker
import com.example.exepensenoter.worker.ReminderWorker
import com.example.exepensenoter.widget.BalanceWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val csvManager = CSVManager(application)
    private val accountsManager = AccountsCSVManager(application)
    private val loansManager = LoansCSVManager(application)
    private val settingsDataStore = SettingsDataStore(application)
    
    private val _balance = mutableDoubleStateOf(0.0)
    val balance: State<Double> = _balance

    private val _recentTransactions = mutableStateOf<List<Transaction>>(emptyList())
    val recentTransactions: State<List<Transaction>> = _recentTransactions

    private val _currentRange = mutableStateOf(ViewRange.DAY)
    val currentRange: State<ViewRange> = _currentRange

    private val _selectedMonth = mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH))
    val selectedMonth: State<Int> = _selectedMonth

    private val _selectedYear = mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR))
    val selectedYear: State<Int> = _selectedYear

    private val _selectedDay = mutableStateOf(Calendar.getInstance())
    val selectedDay: State<Calendar> = _selectedDay

    private val _bankAccounts = mutableStateOf<List<BankAccount>>(emptyList())
    val bankAccounts: State<List<BankAccount>> = _bankAccounts

    private val _loans = mutableStateOf<List<Loan>>(emptyList())
    val loans: State<List<Loan>> = _loans

    private val _reminderEnabled = mutableStateOf(false)
    val reminderEnabled: State<Boolean> = _reminderEnabled

    private val _reminderTime = mutableStateOf("21:00")
    val reminderTime: State<String> = _reminderTime

    private val _entryDateTime = mutableStateOf<Calendar?>(null)
    val entryDateTime: State<Calendar?> = _entryDateTime

    private val _rangeIncome = mutableDoubleStateOf(0.0)
    val rangeIncome: State<Double> = _rangeIncome

    private val _rangeExpense = mutableDoubleStateOf(0.0)
    val rangeExpense: State<Double> = _rangeExpense

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    init {
        refreshData()
        loadSettings()
        scheduleEMIReminders()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            _reminderEnabled.value = settingsDataStore.dailyReminderEnabled.first()
            _reminderTime.value = settingsDataStore.reminderTime.first()
        }
    }

    fun setRange(range: ViewRange) {
        _currentRange.value = range
        refreshData()
    }

    fun setSelectedMonth(month: Int) {
        _selectedMonth.intValue = month
        refreshData()
    }

    fun setSelectedYear(year: Int) {
        _selectedYear.intValue = year
        refreshData()
    }

    fun moveDay(days: Int) {
        val newCal = _selectedDay.value.clone() as Calendar
        newCal.add(Calendar.DAY_OF_YEAR, days)
        _selectedDay.value = newCal
        refreshData()
    }

    fun setSelectedDay(calendar: Calendar) {
        _selectedDay.value = calendar
        refreshData()
    }

    fun goToToday() {
        _selectedDay.value = Calendar.getInstance()
        refreshData()
    }

    fun setEntryDateTime(calendar: Calendar?) {
        _entryDateTime.value = calendar
    }

    fun refreshData() {
        _isLoading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val allTransactions = csvManager.readTransactions()
                val allAccounts = accountsManager.readAccounts()
                val allLoans = loansManager.readLoans()
                
                val filtered = allTransactions.filter { transaction ->
                    isWithinRange(transaction.timestamp, _currentRange.value)
                }
                
                var rIncome = 0.0
                var rExpense = 0.0
                filtered.forEach { 
                    if (it.type == TransactionType.INCOME) {
                        rIncome += it.amount
                    } else {
                        rExpense += it.amount
                    }
                }
                
                _rangeIncome.doubleValue = rIncome
                _rangeExpense.doubleValue = rExpense
                _balance.doubleValue = rIncome - rExpense
                _recentTransactions.value = filtered
                _bankAccounts.value = allAccounts
                _loans.value = allLoans
                
                // Update widget
                BalanceWidget.updateAllWidgets(getApplication())
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun isWithinRange(timestamp: String, range: ViewRange): Boolean {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val date = sdf.parse(timestamp) ?: return false
            val cal = Calendar.getInstance()
            cal.time = date
            
            when (range) {
                ViewRange.DAY -> {
                    val target = _selectedDay.value
                    (cal[Calendar.YEAR] == target[Calendar.YEAR]) &&
                    (cal[Calendar.DAY_OF_YEAR] == target[Calendar.DAY_OF_YEAR])
                }
                ViewRange.MONTH -> {
                    (cal[Calendar.YEAR] == _selectedYear.intValue) &&
                    (cal[Calendar.MONTH] == _selectedMonth.intValue)
                }
                ViewRange.YEAR -> {
                    cal[Calendar.YEAR] == _selectedYear.intValue
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    fun addTransaction(type: TransactionType, amount: Double, note: String, method: PaymentMethod, accountId: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val finalDateTime = _entryDateTime.value ?: Calendar.getInstance()
            val timestamp = dateFormat.format(finalDateTime.time)
            
            val transaction = Transaction(
                timestamp = timestamp,
                type = type,
                amount = amount,
                note = note,
                method = method,
                accountId = accountId
            )
            csvManager.addTransaction(transaction)
            
            // Atomic balance adjustment
            if (accountId != null) {
                val accounts = accountsManager.readAccounts()
                val account = accounts.find { it.id == accountId }
                if (account != null) {
                    val newBalance = if (type == TransactionType.INCOME) {
                        account.balance + amount
                    } else {
                        account.balance - amount
                    }
                    accountsManager.updateAccount(account.copy(balance = newBalance))
                }
            }
            
            _entryDateTime.value = null // Reset
            refreshData()
        }
    }

    fun importCSV(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            csvManager.importTransactions(uri)
            refreshData()
        }
    }

    fun exportCSV(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            csvManager.exportTransactions(uri)
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val allTransactions = csvManager.readTransactions()
            val transaction = allTransactions.find { it.id == transactionId }
            
            if (transaction != null && transaction.accountId != null) {
                val accounts = accountsManager.readAccounts()
                val account = accounts.find { it.id == transaction.accountId }
                if (account != null) {
                    // Reverse balance
                    val newBalance = if (transaction.type == TransactionType.INCOME) {
                        account.balance - transaction.amount
                    } else {
                        account.balance + transaction.amount
                    }
                    accountsManager.updateAccount(account.copy(balance = newBalance))
                }
            }
            
            csvManager.deleteTransaction(transactionId)
            refreshData()
        }
    }

    fun updateTransaction(updatedTransaction: Transaction) {
        viewModelScope.launch(Dispatchers.IO) {
            val allTransactions = csvManager.readTransactions()
            val oldTransaction = allTransactions.find { it.id == updatedTransaction.id }
            
            if (oldTransaction != null) {
                // Restore old balance
                if (oldTransaction.accountId != null) {
                    val accounts = accountsManager.readAccounts()
                    val account = accounts.find { it.id == oldTransaction.accountId }
                    if (account != null) {
                        val restoredBalance = if (oldTransaction.type == TransactionType.INCOME) {
                            account.balance - oldTransaction.amount
                        } else {
                            account.balance + oldTransaction.amount
                        }
                        accountsManager.updateAccount(account.copy(balance = restoredBalance))
                    }
                }
                
                // Apply new balance
                if (updatedTransaction.accountId != null) {
                    val accounts = accountsManager.readAccounts()
                    val account = accounts.find { it.id == updatedTransaction.accountId }
                    if (account != null) {
                        val newBalance = if (updatedTransaction.type == TransactionType.INCOME) {
                            account.balance + updatedTransaction.amount
                        } else {
                            account.balance - updatedTransaction.amount
                        }
                        accountsManager.updateAccount(account.copy(balance = newBalance))
                    }
                }
            }
            
            csvManager.updateTransaction(updatedTransaction)
            refreshData()
        }
    }

    // Bank Account Management
    fun addBankAccount(bankName: String, accountNumber: String, balance: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val account = BankAccount(bankName = bankName, accountNumber = accountNumber, balance = balance)
            accountsManager.addAccount(account)
            refreshData()
        }
    }

    fun updateBankAccount(account: BankAccount) {
        viewModelScope.launch(Dispatchers.IO) {
            accountsManager.updateAccount(account)
            refreshData()
        }
    }

    fun deleteBankAccount(accountId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            accountsManager.deleteAccount(accountId)
            refreshData()
        }
    }

    // Loan Management
    fun addLoan(loan: Loan) {
        viewModelScope.launch(Dispatchers.IO) {
            loansManager.addLoan(loan)
            refreshData()
        }
    }

    fun deleteLoan(loanId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            loansManager.deleteLoan(loanId)
            refreshData()
        }
    }

    // Reminder Settings
    fun toggleDailyReminder(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setDailyReminderEnabled(enabled)
            _reminderEnabled.value = enabled
            if (enabled) {
                scheduleDailyReminder(_reminderTime.value)
            } else {
                cancelDailyReminder()
            }
        }
    }

    fun updateReminderTime(time: String) {
        viewModelScope.launch {
            settingsDataStore.setReminderTime(time)
            _reminderTime.value = time
            if (_reminderEnabled.value) {
                scheduleDailyReminder(time)
            }
        }
    }

    private fun scheduleDailyReminder(time: String) {
        val workManager = WorkManager.getInstance(getApplication())
        val (hour, minute) = time.split(":").map { it.toInt() }
        
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }
        
        if (calendar.before(Calendar.getInstance())) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        
        val initialDelay = calendar.timeInMillis - System.currentTimeMillis()
        
        val workRequest = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .build()
            
        workManager.enqueueUniquePeriodicWork(
            "daily_reminder",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    private fun cancelDailyReminder() {
        WorkManager.getInstance(getApplication()).cancelUniqueWork("daily_reminder")
    }

    private fun scheduleEMIReminders() {
        val workManager = WorkManager.getInstance(getApplication())
        val workRequest = PeriodicWorkRequestBuilder<EMIWorker>(24, TimeUnit.HOURS)
            .build()
            
        workManager.enqueueUniquePeriodicWork(
            "emi_reminder",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    fun setCustomStorage(uri: android.net.Uri) {
        csvManager.setCustomUri(uri)
        refreshData()
    }

    fun clearAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            csvManager.clearData()
            refreshData()
        }
    }
}

class ExpenseViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ExpenseViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
