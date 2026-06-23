package com.example.exepensenoter.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.exepensenoter.model.Transaction
import com.example.exepensenoter.model.TransactionType
import com.example.exepensenoter.model.ViewRange
import com.example.exepensenoter.model.PaymentMethod
import com.example.exepensenoter.model.BankAccount
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import android.app.DatePickerDialog
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: ExpenseViewModel,
    onOpenSettings: () -> Unit
) {
    val balance by viewModel.balance
    val recentTransactions by viewModel.recentTransactions
    val currentRange by viewModel.currentRange
    val rangeIncome by viewModel.rangeIncome
    val rangeExpense by viewModel.rangeExpense
    
    val selectedMonth by viewModel.selectedMonth
    val selectedYear by viewModel.selectedYear
    val selectedDay by viewModel.selectedDay
    val bankAccounts by viewModel.bankAccounts

    var showDialog by remember { mutableStateOf<TransactionType?>(null) }
    var isExpanded by remember(currentRange) { mutableStateOf(false) }
    var filterType by remember(currentRange) { mutableStateOf<TransactionType?>(null) }

    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showActionMenu by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf<Transaction?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf<Transaction?>(null) }

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            CenterAlignedTopAppBar(
                title = { Text("Expense Noter", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentRange == ViewRange.YEAR,
                    onClick = { viewModel.setRange(ViewRange.YEAR) },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Year") },
                    label = { Text("YEAR", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = currentRange == ViewRange.DAY,
                    onClick = { viewModel.setRange(ViewRange.DAY) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Day") },
                    label = { Text("DAY", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                NavigationBarItem(
                    selected = currentRange == ViewRange.MONTH,
                    onClick = { viewModel.setRange(ViewRange.MONTH) },
                    icon = { Icon(Icons.Default.Info, contentDescription = "Month") },
                    label = { Text("MONTH", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // Month/Year Selector
                    if (currentRange == ViewRange.MONTH || currentRange == ViewRange.YEAR) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                if (currentRange == ViewRange.MONTH) {
                                    if (selectedMonth == 0) {
                                        viewModel.setSelectedMonth(11)
                                        viewModel.setSelectedYear(selectedYear - 1)
                                    } else {
                                        viewModel.setSelectedMonth(selectedMonth - 1)
                                    }
                                } else {
                                    viewModel.setSelectedYear(selectedYear - 1)
                                }
                            }) {
                                Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Prev")
                            }

                            val label = if (currentRange == ViewRange.MONTH) {
                                "${DateFormatSymbols().months[selectedMonth]} $selectedYear"
                            } else {
                                "$selectedYear"
                            }
                            Text(text = label, fontWeight = FontWeight.Bold, fontSize = 18.sp)

                            IconButton(onClick = {
                                if (currentRange == ViewRange.MONTH) {
                                    if (selectedMonth == 11) {
                                        viewModel.setSelectedMonth(0)
                                        viewModel.setSelectedYear(selectedYear + 1)
                                    } else {
                                        viewModel.setSelectedMonth(selectedMonth + 1)
                                    }
                                } else {
                                    viewModel.setSelectedYear(selectedYear + 1)
                                }
                            }) {
                                Icon(Icons.Default.ArrowForwardIos, contentDescription = "Next")
                            }
                        }
                    } else if (currentRange == ViewRange.DAY) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.moveDay(-1) }) {
                                Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Prev")
                            }

                            val context = LocalContext.current
                            val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
                            Text(
                                text = if (isToday(selectedDay)) "Today" else sdf.format(selectedDay.time),
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                modifier = Modifier.clickable {
                                    DatePickerDialog(context, { _, y, m, d ->
                                        val newCal = Calendar.getInstance()
                                        newCal.set(y, m, d)
                                        viewModel.setSelectedDay(newCal)
                                    }, selectedDay.get(Calendar.YEAR), selectedDay.get(Calendar.MONTH), selectedDay.get(Calendar.DAY_OF_MONTH)).show()
                                }
                            )

                            IconButton(onClick = { viewModel.moveDay(1) }) {
                                Icon(Icons.Default.ArrowForwardIos, contentDescription = "Next")
                            }
                        }
                    } else {
                        Text(
                            text = "Current Balance",
                            fontSize = 20.sp,
                            color = Color.Gray
                        )
                    }

                    val balanceColor by animateColorAsState(
                        targetValue = if (balance >= 0) Color(0xFF2E7D32) else Color(0xFFC62828),
                        label = "balanceColor"
                    )

                    // Animating Number (Counter Effect)
                    val animatedBalance by animateFloatAsState(
                        targetValue = balance.toFloat(),
                        animationSpec = tween(durationMillis = 1000),
                        label = "balanceCounter"
                    )

                    Text(
                        text = "₹${"%.2f".format(animatedBalance)}",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black,
                        color = balanceColor
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    AnimatedVisibility(
                        visible = currentRange == ViewRange.DAY,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            // Add Income Button
                            Button(
                                onClick = { showDialog = TransactionType.INCOME },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(70.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("ADD INCOME", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Add Expense Button
                            Button(
                                onClick = { showDialog = TransactionType.EXPENSE },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(70.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("ADD EXPENSE", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }

                    // Summary Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val incomeCardColor by animateColorAsState(
                            targetValue = if (filterType == TransactionType.INCOME) Color(0xFF2E7D32).copy(alpha = 0.2f) else Color(0xFFE8F5E9),
                            label = "incomeCardColor"
                        )
                        val incomeBorderColor by animateColorAsState(
                            targetValue = if (filterType == TransactionType.INCOME) Color(0xFF2E7D32) else Color.Transparent,
                            label = "incomeBorderColor"
                        )

                        Card(
                            onClick = { filterType = if (filterType == TransactionType.INCOME) null else TransactionType.INCOME },
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = incomeCardColor),
                            border = if (incomeBorderColor != Color.Transparent) BorderStroke(2.dp, incomeBorderColor) else null
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                val animatedIncome by animateFloatAsState(rangeIncome.toFloat(), tween(1000))
                                Text("Income", fontSize = 14.sp, color = Color(0xFF2E7D32))
                                Text("₹${"%.2f".format(animatedIncome)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                            }
                        }

                        val expenseCardColor by animateColorAsState(
                            targetValue = if (filterType == TransactionType.EXPENSE) Color(0xFFC62828).copy(alpha = 0.2f) else Color(0xFFFFEBEE),
                            label = "expenseCardColor"
                        )
                        val expenseBorderColor by animateColorAsState(
                            targetValue = if (filterType == TransactionType.EXPENSE) Color(0xFFC62828) else Color.Transparent,
                            label = "expenseBorderColor"
                        )

                        Card(
                            onClick = { filterType = if (filterType == TransactionType.EXPENSE) null else TransactionType.EXPENSE },
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = expenseCardColor),
                            border = if (expenseBorderColor != Color.Transparent) BorderStroke(2.dp, expenseBorderColor) else null
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                val animatedExpense by animateFloatAsState(rangeExpense.toFloat(), tween(1000))
                                Text("Expense", fontSize = 14.sp, color = Color(0xFFC62828))
                                Text("₹${"%.2f".format(animatedExpense)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    val rangeTitle = when (filterType) {
                        TransactionType.INCOME -> "Income in ${currentRange.name.lowercase()}"
                        TransactionType.EXPENSE -> "Expense in ${currentRange.name.lowercase()}"
                        null -> "Recent in ${currentRange.name.lowercase()}"
                    }

                    Text(
                        text = rangeTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }

            val filteredTransactions = if (filterType != null) {
                recentTransactions.filter { it.type == filterType }
            } else {
                recentTransactions
            }

            if (filteredTransactions.isEmpty()) {
                item {
                    Text("No transactions found", color = Color.Gray)
                }
            } else {
                val displayList = if (isExpanded) filteredTransactions else filteredTransactions.take(10)

                items(
                    items = displayList,
                    key = { it.id }
                ) { transaction ->
                    TransactionItem(
                        transaction = transaction,
                        onLongClick = {
                            selectedTransaction = transaction
                            showActionMenu = true
                        }
                    )
                }

                if (!isExpanded && filteredTransactions.size > 10) {
                    item {
                        TextButton(
                            onClick = { isExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Show More (${filteredTransactions.size - 10} more)")
                        }
                    }
                } else if (isExpanded && filteredTransactions.size > 10) {
                    item {
                        TextButton(
                            onClick = { isExpanded = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Show Less")
                        }
                    }
                }
            }
        }
    }

    showDialog?.let { transactionType: TransactionType ->
        EntryDialog(
            type = transactionType,
            bankAccounts = bankAccounts,
            onDismiss = { showDialog = null },
            onSave = { amount: Double, note: String, method: PaymentMethod, accountId: String?, customDateTime: Calendar? ->
                viewModel.setEntryDateTime(customDateTime)
                viewModel.addTransaction(transactionType, amount, note, method, accountId)
                showDialog = null
            }
        )
    }

    if (showActionMenu && selectedTransaction != null) {
        AlertDialog(
            onDismissRequest = { showActionMenu = false },
            title = { Text("Select Action") },
            text = { Text("Choose what you want to do with this transaction.") },
            confirmButton = {
                TextButton(onClick = {
                    showEditDialog = selectedTransaction
                    showActionMenu = false
                }) {
                    Text("EDIT", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = selectedTransaction
                    showActionMenu = false
                }) {
                    Text("DELETE", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    showEditDialog?.let { transaction ->
        EntryDialog(
            type = transaction.type,
            bankAccounts = bankAccounts,
            initialAmount = transaction.amount.toString(),
            initialNote = transaction.note,
            initialMethod = transaction.method,
            initialAccountId = transaction.accountId,
            onDismiss = { showEditDialog = null },
            onSave = { amount: Double, note: String, method: PaymentMethod, accountId: String?, customDateTime: Calendar? ->
                val updated = transaction.copy(
                    amount = amount,
                    note = note,
                    method = method,
                    accountId = accountId,
                    timestamp = customDateTime?.let { 
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(it.time) 
                    } ?: transaction.timestamp
                )
                viewModel.updateTransaction(updated)
                showEditDialog = null
            }
        )
    }

    showDeleteConfirmation?.let { transaction ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = null },
            title = { Text("Delete Entry?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete this entry? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTransaction(transaction.id)
                        showDeleteConfirmation = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("DELETE")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = null }) {
                    Text("CANCEL")
                }
            }
        )
    }
}

fun isToday(cal: Calendar): Boolean {
    val now = Calendar.getInstance()
    return now[Calendar.YEAR] == cal[Calendar.YEAR] &&
            now[Calendar.DAY_OF_YEAR] == cal[Calendar.DAY_OF_YEAR]
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionItem(
    transaction: Transaction,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {}, // Required for combinedClickable
                onLongClick = onLongClick
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = transaction.note.ifEmpty { transaction.type.name },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = transaction.method.name,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = transaction.timestamp,
                fontSize = 14.sp,
                color = Color.Gray
            )
        }
        Text(
            text = "${if (transaction.type == TransactionType.INCOME) "+" else "-"} ₹${"%.2f".format(transaction.amount)}",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (transaction.type == TransactionType.INCOME) Color(0xFF2E7D32) else Color(0xFFC62828)
        )
    }
}
