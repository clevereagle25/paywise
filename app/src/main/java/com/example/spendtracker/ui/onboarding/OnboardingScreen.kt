package com.example.spendtracker.ui.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.spendtracker.ui.theme.BackgroundDark
import com.example.spendtracker.ui.theme.PrimaryGreen
import com.example.spendtracker.ui.theme.SurfaceDark
import com.example.spendtracker.ui.theme.TextSecondary
import com.example.spendtracker.util.PermissionManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel(),
    onComplete: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    
    // Name input state
    var userName by remember { mutableStateOf("") }
    
    // Track permission states
    var hasSmsPermissions by remember { mutableStateOf(PermissionManager.hasSmsPermissions(context)) }
    var hasNotificationPermission by remember { mutableStateOf(PermissionManager.hasNotificationPermission(context)) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // Update permission state
        hasSmsPermissions = PermissionManager.hasSmsPermissions(context)
        // If permissions granted, can proceed
        if (hasSmsPermissions) {
            scope.launch {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        // Continue regardless (notification is optional)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    0 -> NameInputPage(
                        userName = userName,
                        onNameChange = { userName = it },
                        onContinue = {
                            if (userName.trim().isNotBlank()) {
                                viewModel.saveName(userName) {
                                    scope.launch {
                                        pagerState.animateScrollToPage(1)
                                    }
                                }
                            }
                        }
                    )
                    1 -> WelcomePage()
                    2 -> SmsSyncExplanationPage()
                    3 -> PermissionsPage(
                        onRequestSmsPermissions = {
                            smsPermissionLauncher.launch(PermissionManager.SMS_PERMISSIONS)
                        },
                        onRequestNotificationPermission = {
                            if (PermissionManager.NOTIFICATION_PERMISSION.isNotEmpty()) {
                                notificationPermissionLauncher.launch(
                                    PermissionManager.NOTIFICATION_PERMISSION[0]
                                )
                            }
                        },
                        onRequestBatteryOptimization = {
                            PermissionManager.requestBatteryOptimizationDisable(context)
                        },
                        onPermissionsUpdated = {
                            // Refresh permission states when user returns from settings
                            hasSmsPermissions = PermissionManager.hasSmsPermissions(context)
                            hasNotificationPermission = PermissionManager.hasNotificationPermission(context)
                        }
                    )
                }
            }

            // Page Indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(3) { index ->
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .size(if (pagerState.currentPage == index) 12.dp else 8.dp)
                            .background(
                                if (pagerState.currentPage == index) PrimaryGreen else TextSecondary,
                                CircleShape
                            )
                    )
                }
            }

            // Navigation Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (pagerState.currentPage > 0) {
                    TextButton(onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }) {
                        Text("Back", color = TextSecondary)
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                // Enable "Get Started" only if SMS permissions are granted on final page OR if user chooses to skip
                val isLastPage = pagerState.currentPage == 3
                // On last page (Permissions), we allow proceed if permissions granted OR if we add a skip button
                // For now, let's make the main button "Get Started" if granted, or "Skip & Get Started" if not
                
                val buttonText = if (isLastPage) {
                    if (hasSmsPermissions) "Get Started" else "Skip & Get Started"
                } else "Next"

                Button(
                    onClick = {
                        if (isLastPage) {
                            // Complete onboarding
                            scope.launch {
                                viewModel.completeOnboarding()
                                onComplete()
                            }
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(), // Make button full width for better touch target
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryGreen,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = buttonText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            // Show hint on last page if permissions not granted
            if (pagerState.currentPage == 3 && !hasSmsPermissions) {
                Text(
                    text = "Note: Without SMS permission, you'll need to add transactions manually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}


@Composable
fun NameInputPage(
    userName: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = PrimaryGreen,
            modifier = Modifier.size(100.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "What should we call you?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "We'll use this to personalize your experience",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(48.dp))
        OutlinedTextField(
            value = userName,
            onValueChange = onNameChange,
            label = { Text("Your name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryGreen,
                unfocusedBorderColor = TextSecondary,
                focusedLabelColor = PrimaryGreen,
                unfocusedLabelColor = TextSecondary,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onContinue,
            enabled = userName.trim().isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryGreen,
                disabledContainerColor = PrimaryGreen.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Continue",
                modifier = Modifier.padding(vertical = 8.dp),
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun WelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.AccountBalanceWallet,
            contentDescription = null,
            tint = PrimaryGreen,
            modifier = Modifier.size(120.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Welcome to\nSpend Tracker",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Track your expenses automatically from bank SMS",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SmsSyncExplanationPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Security,
            contentDescription = null,
            tint = PrimaryGreen,
            modifier = Modifier.size(120.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Your Privacy Matters",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "We read only bank SMS locally on your device.\n\nNothing is uploaded to any server.\n\nYour data stays with you.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 28.sp
        )
    }
}

@Composable
fun PermissionsPage(
    onRequestSmsPermissions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onPermissionsUpdated: () -> Unit = {}
) {
    val context = LocalContext.current
    
    // Refresh permission states when page is visible
    LaunchedEffect(Unit) {
        onPermissionsUpdated()
    }
    
    val hasSms = PermissionManager.hasSmsPermissions(context)
    val hasNotification = PermissionManager.hasNotificationPermission(context)
    val hasBattery = PermissionManager.isBatteryOptimizationDisabled(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Permissions Required",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        PermissionItem(
            icon = Icons.Default.Sms,
            title = "SMS Access",
            description = "To read bank transaction SMS",
            isGranted = hasSms,
            onRequest = onRequestSmsPermissions
        )
        Spacer(modifier = Modifier.height(16.dp))

        PermissionItem(
            icon = Icons.Default.Notifications,
            title = "Notifications",
            description = "To notify you about new transactions",
            isGranted = hasNotification,
            onRequest = onRequestNotificationPermission,
            isOptional = true
        )
        Spacer(modifier = Modifier.height(16.dp))

        PermissionItem(
            icon = Icons.Default.BatteryChargingFull,
            title = "Battery Optimization",
            description = "To ensure SMS are detected in background",
            isGranted = hasBattery,
            onRequest = onRequestBatteryOptimization,
            isOptional = true
        )
    }
}

@Composable
fun PermissionItem(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    onRequest: () -> Unit,
    isOptional: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isGranted) PrimaryGreen else TextSecondary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (isOptional) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Optional",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (!isGranted) {
                TextButton(onClick = onRequest) {
                    Text("Grant", color = PrimaryGreen)
                }
            } else {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Granted",
                    tint = PrimaryGreen
                )
            }
        }
    }
}
