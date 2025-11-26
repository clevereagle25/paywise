package com.example.spendtracker.ui.transaction

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.ui.theme.BackgroundDark
import com.example.spendtracker.ui.theme.PrimaryGreen
import com.example.spendtracker.ui.theme.SurfaceDark
import com.example.spendtracker.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitHistoryScreen(
    viewModel: VisitHistoryViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToTransaction: (Long) -> Unit
) {
    val transactions by viewModel.transactions.collectAsState()
    val visitCount by viewModel.visitCount.collectAsState()
    val totalAmount by viewModel.totalAmount.collectAsState()
    val screenTitle by viewModel.screenTitle.collectAsState()
    val counterpartyName = viewModel.getCounterpartyName()

    Scaffold(
        containerColor = BackgroundDark,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = screenTitle,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (visitCount > 0) {
                            Text(
                                text = "$visitCount ${if (visitCount == 1) "visit" else "visits"}",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundDark
                )
            )
        }
    ) { padding ->
        if (transactions.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No history available",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    if (counterpartyName.isBlank() || counterpartyName == "Unknown") {
                        Text(
                            text = "Counterparty information is missing",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Summary Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Amount",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "₹${totalAmount.toInt()}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (viewModel.type == TransactionType.DEBIT)
                                    Color(0xFFFF5252) else PrimaryGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = if (viewModel.type == TransactionType.DEBIT)
                                Color(0xFFFF5252).copy(alpha = 0.2f)
                            else PrimaryGreen.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (viewModel.type == TransactionType.DEBIT)
                                    "Expense" else "Income",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = if (viewModel.type == TransactionType.DEBIT)
                                    Color(0xFFFF5252) else PrimaryGreen,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Transaction List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions) { transaction ->
                        TransactionHistoryItem(
                            transaction = transaction,
                            onClick = { onNavigateToTransaction(transaction.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionHistoryItem(
    transaction: Transaction,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = formatTransactionDate(transaction.timestamp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = transaction.accountName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    // Type badge
                    Surface(
                        color = if (transaction.type == TransactionType.DEBIT)
                            Color(0xFFFF5252).copy(alpha = 0.2f)
                        else PrimaryGreen.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (transaction.type == TransactionType.DEBIT)
                                "Expense" else "Income",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = if (transaction.type == TransactionType.DEBIT)
                                Color(0xFFFF5252) else PrimaryGreen,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Text(
                text = "₹${transaction.amount.toInt()}",
                style = MaterialTheme.typography.titleMedium,
                color = if (transaction.type == TransactionType.DEBIT)
                    Color(0xFFFF5252) else PrimaryGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatTransactionDate(timestamp: Date): String {
    val now = Calendar.getInstance()
    val txTime = Calendar.getInstance().apply { time = timestamp }
    
    return when {
        isSameDay(now, txTime) -> {
            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            "Today, ${timeFormat.format(timestamp)}"
        }
        isYesterday(now, txTime) -> {
            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            "Yesterday, ${timeFormat.format(timestamp)}"
        }
        isWithinWeek(now, txTime) -> {
            SimpleDateFormat("EEEE, h:mm a", Locale.getDefault()).format(timestamp)
        }
        else -> {
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(timestamp)
        }
    }
}

private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
           cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

private fun isYesterday(now: Calendar, date: Calendar): Boolean {
    val yesterday = Calendar.getInstance().apply {
        time = now.time
        add(Calendar.DAY_OF_YEAR, -1)
    }
    return isSameDay(yesterday, date)
}

private fun isWithinWeek(now: Calendar, date: Calendar): Boolean {
    val weekAgo = Calendar.getInstance().apply {
        time = now.time
        add(Calendar.DAY_OF_YEAR, -7)
    }
    return date.after(weekAgo) && date.before(now)
}
