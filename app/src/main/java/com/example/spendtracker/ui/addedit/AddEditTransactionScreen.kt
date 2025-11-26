package com.example.spendtracker.ui.addedit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.ui.components.SpendTrackerCard
import com.example.spendtracker.ui.theme.PrimaryGreen
import com.example.spendtracker.ui.theme.SurfaceDark
import com.example.spendtracker.ui.theme.TextSecondary
import com.example.spendtracker.ui.transaction.AddTransactionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
    transactionId: Long? = null,  // NAVIGATION: null for new, ID for edit
    onNavigateBack: () -> Unit,
    viewModel: AddTransactionViewModel = hiltViewModel()
) {
    // Load existing transaction if editing
    val existingTransaction by viewModel.transaction.collectAsState()
    
    // Initialize fields from existing transaction or defaults
    var amount by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }  // NEW: Merchant field
    var note by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Food") }
    var selectedType by remember { mutableStateOf(TransactionType.DEBIT) }
    var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var selectedAccount by remember { mutableStateOf("Cash") }  // NEW: Account field
    var tags by remember { mutableStateOf("") }  // NEW: Tags field (comma-separated)
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }
    
    // Load transaction data when editing
    LaunchedEffect(transactionId) {
        if (transactionId != null && transactionId > 0) {
            viewModel.loadTransaction(transactionId)
        }
    }
    
    // Populate fields when transaction is loaded
    LaunchedEffect(existingTransaction) {
        existingTransaction?.let { transaction ->
            amount = transaction.amount.toString()
            merchant = transaction.merchant
            note = transaction.note ?: ""
            selectedType = transaction.type
            selectedDate = transaction.timestamp.time
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedDate = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
                    showDatePicker = false
                }) {
                    Text("OK", color = PrimaryGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = PrimaryGreen)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                // Show "Edit" or "Add" based on mode
                title = { Text(if (transactionId != null) "Edit Transaction" else "Add Transaction", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val amountValue = amount.toDoubleOrNull()
                        if (amountValue != null && amountValue > 0 && merchant.isNotBlank()) {
                            // For now, using null for categoryId and accountId
                            // In a full implementation, you'd map selectedCategory/selectedAccount to IDs
                            if (transactionId != null && transactionId > 0) {
                                // UPDATE existing transaction
                                viewModel.updateTransaction(
                                    transactionId = transactionId,
                                    amount = amountValue,
                                    merchant = merchant,
                                    type = selectedType,
                                    categoryId = null,  // TODO: Map selectedCategory to ID
                                    accountId = null,   // TODO: Map selectedAccount to ID
                                    note = note,
                                    date = selectedDate
                                )
                            } else {
                                // ADD new transaction
                                viewModel.addTransaction(
                                    amount = amountValue,
                                    merchant = merchant,
                                    type = selectedType,
                                    categoryId = null,  // TODO: Map selectedCategory to ID
                                    accountId = null,   // TODO: Map selectedAccount to ID
                                    note = note,
                                    date = selectedDate
                                )
                            }
                            onNavigateBack()
                        } else {
                            amountError = true
                        }
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "Save", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryGreen)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            // Amount Input
            SpendTrackerCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Amount", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("₹", style = MaterialTheme.typography.displayMedium, color = Color.Gray)
                        Spacer(modifier = Modifier.width(8.dp))
                        TextField(
                            value = amount,
                            onValueChange = { amount = it },
                            textStyle = MaterialTheme.typography.displayMedium,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = { Text("0", style = MaterialTheme.typography.displayMedium, color = Color.LightGray) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Merchant Input (NEW)
            SpendTrackerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Merchant/Description", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = merchant,
                        onValueChange = { merchant = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("e.g., Amazon, Starbucks, Salary") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                }
            }



            Spacer(modifier = Modifier.height(24.dp))

            // Date Picker
            SpendTrackerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = "Date", tint = PrimaryGreen)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("Date", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Text(
                            text = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(selectedDate)),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Category Grid
            Text("Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            val categories = listOf(
                CategoryItem("Food", Icons.Default.ShoppingCart, PrimaryGreen),
                CategoryItem("Shopping", Icons.Default.ShoppingCart, TextSecondary),
                CategoryItem("Travel", Icons.Default.Star, Color(0xFFFF9500)), // Orange
                CategoryItem("Bills", Icons.Default.List, Color(0xFFFF3B30)), // Red
                CategoryItem("Health", Icons.Default.Favorite, Color(0xFFFF2D55)), // Pink
                CategoryItem("Other", Icons.Default.MoreVert, Color.Gray)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(categories) { category ->
                    CategoryIcon(
                        item = category,
                        isSelected = selectedCategory == category.name,
                        onClick = { selectedCategory = category.name }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Account Selection
            SpendTrackerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Account", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Cash", "Bank", "Credit Card").forEach { account ->
                            FilterChip(
                                selected = selectedAccount == account,
                                onClick = { selectedAccount = account },
                                label = { Text(account) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tags Input
            SpendTrackerCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Tags (comma-separated)", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = tags,
                        onValueChange = { tags = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("e.g., groceries, monthly, essential") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Note Input
            SpendTrackerCard(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Note") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Type Selection (Simple Row for MVP)
            SpendTrackerCard(modifier = Modifier.fillMaxWidth()) {
                 Row(
                     modifier = Modifier
                         .fillMaxWidth()
                         .padding(16.dp),
                     horizontalArrangement = Arrangement.SpaceBetween,
                     verticalAlignment = Alignment.CenterVertically
                 ) {
                     Text("Type", style = MaterialTheme.typography.bodyLarge)
                     Row {
                         FilterChip(
                             selected = selectedType == TransactionType.DEBIT,
                             onClick = { selectedType = TransactionType.DEBIT },
                             label = { Text("Expense") }
                         )
                         Spacer(modifier = Modifier.width(8.dp))
                         FilterChip(
                             selected = selectedType == TransactionType.CREDIT,
                             onClick = { selectedType = TransactionType.CREDIT },
                             label = { Text("Income") }
                         )
                     }
                 }
            }
        }
    }
}

data class CategoryItem(val name: String, val icon: ImageVector, val color: Color)

@Composable
fun CategoryIcon(
    item: CategoryItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(
                    color = if (isSelected) item.color else item.color.copy(alpha = 0.1f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.name,
                tint = if (isSelected) Color.White else item.color
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) Color.Black else Color.Gray
        )
    }
}
