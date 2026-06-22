package com.example.personalexpensetracker.ui.navigation

import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.personalexpensetracker.ui.screens.addtransaction.AddTransactionScreen
import com.example.personalexpensetracker.ui.screens.analytics.AnalyticsScreen
import com.example.personalexpensetracker.ui.screens.dashboard.DashboardScreen
import com.example.personalexpensetracker.ui.screens.history.HistoryScreen
import com.example.personalexpensetracker.ui.screens.settings.SettingsScreen

@Composable
fun AppNavGraph(
    currencySymbol: String = "$"
) {
    val backStack = rememberNavBackStack(DashboardRoute)
    val currentRoute = backStack.lastOrNull()

    fun navigateTo(route: Any) {
        // Remove last if it's the same top-level route to avoid duplicates
        val last = backStack.lastOrNull()
        if (last != null && last::class == route::class) return
        // For top-level nav, clear to root then push
        while (backStack.size > 1) backStack.removeLastOrNull()
        if (backStack.firstOrNull()?.let { it::class } != route::class) {
            backStack.add(route as NavKey)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    val selected = currentRoute?.let { it::class == item.route::class } ?: false
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateTo(item.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { paddingValues ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(paddingValues),
            entryProvider = entryProvider {
                entry<DashboardRoute> {
                    DashboardScreen(
                        onAddTransaction = { navigateTo(AddTransactionRoute) },
                        onViewAllTransactions = { navigateTo(HistoryRoute) },
                        currencySymbol = currencySymbol
                    )
                }
                entry<AddTransactionRoute> {
                    AddTransactionScreen(
                        onTransactionSaved = { navigateTo(DashboardRoute) }
                    )
                }
                entry<EditTransactionRoute> { route ->
                    AddTransactionScreen(
                        transactionId = route.transactionId,
                        onTransactionSaved = { navigateTo(HistoryRoute) }
                    )
                }
                entry<HistoryRoute> {
                    HistoryScreen(
                        currencySymbol = currencySymbol,
                        onEditTransaction = { transactionId ->
                            navigateTo(EditTransactionRoute(transactionId))
                        }
                    )
                }
                entry<AnalyticsRoute> {
                    AnalyticsScreen(currencySymbol = currencySymbol)
                }
                entry<SettingsRoute> {
                    SettingsScreen()
                }
            }
        )
    }
}
