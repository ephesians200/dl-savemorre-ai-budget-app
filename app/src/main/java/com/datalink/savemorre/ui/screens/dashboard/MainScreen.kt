package com.datalink.savemorre.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.datalink.savemorre.navigation.BottomTab
import com.datalink.savemorre.navigation.bottomTabs
import com.datalink.savemorre.ui.theme.*

@Composable
fun MainScreen(onLogout: () -> Unit) {
    val navController = rememberNavController()
    val currentRoute  = navController.currentBackStackEntryAsState().value?.destination?.route

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            Column(modifier = Modifier.background(BgCard)) {
                HorizontalDivider(color = BorderColor, thickness = 1.dp)
                NavigationBar(
                    containerColor = BgCard,
                    tonalElevation = 0.dp,
                    // IMPORTANT: let the bar size itself to its content PLUS the
                    // device's system navigation-bar inset (gesture bar / 3-button
                    // nav). A previously hard-coded `.height(72.dp)` here clipped
                    // that inset padding, which is what made the bar appear to sit
                    // half-hidden behind the on-screen system navigation area on
                    // edge-to-edge devices. Do not force a fixed height back on.
                    windowInsets = NavigationBarDefaults.windowInsets
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick  = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState    = true
                                    }
                                }
                            },
                            icon = {
                                // Slightly smaller than before so all six tabs
                                // (Dashboard, Expenses, Savings, Analytics, AI
                                // Coach, Settings) comfortably fit across the
                                // width of the bar without wrapping or crowding.
                                Text(tab.emoji, fontSize = if (selected) 19.sp else 17.sp)
                            },
                            label = {
                                Text(
                                    tab.label,
                                    fontSize   = 9.sp,
                                    maxLines   = 1,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color      = if (selected) AccentGreen else TextMuted
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor           = AccentGreen.copy(alpha = 0.15f),
                                selectedIconColor        = AccentGreen,
                                unselectedIconColor      = TextMuted,
                                selectedTextColor        = AccentGreen,
                                unselectedTextColor      = TextMuted,
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController    = navController,
            startDestination = BottomTab.Dashboard.route,
            modifier         = Modifier.padding(padding)
        ) {
            composable(BottomTab.Dashboard.route) { DashboardScreen() }
            composable(BottomTab.Expenses.route)  { ExpensesScreen() }
            composable(BottomTab.Savings.route)   { SavingsScreen() }
            composable(BottomTab.Analytics.route) { AnalyticsScreen() }
            composable(BottomTab.AICoach.route)   { AICoachScreen() }
            composable(BottomTab.Settings.route)  { SettingsScreen(onLogout = onLogout) }
        }
    }
}
