package com.example.spendtracker.ui.networth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.spendtracker.data.local.entity.NetworthAssetEntity
import com.example.spendtracker.data.local.entity.NetworthLiabilityEntity
import com.example.spendtracker.ui.theme.BackgroundDark
import com.example.spendtracker.ui.theme.PrimaryGreen
import com.example.spendtracker.ui.theme.SurfaceDark
import com.example.spendtracker.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworthScreen(
    viewModel: NetworthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddAssetSheet by remember { mutableStateOf(false) }
    var showAddLiabilitySheet by remember { mutableStateOf(false) }
    var editingAsset by remember { mutableStateOf<NetworthAssetEntity?>(null) }
    var editingLiability by remember { mutableStateOf<NetworthLiabilityEntity?>(null) }
    var areAmountsVisible by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Networth", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundDark,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = BackgroundDark
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary Card
            item {
                NetworthSummaryCard(
                    uiState = uiState,
                    isVisible = areAmountsVisible,
                    onToggleVisibility = { areAmountsVisible = !areAmountsVisible }
                )
            }

            // Projected Networth Chart
            item {
                ProjectedNetworthChart(uiState.projectedSeries)
            }

            // Assets Section
            item {
                SectionHeader("Assets", "Add") {
                    editingAsset = null
                    showAddAssetSheet = true
                }
            }
            if (uiState.assets.isEmpty()) {
                item { EmptyState("No assets added yet") }
            } else {
                items(uiState.assets) { asset ->
                    AssetItem(asset, areAmountsVisible) {
                        editingAsset = asset
                        showAddAssetSheet = true
                    }
                }
            }

            // Liabilities Section
            item {
                SectionHeader("Liabilities", "Add") {
                    editingLiability = null
                    showAddLiabilitySheet = true
                }
            }
            if (uiState.liabilities.isEmpty()) {
                item { EmptyState("No liabilities added yet") }
            } else {
                items(uiState.liabilities) { liability ->
                    LiabilityItem(liability, areAmountsVisible) {
                        editingLiability = liability
                        showAddLiabilitySheet = true
                    }
                }
            }
            
            item { Spacer(modifier = Modifier.height(80.dp)) } // Bottom padding
        }
    }

    if (showAddAssetSheet) {
        AddEditAssetSheet(
            asset = editingAsset,
            onDismiss = { showAddAssetSheet = false },
            onSave = { name, category, value ->
                viewModel.saveAsset(name, category, value, editingAsset?.id ?: 0)
                showAddAssetSheet = false
            },
            onDelete = {
                if (editingAsset != null) {
                    viewModel.deleteAsset(editingAsset!!)
                    showAddAssetSheet = false
                }
            }
        )
    }

    if (showAddLiabilitySheet) {
        AddEditLiabilitySheet(
            liability = editingLiability,
            onDismiss = { showAddLiabilitySheet = false },
            onSave = { name, category, value ->
                viewModel.saveLiability(name, category, value, editingLiability?.id ?: 0)
                showAddLiabilitySheet = false
            },
            onDelete = {
                if (editingLiability != null) {
                    viewModel.deleteLiability(editingLiability!!)
                    showAddLiabilitySheet = false
                }
            }
        )
    }
}

