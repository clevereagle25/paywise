package com.example.spendtracker.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.spendtracker.domain.model.Transaction
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.ui.theme.BackgroundDark
import com.example.spendtracker.ui.theme.PrimaryGreen
import com.example.spendtracker.ui.theme.SurfaceDark
import com.example.spendtracker.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    viewModel: TransactionDetailViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToVisitHistory: (String, TransactionType) -> Unit = { _, _ -> }
) {
    val transaction by viewModel.transaction.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val visitLabel by viewModel.visitLabel.collectAsState()
    val visitCount by viewModel.visitCount.collectAsState()
    val previousTransactions by viewModel.previousTransactions.collectAsState()
    val account by viewModel.account.collectAsState()
    val accountDisplayName by viewModel.accountDisplayName.collectAsState()
    val direction by viewModel.direction.collectAsState()
    
    var noteText by remember { mutableStateOf("") }
    var showTagDialog by remember { mutableStateOf(false) }
    var showVisitHistory by remember { mutableStateOf(false) }

    LaunchedEffect(transaction) {
        noteText = transaction?.note ?: ""
    }

    Scaffold(
        containerColor = BackgroundDark,
        topBar = {
            TopAppBar(
                title = { Text("Transaction Details", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundDark)
            )
        }
    ) { padding ->
        if (transaction == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryGreen)
            }
        } else {
            val tx = transaction!!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Hero Card
                HeroCard(
                    transaction = tx,
                    visitLabel = visitLabel,
                    visitCount = visitCount,
                    onClickCounterparty = {
                        if (visitCount > 0) {
                            onNavigateToVisitHistory(tx.counterpartyName, tx.type)
                        }
                    },
                    onClickVisit = { showVisitHistory = true }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Account Card
                AccountCard(
                    transaction = tx,
                    account = account,
                    accountDisplayName = accountDisplayName,
                    direction = direction,
                    onDirectionChange = { newType ->
                        viewModel.updateDirection(newType)
                    }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Notes Card
                NotesCard(
                    noteText = noteText,
                    onNoteChange = { 
                        noteText = it
                        viewModel.updateNote(it)
                    }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Split & Attach Row
                SplitAttachRow(transaction = tx)
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Tags Card
                TagsCard(
                    tags = tags,
                    onAddTag = { showTagDialog = true },
                    onRemoveTag = { viewModel.removeTag(it) },
                    onToggleTag = { tag, isSelected ->
                        if (isSelected) {
                            viewModel.removeTag(tag)
                        } else {
                            viewModel.addTag(tag)
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Other Info Card (SMS)
                if (tx.originalSmsBody != null) {
                    OtherInfoCard(transaction = tx)
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
        
        // Visit History Bottom Sheet
        if (showVisitHistory && previousTransactions.isNotEmpty()) {
            ModalBottomSheet(
                onDismissRequest = { showVisitHistory = false },
                containerColor = SurfaceDark
            ) {
                VisitHistorySheet(
                    transactions = previousTransactions,
                    onDismiss = { showVisitHistory = false }
                )
            }
        }
        
        // Tag Dialog
        if (showTagDialog) {
            TagPickerBottomSheet(
                selectedTags = tags,
                onDismiss = { showTagDialog = false },
                onToggleTag = { tag ->
                    if (tags.contains(tag)) {
                        viewModel.removeTag(tag)
                    } else {
                        viewModel.addTag(tag)
                    }
                },
                onCreateTag = { tag ->
                    viewModel.addTag(tag)
                }
            )
        }
    }
}

@Composable
private fun HeroCard(
    transaction: Transaction,
    visitLabel: String,
    visitCount: Int,
    onClickCounterparty: () -> Unit,
    onClickVisit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = SurfaceDark
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2C2C2E),
                            SurfaceDark
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Row: Counterparty name and Visit badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Counterparty name (clickable, underlined)
                    val displayName = if (transaction.counterpartyName == "Unknown") 
                        "Bank Transaction" else transaction.counterpartyName
                        
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryGreen,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (visitCount > 0) TextDecoration.Underline else null,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = visitCount > 0) { onClickCounterparty() }
                    )
                    
                    // Visit badge
                    if (visitLabel.isNotEmpty()) {
                        AssistChip(
                            onClick = onClickVisit,
                            label = { Text(visitLabel) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color(0xFF2C2C2E),
                                labelColor = PrimaryGreen
                            )
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Amount with direction arrow
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (transaction.type == TransactionType.CREDIT) 
                            Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = if (transaction.type == TransactionType.CREDIT) 
                            PrimaryGreen else Color(0xFFFF5252),
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "₹${transaction.amount.toInt()}",
                        style = MaterialTheme.typography.displayMedium,
                        color = if (transaction.type == TransactionType.DEBIT) 
                            Color(0xFFFF5252) else PrimaryGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Category chip
                AssistChip(
                    onClick = { },
                    label = { Text("Uncategorized") },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = Color(0xFF2C2C2E),
                        labelColor = TextSecondary
                    )
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Date and time
                Text(
                    text = formatDateTime(transaction.timestamp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun AccountCard(
    transaction: Transaction,
    account: com.example.spendtracker.data.local.entity.AccountEntity?,
    accountDisplayName: String,
    direction: String,
    onDirectionChange: (TransactionType) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    getBankIcon(transaction.bankCodeOrShortName),
                    contentDescription = null,
                    tint = PrimaryGreen,
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = accountDisplayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                    transaction.accountLast4.takeIf { it.isNotBlank() }?.let { last4 ->
                        Text(
                            text = "•••• $last4",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            
            // Direction toggle - segmented control
            Row(
                modifier = Modifier
                    .background(Color(0xFF1C1C1E), RoundedCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    TransactionType.DEBIT to "Expense",
                    TransactionType.CREDIT to "Income",
                    TransactionType.TRANSFER to "Transfer"
                ).forEach { (type, label) ->
                    val isSelected = transaction.type == type
                    Surface(
                        modifier = Modifier.clickable { onDirectionChange(type) },
                        color = if (isSelected) {
                            when (type) {
                                TransactionType.DEBIT -> Color(0xFFFF5252).copy(alpha = 0.3f)
                                TransactionType.CREDIT -> PrimaryGreen.copy(alpha = 0.3f)
                                else -> Color(0xFF2C2C2E)
                            }
                        } else Color.Transparent,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = if (isSelected) {
                                when (type) {
                                    TransactionType.DEBIT -> Color(0xFFFF5252)
                                    TransactionType.CREDIT -> PrimaryGreen
                                    else -> Color.White
                                }
                            } else TextSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesCard(
    noteText: String,
    onNoteChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Notes",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = noteText,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Tap to add a note...", color = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = Color(0xFF2C2C2E)
                ),
                minLines = 2
            )
        }
    }
}

@Composable
private fun SplitAttachRow(transaction: Transaction) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Split Card
        Card(
            modifier = Modifier.weight(1f).clickable { /* TODO: Split */ },
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        tint = if (transaction.type == TransactionType.CREDIT) 
                            TextSecondary else PrimaryGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Split",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                
                if (transaction.type == TransactionType.CREDIT) {
                    Text(
                        text = "Split not available for credit transactions",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                } else {
                    // Avatar placeholders
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-8).dp)
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(Color(0xFF2C2C2E), CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Split expense with friends or family",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }
        
        // Attach Card
        Card(
            modifier = Modifier.weight(1f).clickable { /* TODO: Attach */ },
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Receipt,
                        contentDescription = null,
                        tint = PrimaryGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Attach",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Add a photo of a receipt/warranty",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TagsCard(
    tags: List<String>,
    onAddTag: () -> Unit,
    onRemoveTag: (String) -> Unit,
    onToggleTag: (String, Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tags",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onAddTag) {
                    Icon(Icons.Default.Add, contentDescription = "Add tag", tint = PrimaryGreen)
                }
            }
            
            // Show selected tags only
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.forEach { tag ->
                        FilterChip(
                            selected = true,
                            onClick = { onRemoveTag(tag) },
                            label = { Text(tag, fontSize = 12.sp) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryGreen,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TagPickerBottomSheet(
    selectedTags: List<String>,
    onDismiss: () -> Unit,
    onToggleTag: (String) -> Unit,
    onCreateTag: (String) -> Unit
) {
    var newTagText by remember { mutableStateOf("") }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BackgroundDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Select Tags",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Suggested tags section
            Text(
                text = "Suggested",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val suggestedTags = listOf(
                    "#online", "#upi", "#food", "#entertainment", 
                    "#bills", "#travel", "#friends", "#shopping",
                    "#groceries", "#health", "#education"
                )
                suggestedTags.forEach { tag ->
                    val isSelected = selectedTags.contains(tag)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleTag(tag) },
                        label = { Text(tag, fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryGreen,
                            selectedLabelColor = Color.Black,
                            containerColor = Color(0xFF2C2C2E),
                            labelColor = Color.White
                        )
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Create custom tag section
            Text(
                text = "Create Custom Tag",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newTagText,
                    onValueChange = { newTagText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Enter tag name", color = TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        unfocusedBorderColor = Color(0xFF2C2C2E),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (newTagText.isNotBlank()) {
                            val tag = if (newTagText.startsWith("#")) newTagText else "#$newTagText"
                            onCreateTag(tag)
                            newTagText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Add", color = Color.Black)
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun OtherInfoCard(transaction: Transaction) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Other info",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            // Reference ID
            transaction.referenceId?.let { refId ->
                val refLabel = if (transaction.channel == "UPI" || 
                    refId.length >= 12 && refId.all { it.isDigit() }) "UPI Ref No" else "Ref No"
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = refLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = refId,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            
            // SMS Section
            Text(
                text = "SMS",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            Surface(
                color = Color(0xFF1C1C1E),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = transaction.originalSmsBody ?: "",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun VisitHistorySheet(
    transactions: List<Transaction>,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = "Previous Transactions",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        transactions.forEach { tx ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = BackgroundDark),
                shape = RoundedCornerShape(12.dp)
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
                            text = formatDateTime(tx.timestamp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        Text(
                            text = tx.accountName,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "₹${tx.amount.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (tx.type == TransactionType.DEBIT) 
                            Color(0xFFFF5252) else PrimaryGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun TagPickerDialog(
    onDismiss: () -> Unit,
    onAddTag: (String) -> Unit
) {
    var tagInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Tag", color = Color.White) },
        text = {
            OutlinedTextField(
                value = tagInput,
                onValueChange = { tagInput = it },
                placeholder = { Text("Enter tag name (e.g., #food)") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = Color(0xFF2C2C2E)
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (tagInput.isNotBlank()) {
                        val tag = if (tagInput.startsWith("#")) tagInput else "#$tagInput"
                        onAddTag(tag.trim())
                    }
                }
            ) {
                Text("Add", color = PrimaryGreen)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}

// Helper Functions

private fun formatDateTime(timestamp: Date): String {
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
        else -> {
            SimpleDateFormat("MMM dd, h:mm a", Locale.getDefault()).format(timestamp)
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

private fun getBankIcon(bankCode: String?): ImageVector {
    return when (bankCode?.uppercase()) {
        "HDFC", "ICICI", "SBI", "AXIS", "KOTAK" -> Icons.Rounded.AccountBalance
        "PAYTM", "PHONEPE", "GPAY", "AMAZON" -> Icons.Rounded.Wallet
        else -> Icons.Rounded.CreditCard
    }
}
