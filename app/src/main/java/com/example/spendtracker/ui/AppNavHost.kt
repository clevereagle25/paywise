package com.example.spendtracker.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.spendtracker.ui.addedit.AddEditTransactionScreen
import com.example.spendtracker.ui.dashboard.DashboardScreen


@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = "dashboard"
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable("onboarding") {
            com.example.spendtracker.ui.onboarding.OnboardingScreen(
                onComplete = {
                    navController.navigate("home") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }
        composable("home") {
            DashboardScreen(
                onTransactionClick = { transactionId ->
                    navController.navigate("transaction_detail/$transactionId")
                },
                onAddTransactionClick = { navController.navigate("add_edit") },
                onProfileClick = { navController.navigate("profile") },
                onCategoryClick = { navController.navigate("categories") },
                onViewAllTransactions = { navController.navigate("transactions") },
                onBudgetClick = { navController.navigate("profile") },
                onSearchClick = { navController.navigate("transactions") },
                onTrendsClick = { navController.navigate("trends") }
            )
        }
        composable("groups") {
            com.example.spendtracker.ui.groups.GroupsScreen()
        }
        composable("networth") {
            com.example.spendtracker.ui.networth.NetworthScreen()
        }
        composable(
            route = "add_edit?transactionId={transactionId}",
            arguments = listOf(
                navArgument("transactionId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getLong("transactionId")
            AddEditTransactionScreen(
                transactionId = if (transactionId == -1L) null else transactionId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("transactions") {
            com.example.spendtracker.ui.transaction.TransactionsScreen(
                onNavigateBack = { navController.popBackStack() },
                onTransactionClick = { transactionId ->
                    navController.navigate("transaction_detail/$transactionId")
                }
            )
        }
        composable("profile") {
            com.example.spendtracker.ui.profile.ProfileScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "transaction_detail/{transactionId}",
            arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getLong("transactionId") ?: 0L
            com.example.spendtracker.ui.transaction.TransactionDetailScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToVisitHistory = { counterparty, type ->
                    navController.navigate("visitHistory/$counterparty/${type.name}")
                }
            )
        }
        composable(
            route = "visitHistory/{counterparty}/{type}",
            arguments = listOf(
                navArgument("counterparty") { type = NavType.StringType },
                navArgument("type") { type = NavType.StringType }
            )
        ) {
            com.example.spendtracker.ui.transaction.VisitHistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToTransaction = { transactionId ->
                    navController.navigate("transaction_detail/$transactionId")
                }
            )
        }
        composable("trends") {
            com.example.spendtracker.ui.trends.TrendsScreen(
                onNavigateBack = { navController.popBackStack() },
                onReviewClick = { bucket ->
                    navController.navigate("transactions")
                }
            )
        }
        composable("categories") {
            com.example.spendtracker.ui.categories.CategoriesScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