@Composable
fun NetworthSummaryCard(
    uiState: NetworthUiState,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My Networth",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary
                )
                IconButton(onClick = onToggleVisibility) {
                    Icon(
                        imageVector = if (isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle Visibility",
                        tint = TextSecondary
                    )
                }
            }
            
            Text(
                text = if (isVisible) formatCurrency(uiState.networth) else "••••••",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Assets", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(
                        text = if (isVisible) formatCurrency(uiState.totalAssets) else "••••••",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryGreen
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Liabilities", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(
                        text = if (isVisible) formatCurrency(uiState.totalLiabilities) else "••••••",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF5252)
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectedNetworthChart(series: List<Pair<String, Long>>) {
    if (series.isEmpty()) return
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Projected Networth",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            val lastPoint = series.last()
            Text(
                text = "By ${lastPoint.first}: ${formatCurrency(lastPoint.second)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Simple Line Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxVal = series.maxOf { it.second }.toFloat()
                    val minVal = series.minOf { it.second }.toFloat()
                    val range = if (maxVal - minVal == 0f) 1f else maxVal - minVal
                    
                    val path = Path()
                    val widthPerPoint = size.width / (series.size - 1)
                    
                    series.forEachIndexed { index, point ->
                        val x = index * widthPerPoint
                        val y = size.height - ((point.second - minVal) / range * size.height)
                        
                        if (index == 0) {
                            path.moveTo(x, y)
                        } else {
                            path.lineTo(x, y)
                        }
                        
                        // Draw point
                        drawCircle(
                            color = PrimaryGreen,
                            radius = 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                    
                    drawPath(
                        path = path,
                        color = PrimaryGreen,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, actionText: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        TextButton(onClick = onAction) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(actionText)
        }
    }
}

@Composable
fun AssetItem(asset: NetworthAssetEntity, isVisible: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(asset.name, style = MaterialTheme.typography.bodyLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(asset.category, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text(
                text = if (isVisible) formatCurrency(asset.currentValue) else "••••••",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = PrimaryGreen
            )
        }
    }
}

@Composable
fun LiabilityItem(liability: NetworthLiabilityEntity, isVisible: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(liability.name, style = MaterialTheme.typography.bodyLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(liability.category, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text(
                text = if (isVisible) formatCurrency(liability.currentValue) else "••••••",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFF5252)
            )
        }
    }
}

@Composable
fun EmptyState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = TextSecondary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAssetSheet(
    asset: NetworthAssetEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(asset?.name ?: "") }
    var category by remember { mutableStateOf(asset?.category ?: "Fixed Deposit") }
    var amount by remember { mutableStateOf(asset?.currentValue?.toString() ?: "") }
    
    val categories = listOf("Fixed Deposit", "Gold", "Debt", "Alternate", "Liquid", "Other")

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SurfaceDark) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (asset == null) "Add Asset" else "Edit Asset",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            // Simple Category Dropdown (using Text Field for simplicity or a row of chips)
            Text("Category", color = TextSecondary, modifier = Modifier.padding(vertical = 8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // For simplicity, just a few chips. In a real app, use a proper dropdown or flow row
                categories.take(3).forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }
             Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.drop(3).forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            OutlinedTextField(
                value = amount,
                onValueChange = { if (it.all { char -> char.isDigit() }) amount = it },
                label = { Text("Value (₹)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Button(
                onClick = {
                    if (name.isNotBlank() && amount.isNotBlank()) {
                        onSave(name, category, amount.toLongOrNull() ?: 0L)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text("Save", color = Color.Black)
            }
            
            if (asset != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete")
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditLiabilitySheet(
    liability: NetworthLiabilityEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(liability?.name ?: "") }
    var category by remember { mutableStateOf(liability?.category ?: "Credit Card") }
    var amount by remember { mutableStateOf(liability?.currentValue?.toString() ?: "") }
    
    val categories = listOf("Credit Card", "Loan", "Other")

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SurfaceDark) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (liability == null) "Add Liability" else "Edit Liability",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            Text("Category", color = TextSecondary, modifier = Modifier.padding(vertical = 8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            OutlinedTextField(
                value = amount,
                onValueChange = { if (it.all { char -> char.isDigit() }) amount = it },
                label = { Text("Value (₹)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Button(
                onClick = {
                    if (name.isNotBlank() && amount.isNotBlank()) {
                        onSave(name, category, amount.toLongOrNull() ?: 0L)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text("Save", color = Color.Black)
            }
            
            if (liability != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete")
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

fun formatCurrency(amount: Long): String {
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    format.maximumFractionDigits = 0
    return format.format(amount)
}
