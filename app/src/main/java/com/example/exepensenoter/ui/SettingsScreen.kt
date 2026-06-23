package com.example.exepensenoter.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.exepensenoter.model.BankAccount
import com.example.exepensenoter.model.Loan
import com.example.exepensenoter.model.LoanType
import com.example.exepensenoter.model.PaymentMethod
import com.example.exepensenoter.model.Transaction
import com.example.exepensenoter.model.TransactionType
import com.example.exepensenoter.model.ViewRange
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ExpenseViewModel,
    onBack: () -> Unit,
    onSetStorage: () -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onClearData: () -> Unit
) {
    var showClearConfirmation by remember { mutableStateOf(false) }
    var showVisualize by remember { mutableStateOf(false) }
    var selectedMethodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    
    val selectedMonth by viewModel.selectedMonth
    val selectedYear by viewModel.selectedYear
    val recentTransactions by viewModel.recentTransactions
    val bankAccounts by viewModel.bankAccounts
    val loans by viewModel.loans
    val reminderEnabled by viewModel.reminderEnabled
    val reminderTime by viewModel.reminderTime
    
    val haptic = LocalHapticFeedback.current

    var showAddAccount by remember { mutableStateOf(false) }
    var showAddLoan by remember { mutableStateOf(false) }

    // Ensure we have monthly data if visualizing
    LaunchedEffect(showVisualize) {
        if (showVisualize) {
            viewModel.setRange(ViewRange.MONTH)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(if (isPressed) 0.8f else 1f, label = "backScale")
                    
                    IconButton(
                        onClick = onBack,
                        interactionSource = interactionSource,
                        modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Visualization & Insights", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (selectedMonth == 0) {
                                viewModel.setSelectedMonth(11)
                                viewModel.setSelectedYear(selectedYear - 1)
                            } else {
                                viewModel.setSelectedMonth(selectedMonth - 1)
                            }
                        }) {
                            Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Prev", modifier = Modifier.size(16.dp))
                        }

                        AnimatedContent(
                            targetState = "${DateFormatSymbols().months[selectedMonth]} $selectedYear",
                            transitionSpec = {
                                (fadeIn() + slideInHorizontally { -20 }).togetherWith(fadeOut() + slideOutHorizontally { 20 })
                            },
                            label = "monthYearAnimation"
                        ) { text ->
                            Text(
                                text = text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (selectedMonth == 11) {
                                viewModel.setSelectedMonth(0)
                                viewModel.setSelectedYear(selectedYear + 1)
                            } else {
                                viewModel.setSelectedMonth(selectedMonth + 1)
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = "Next", modifier = Modifier.size(16.dp))
                        }
                    }

                    // Payment Method Filter for Insights
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val interactionSourceAll = remember { MutableInteractionSource() }
                        val isPressedAll by interactionSourceAll.collectIsPressedAsState()
                        val scaleAll by animateFloatAsState(if (isPressedAll) 0.95f else 1f, label = "filterAllScale")

                        FilterChip(
                            selected = selectedMethodFilter == null,
                            onClick = { 
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedMethodFilter = null 
                            },
                            label = { Text("All") },
                            interactionSource = interactionSourceAll,
                            modifier = Modifier.graphicsLayer(scaleX = scaleAll, scaleY = scaleAll)
                        )
                        PaymentMethod.entries.forEach { method ->
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val scale by animateFloatAsState(if (isPressed) 0.95f else 1f, label = "filterScale")

                            FilterChip(
                                selected = selectedMethodFilter == method,
                                onClick = { 
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMethodFilter = method 
                                },
                                label = { Text(method.name) },
                                interactionSource = interactionSource,
                                modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
                            )
                        }
                    }

                    val interactionSourceVis = remember { MutableInteractionSource() }
                    val isPressedVis by interactionSourceVis.collectIsPressedAsState()
                    val scaleVis by animateFloatAsState(if (isPressedVis) 0.98f else 1f, label = "visualizeBtnScale")

                    Button(
                        onClick = { 
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showVisualize = !showVisualize 
                        },
                        modifier = Modifier.fillMaxWidth().graphicsLayer(scaleX = scaleVis, scaleY = scaleVis),
                        interactionSource = interactionSourceVis,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (showVisualize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text(if (showVisualize) "Hide Insights" else "Show Insights & Trend")
                    }

                    AnimatedVisibility(
                        visible = showVisualize,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(16.dp))
                            DataAnalysisView(transactions = recentTransactions, methodFilter = selectedMethodFilter)
                            Spacer(modifier = Modifier.height(16.dp))
                            TrendChart(transactions = recentTransactions, month = selectedMonth, year = selectedYear, methodFilter = selectedMethodFilter)
                        }
                    }
                }
            }

            Text("Reminders", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Daily Reminder", fontWeight = FontWeight.Bold)
                            Text("Remind me to log expenses", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = reminderEnabled, 
                            onCheckedChange = { 
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleDailyReminder(it) 
                            }
                        )
                    }
                    AnimatedVisibility(
                        visible = reminderEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        val context = LocalContext.current
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Reminder Time")
                                TextButton(onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val (h, m) = reminderTime.split(":").map { it.toInt() }
                                    android.app.TimePickerDialog(context, { _, hh, mm ->
                                        viewModel.updateReminderTime("%02d:%02d".format(hh, mm))
                                    }, h, m, true).show()
                                }) {
                                    Text(reminderTime, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Text("Bank Accounts", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            bankAccounts.forEach { account ->
                BankAccountItem(
                    account = account,
                    onDelete = { viewModel.deleteBankAccount(account.id) },
                    haptic = haptic
                )
            }
            Button(
                onClick = { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showAddAccount = true 
                }, 
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add Bank Account")
            }

            Text("Loan Management", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            loans.forEach { loan ->
                LoanItem(
                    loan = loan,
                    onDelete = { viewModel.deleteLoan(loan.id) },
                    haptic = haptic
                )
            }
            Button(
                onClick = { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showAddLoan = true 
                }, 
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add Loan")
            }

            Text("Storage & Data", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSetStorage()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            ) {
                Text("Set Storage Location")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onImport()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                ) {
                    Text("Import Data")
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onExport()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                ) {
                    Text("Export Data")
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showClearConfirmation = true 
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
            ) {
                Text("CLEAR ALL DATA", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAddAccount) {
        AddAccountDialog(
            onDismiss = { showAddAccount = false },
            onSave = { name, number, balance ->
                viewModel.addBankAccount(name, number, balance)
                showAddAccount = false
            }
        )
    }

    if (showAddLoan) {
        AddLoanDialog(
            onDismiss = { showAddLoan = false },
            onSave = { loan ->
                viewModel.addLoan(loan)
                showAddLoan = false
            }
        )
    }

    if (showClearConfirmation) {
        var clearInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear All Data?", fontWeight = FontWeight.Bold, color = Color.Red) },
            text = {
                Column {
                    Text("This will permanently delete all transactions. This action cannot be undone.")
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Type 'clear' below to confirm:")
                    OutlinedTextField(
                        value = clearInput,
                        onValueChange = { clearInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("clear") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearData()
                        showClearConfirmation = false
                    },
                    enabled = clearInput.lowercase() == "clear",
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("CLEAR ALL")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("CANCEL")
                }
            }
        )
    }
}

@Composable
fun AddAccountDialog(onDismiss: () -> Unit, onSave: (String, String, Double) -> Unit) {
    var bankName by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bank Account", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it }, label = { Text("Account Number") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = balance, onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) balance = it }, label = { Text("Initial Balance") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        },
        confirmButton = {
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "saveAccScale")
            
            Button(
                onClick = {
                    val bal = balance.toDoubleOrNull() ?: 0.0
                    if (bankName.isNotBlank() && accountNumber.isNotBlank()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(bankName, accountNumber, bal)
                    }
                },
                interactionSource = interactionSource,
                modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale),
                enabled = bankName.isNotBlank() && accountNumber.isNotBlank()
            ) { Text("SAVE", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { 
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "cancelAccScale")

            TextButton(
                onClick = onDismiss,
                interactionSource = interactionSource,
                modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
            ) { Text("CANCEL") } 
        }
    )
}

@Composable
fun AddLoanDialog(onDismiss: () -> Unit, onSave: (Loan) -> Unit) {
    var bankName by remember { mutableStateOf("") }
    var loanType by remember { mutableStateOf(LoanType.PERSONAL_LOAN) }
    var principal by remember { mutableStateOf("") }
    var interest by remember { mutableStateOf("") }
    var emi by remember { mutableStateOf("") }
    var dueDate by remember { mutableIntStateOf(1) }
    var expandedType by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Loan Details", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, modifier = Modifier.fillMaxWidth())
                
                Box {
                    OutlinedButton(
                        onClick = { expandedType = true }, 
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Type: ${loanType.getDisplayName()}")
                    }
                    DropdownMenu(expanded = expandedType, onDismissRequest = { expandedType = false }) {
                        LoanType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.getDisplayName()) }, 
                                onClick = { 
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    loanType = type; expandedType = false 
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(value = principal, onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) principal = it }, label = { Text("Principal Amount") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(value = interest, onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) interest = it }, label = { Text("Interest Rate (%)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(value = emi, onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) emi = it }, label = { Text("EMI Amount") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal))
                
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Due Day: $dueDate")
                    Slider(
                        value = dueDate.toFloat(), 
                        onValueChange = { 
                            if (it.toInt() != dueDate) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dueDate = it.toInt() 
                        }, 
                        valueRange = 1f..31f, 
                        steps = 30, 
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "saveLoanScale")

            Button(
                onClick = {
                    val p = principal.toDoubleOrNull() ?: 0.0
                    val i = interest.toDoubleOrNull() ?: 0.0
                    val e = emi.toDoubleOrNull() ?: 0.0
                    if (bankName.isNotBlank() && p > 0 && e > 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(Loan(bankName = bankName, loanType = loanType, principalAmount = p, interestRate = i, emiAmount = e, startDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().time), dueDate = dueDate))
                    }
                },
                interactionSource = interactionSource,
                modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
            ) { Text("SAVE", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { 
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "cancelLoanScale")

            TextButton(
                onClick = onDismiss,
                interactionSource = interactionSource,
                modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
            ) { Text("CANCEL") } 
        }
    )
}
@Composable
fun DataAnalysisView(transactions: List<Transaction>, methodFilter: PaymentMethod?) {
    val filtered = if (methodFilter != null) {
        transactions.filter { it.method == methodFilter }
    } else {
        transactions
    }

    val totalIncome = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val totalExpense = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val savings = totalIncome - totalExpense

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Monthly Summary", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoBox(label = "Income", value = totalIncome, color = Color(0xFF2E7D32), modifier = Modifier.weight(1f))
            InfoBox(label = "Expense", value = totalExpense, color = Color(0xFFC62828), modifier = Modifier.weight(1f))
        }
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = if (savings >= 0) Color(0xFFE8F5E9) else Color(0xFFFFEBEE))
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Net Savings", fontWeight = FontWeight.Medium)
                Text(
                    "₹${"%.2f".format(savings)}",
                    fontWeight = FontWeight.Bold,
                    color = if (savings >= 0) Color(0xFF2E7D32) else Color(0xFFC62828),
                    fontSize = 18.sp
                )
            }
        }
    }
}

