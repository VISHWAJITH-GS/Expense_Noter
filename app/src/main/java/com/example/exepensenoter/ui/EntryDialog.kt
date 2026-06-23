package com.example.exepensenoter.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Schedule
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
import com.example.exepensenoter.model.PaymentMethod
import com.example.exepensenoter.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun EntryDialog(
    type: TransactionType,
    bankAccounts: List<BankAccount>,
    onDismiss: () -> Unit,
    onSave: (Double, String, PaymentMethod, String?, Calendar?) -> Unit,
    initialAmount: String = "",
    initialNote: String = "",
    initialMethod: PaymentMethod = PaymentMethod.CASH,
    initialAccountId: String? = null,
    initialDateTime: Calendar? = null
) {
    var amount by remember { mutableStateOf(initialAmount) }
    var note by remember { mutableStateOf(initialNote) }
    var method by remember { mutableStateOf(initialMethod) }
    var selectedAccountId by remember { mutableStateOf(initialAccountId) }
    var customDateTime by remember { mutableStateOf(initialDateTime) }
    
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isEditing = initialAmount.isNotEmpty()
    val color = if (type == TransactionType.INCOME) Color(0xFF2E7D32) else Color(0xFFC62828)
    
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Edit ${type.name.lowercase().replaceFirstChar { it.uppercase() }}" else "Add ${type.name.lowercase().replaceFirstChar { it.uppercase() }}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) amount = it },
                    label = { Text("Amount", fontSize = 18.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = LocalTextStyle.current.copy(fontSize = 20.sp)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Name / Note", fontSize = 18.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = LocalTextStyle.current.copy(fontSize = 20.sp)
                )

                // Date/Time Selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AnimatedContent(
                        targetState = customDateTime,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220, delayMillis = 90)) + 
                            slideInVertically(initialOffsetY = { 20 }) togetherWith
                            fadeOut(animationSpec = tween(90))
                        },
                        label = "dateTimeAnimation"
                    ) { dt ->
                        Text(
                            text = if (dt == null) "Today (Current Time)" else sdf.format(dt.time),
                            fontSize = 16.sp,
                            color = if (dt == null) Color.Gray else color
                        )
                    }

                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val iconScale by animateFloatAsState(if (isPressed) 0.8f else 1f, label = "iconScale")

                    IconButton(
                        onClick = {
                            val cal = customDateTime ?: Calendar.getInstance()
                            DatePickerDialog(context, { _, y, m, d ->
                                val timeCal = customDateTime ?: Calendar.getInstance()
                                TimePickerDialog(context, { _, hh, mm ->
                                    val newCal = Calendar.getInstance()
                                    newCal.set(y, m, d, hh, mm)
                                    customDateTime = newCal
                                }, timeCal.get(Calendar.HOUR_OF_DAY), timeCal.get(Calendar.MINUTE), true).show()
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        },
                        interactionSource = interactionSource,
                        modifier = Modifier.graphicsLayer(scaleX = iconScale, scaleY = iconScale)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = "Select Time", tint = color)
                    }
                }
                
                Text("Payment Mode", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMethod.entries.forEach { m ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val chipScale by animateFloatAsState(if (isPressed) 0.95f else 1f, label = "chipScale")

                        FilterChip(
                            selected = method == m,
                            onClick = { 
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                method = m 
                            },
                            label = { Text(if (m == PaymentMethod.BANK) "Bank" else "Cash") },
                            modifier = Modifier.weight(1f).graphicsLayer(scaleX = chipScale, scaleY = chipScale),
                            interactionSource = interactionSource,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.2f),
                                selectedLabelColor = color
                            ),
                            border = if (method == m) FilterChipDefaults.filterChipBorder(enabled = true, selected = true, borderColor = color) else FilterChipDefaults.filterChipBorder(enabled = true, selected = false)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = method == PaymentMethod.BANK,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    var expanded by remember { mutableStateOf(false) }
                    val selectedAccount = bankAccounts.find { it.id == selectedAccountId }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { expanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    selectedAccount?.let { "${it.bankName} (...${it.accountNumber.takeLast(4)})" } ?: "Select Bank Account",
                                    color = if (selectedAccount == null) Color.Gray else MaterialTheme.colorScheme.onSurface
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(
                            expanded = expanded, 
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            bankAccounts.forEach { account ->
                                DropdownMenuItem(
                                    text = { 
                                        Column {
                                            Text(account.bankName, fontWeight = FontWeight.Bold)
                                            Text(account.accountNumber, fontSize = 12.sp, color = Color.Gray)
                                        }
                                    },
                                    onClick = {
                                        selectedAccountId = account.id
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val buttonScale by animateFloatAsState(
                targetValue = if (isPressed) 0.96f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                label = "saveButtonScale"
            )

            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(amt, note, method, selectedAccountId, customDateTime)
                    }
                },
                interactionSource = interactionSource,
                colors = ButtonDefaults.buttonColors(containerColor = color),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .graphicsLayer(scaleX = buttonScale, scaleY = buttonScale)
            ) {
                Text("SAVE", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val cancelButtonScale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "cancelButtonScale")

            TextButton(
                onClick = onDismiss,
                interactionSource = interactionSource,
                modifier = Modifier.graphicsLayer(scaleX = cancelButtonScale, scaleY = cancelButtonScale)
            ) {
                Text("CANCEL", fontSize = 16.sp)
            }
        }
    )
}
