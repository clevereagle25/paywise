package com.example.spendtracker.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.ui.components.CircularProgress
import com.example.spendtracker.ui.theme.PrimaryGreen
import com.example.spendtracker.ui.theme.SurfaceDark
import com.example.spendtracker.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onTransactionClick: (Long) -> Unit,
    onAddTransactionClick: () -> Unit,
    onProfileClick: () -> Unit,
    onCategoryClick: () -> Unit = {},
    onViewAllTransactions: () -> Unit = {},
    onBudgetClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onTrendsClick: () -> Unit = {}
) {
    // Collect flows from ViewModel
    val recentTransactions by viewModel.recentTransactions.collectAsState()
    val currentMonthExpense by viewModel.currentMonthExpense.collectAsState()
    val currentMonthIncome by viewModel.currentMonthIncome.collectAsState()
    val monthlyBudget by viewModel.monthlyBudget.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val monthlyTags by viewModel.monthlyTags.collectAsState()
    
    val userName by viewModel.userName.collectAsState()
    
    val currentMonthName = viewModel.currentMonthName

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransactionClick,
                containerColor = PrimaryGreen,
                contentColor = Color.Black
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Transaction")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // SMS Permission Warning Banner
            val context = androidx.compose.ui.platform.LocalContext.current
            val hasSmsPermissions = remember { 
                com.example.spendtracker.util.PermissionManager.hasSmsPermissions(context) 
            }
            var showBanner by remember { mutableStateOf(!hasSmsPermissions) }
            
            androidx.compose.runtime.LaunchedEffect(hasSmsPermissions) {
                if (hasSmsPermissions) {
                    viewModel.onSmsPermissionGranted()
                }
            }
            
            if (showBanner && !hasSmsPermissions) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFFF9500).copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFFF9500)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "SMS permission needed for auto-tracking",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFF9500)
                            )
                        }
                        IconButton(onClick = { showBanner = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = Color(0xFFFF9500)
                            )
                        }
                    }
                }
            }
            
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                // Header with Avatar and Search
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Avatar and Greeting
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable(onClick = onProfileClick),
                                color = PrimaryGreen
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (userName.isNotEmpty()) userName.take(1).uppercase() else "U",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.Black
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Hi, ${if (userName.isNotEmpty()) userName else "User"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Welcome back",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        // Search and Notification Icons
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onSearchClick) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = { /* Handle notifications click */ }) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                // Header Card with Circular Progress
                item {
                    HeaderCard(
                        monthName = currentMonthName,
                        expense = currentMonthExpense,
                        income = currentMonthIncome,
                        budget = monthlyBudget,
                        onBudgetClick = onBudgetClick
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Action Buttons Row
                item {
                    ActionButtonsRow(
                        onTrendsClick = onTrendsClick,
                        onCategoriesClick = onCategoryClick
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Recent Transactions Card
                item {
                    RecentTransactionsCard(
                        transactions = recentTransactions,
                        onTransactionClick = onTransactionClick,
                        onViewAllClick = onViewAllTransactions
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Dues & Reminders Card
                item {
                    DuesCard()
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Accounts Card
                item {
                    AccountsCard(accounts = accounts)
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Credit Cards Card
                item {
                    CreditCardsCard()
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Splits Card
                item {
                    SplitsCard()
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Tags Card
                item {
                    TagsCard(tags = monthlyTags)
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

// Header Card with Circular Progress
@Composable
fun HeaderCard(
    monthName: String,
    expense: Double,
    income: Double,
    budget: Double,
    onBudgetClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Spent in $monthName",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        val progress = if (budget > 0) (expense / budget).toFloat().coerceIn(0f, 1f) else 0.7f
        CircularProgress(
            amount = "₹${expense.toInt()}",
            label = "",
            progress = progress,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // Income, Expense, Budget Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(label = "Income", value = "₹${income.toInt()}", icon = null)
            StatItem(label = "Expense", value = "₹${expense.toInt()}", icon = null)
            if (budget > 0) {
                StatItem(label = "Budget", value = "₹${budget.toInt()}", icon = null)
            } else {
                StatItem(
                    label = "Set Budget",
                    value = "",
                    icon = null,
                    isAction = true,
                    onClick = onBudgetClick
                )
            }
        }
    }
}

@Composable
fun StatItem(
    label: String,
    value: String,
    icon: ImageVector?,
    isAction: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (isAction && onClick != null) Modifier.clickable { onClick() } else Modifier
    ) {
        if (isAction) {
            Text(label, color = PrimaryGreen, style = MaterialTheme.typography.bodySmall)
        } else {
            Text(label, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            Text(value, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

// Action Buttons Row
@Composable
fun ActionButtonsRow(
    onTrendsClick: () -> Unit,
    onCategoriesClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        Button(
            onClick = onTrendsClick,
            colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text("Trends", color = PrimaryGreen)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Button(
            onClick = onCategoriesClick,
            colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text("Categories", color = PrimaryGreen)
        }
    }
}

// Recent Transactions Card
@Composable
fun RecentTransactionsCard(
    transactions: List<Transaction>,
    onTransactionClick: (Long) -> Unit,
    onViewAllClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent transactions",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onViewAllClick) {
                Text("View All", color = PrimaryGreen)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        if (transactions.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Receipt,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No transactions yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Add your first transaction or grant SMS permissions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            transactions.forEach { transaction ->
                TransactionItem(transaction, onTransactionClick)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun TransactionItem(transaction: Transaction, onClick: (Long) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark, RoundedCornerShape(16.dp))
            .clickable { onClick(transaction.id) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(Color(0xFF2C2C2E), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (transaction.type == TransactionType.DEBIT) Icons.Rounded.Receipt else Icons.Rounded.CreditCard,
                contentDescription = null,
                tint = if (transaction.type == TransactionType.DEBIT) Color(0xFFFF5252) else PrimaryGreen
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            // Display counterpartyName with fallback to merchant
            val displayName = when {
                transaction.counterpartyName.isNotBlank() && transaction.counterpartyName != "Unknown" -> transaction.counterpartyName
                transaction.merchant.isNotBlank() -> transaction.merchant
                else -> "Transaction"
            }
            
            Text(
                text = displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(transaction.timestamp),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        Text(
            text = "₹${transaction.amount.toInt()}",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

// Dues & Reminders Card (Stub)
@Composable
fun DuesCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "Dues & Reminders",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No upcoming dues",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

// Accounts Card
@Composable
fun AccountsCard(accounts: List<com.example.spendtracker.data.local.entity.AccountEntity>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "Accounts",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        if (accounts.isEmpty()) {
            Text(
                text = "No accounts found",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        } else {
            accounts.forEach { account ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = PrimaryGreen,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        Text(
                            text = "****${account.last4Digits ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "₹${account.balance.toInt()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// Credit Cards Card (Stub)
@Composable
fun CreditCardsCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "Credit Cards",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No credit cards added",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

// Splits Card (Stub)
@Composable
fun SplitsCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Split Expenses",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = { /* TODO: Navigate to splits screen */ },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("New Split", color = Color.Black, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// Tags Card
@Composable
fun TagsCard(tags: List<com.example.spendtracker.data.local.dao.TagWithCount>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "Tags This Month",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        if (tags.isEmpty()) {
            Text(
                text = "No tags used this month",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.take(5).forEach { tagWithCount ->
                    Surface(
                        color = PrimaryGreen.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tagWithCount.tagName,
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryGreen
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${tagWithCount.count}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