@Composable
fun InfoBox(label: String, value: Double, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, fontSize = 12.sp, color = color)
            Text("₹${"%.2f".format(value)}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = color)
        }
    }
}

@Composable
fun TrendChart(transactions: List<Transaction>, month: Int, year: Int, methodFilter: PaymentMethod?) {
    val dailyData = remember(transactions, month, year, methodFilter) {
        val daysInMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)

        val expenses = DoubleArray(daysInMonth) { 0.0 }
        val income = DoubleArray(daysInMonth) { 0.0 }
        
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val filtered = if (methodFilter != null) transactions.filter { it.method == methodFilter } else transactions
        
        filtered.forEach { 
            try {
                val date = sdf.parse(it.timestamp)
                if (date != null) {
                    val cal = Calendar.getInstance().apply { time = date }
                    if (cal.get(Calendar.MONTH) == month && cal.get(Calendar.YEAR) == year) {
                        val day = cal.get(Calendar.DAY_OF_MONTH)
                        if (day in 1..daysInMonth) {
                            if (it.type == TransactionType.EXPENSE) {
                                expenses[day - 1] += it.amount
                            } else {
                                income[day - 1] += it.amount
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        Pair(income, expenses)
    }

    val dailyIncome = dailyData.first
    val dailyExpenses = dailyData.second
    val maxVal = maxOf(dailyIncome.maxOrNull() ?: 1.0, dailyExpenses.maxOrNull() ?: 1.0)
    val displayMax = if (maxVal == 0.0) 1.0 else maxVal

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(Color(0xFF2E7D32), RoundedCornerShape(2.dp)))
            Text(" Income", fontSize = 10.sp, color = Color.Gray)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(10.dp).background(Color(0xFFC62828), RoundedCornerShape(2.dp)))
            Text(" Expense", fontSize = 10.sp, color = Color.Gray)
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (i in dailyIncome.indices) {
                    val inc = dailyIncome[i]
                    val exp = dailyExpenses[i]
                    
                    Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                        if (inc > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight((inc / displayMax).toFloat().coerceIn(0.01f, 1f))
                                    .background(Color(0xFF2E7D32).copy(alpha = 0.7f), RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp))
                            )
                        }
                        if (exp > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight((exp / displayMax).toFloat().coerceIn(0.01f, 1f))
                                    .background(Color(0xFFC62828).copy(alpha = 0.7f), RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp))
                            )
                        }
                        if (inc == 0.0 && exp == 0.0) {
                            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(MaterialTheme.colorScheme.outlineVariant))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("1", fontSize = 10.sp, color = Color.Gray)
            Text("${dailyIncome.size / 2}", fontSize = 10.sp, color = Color.Gray)
            Text("${dailyIncome.size}", fontSize = 10.sp, color = Color.Gray)
        }
    }
}

@Composable
fun BankAccountItem(
    account: BankAccount,
    onDelete: () -> Unit,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.bankName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "A/c: ${account.accountNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "₹${"%.2f".format(account.balance)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Box {
                    IconButton(onClick = { 
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showMenu = true 
                    }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Delete Account", color = Color.Red) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoanItem(
    loan: Loan,
    onDelete: () -> Unit,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = loan.bankName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = loan.loanType.getDisplayName(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "EMI: ₹${"%.2f".format(loan.emiAmount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Due: Day ${loan.dueDate}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box {
                IconButton(onClick = { 
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMenu = true 
                }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Delete Loan", color = Color.Red) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

