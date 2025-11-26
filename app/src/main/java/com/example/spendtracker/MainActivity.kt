package com.example.spendtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.spendtracker.ui.AppNavHost
import com.example.spendtracker.ui.components.BottomNavigationBar
import com.example.spendtracker.ui.theme.SpendTrackerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var preferencesRepository: com.example.spendtracker.data.preferences.PreferencesRepository

    @Inject
    lateinit var smsBackfillUseCase: com.example.spendtracker.domain.usecase.SmsBackfillUseCase
    
    private val smsPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readSmsGranted = permissions[android.Manifest.permission.READ_SMS] ?: false
        val receiveSmsGranted = permissions[android.Manifest.permission.RECEIVE_SMS] ?: false
        
        if (readSmsGranted && receiveSmsGranted) {
            lifecycleScope.launch {
                smsBackfillUseCase()
            }
        } else {
            // Show a dialog or toast explaining why permissions are needed
            android.widget.Toast.makeText(
                this,
                "SMS permissions are required to auto-track transactions",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            SpendTrackerTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                
                // Check onboarding status
                val hasSeenOnboarding by preferencesRepository.hasSeenOnboarding.collectAsState(initial = false)
                val startDestination = if (hasSeenOnboarding) "home" else "onboarding"

                Scaffold(
                    bottomBar = {
                        // Show bottom navigation on main screens
                        if (currentRoute in listOf("home", "groups", "networth")) {
                            BottomNavigationBar(
                                currentRoute = currentRoute,
                                onNavigate = { route ->
                                    navController.navigate(route) {
                                        // Pop up to the start destination of the graph to
                                        // avoid building up a large stack of destinations
                                        // on the back stack as users select items
                                        popUpTo(navController.graph.startDestinationId) {
                                            saveState = true
                                        }
                                        // Avoid multiple copies of the same destination when
                                        // reselecting the same item
                                        launchSingleTop = true
                                        // Restore state when reselecting a previously selected item
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                ) { padding ->
                    AppNavHost(
                        navController = navController,
                        modifier = Modifier.padding(padding),
                        startDestination = startDestination
                    )
                }
            }
        }
    }
    
    private fun requestSmsPermissions() {
        val permissions = arrayOf(
            android.Manifest.permission.READ_SMS,
            android.Manifest.permission.RECEIVE_SMS
        )
        
        val hasPermissions = permissions.all {
            androidx.core.content.ContextCompat.checkSelfPermission(this, it) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        
        if (!hasPermissions) {
            smsPermissionLauncher.launch(permissions)
        }
    }
}
