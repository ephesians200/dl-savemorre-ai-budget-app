package com.datalink.savemorre.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.datalink.savemorre.ui.screens.auth.LoginScreen
import com.datalink.savemorre.ui.screens.auth.SignupScreen
import com.datalink.savemorre.ui.screens.auth.SplashScreen
import com.datalink.savemorre.ui.screens.dashboard.MainScreen

sealed class Screen(val route: String) {
    object Splash   : Screen("splash")
    object Login    : Screen("login")
    object Signup   : Screen("signup")
    object Main     : Screen("main")
}

@Composable
fun SaveMorreNavGraph(navController: NavHostController) {
    NavHost(
        navController    = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToMain  = { navController.navigate(Screen.Main.route)  { popUpTo(0) } },
                onNavigateToLogin = { navController.navigate(Screen.Login.route) { popUpTo(0) } }
            )
        }
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = { navController.navigate(Screen.Main.route) { popUpTo(0) } },
                onNavigateToSignup = { navController.navigate(Screen.Signup.route) }
            )
        }
        composable(Screen.Signup.route) {
            SignupScreen(
                onSignupSuccess   = { navController.navigate(Screen.Main.route) { popUpTo(0) } },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
        composable(Screen.Main.route) {
            MainScreen(
                onLogout = { navController.navigate(Screen.Login.route) { popUpTo(0) } }
            )
        }
    }
}

// ── Bottom nav tabs ───────────────────────────────────────────────────────────
sealed class BottomTab(val route: String, val label: String, val emoji: String) {
    object Dashboard : BottomTab("tab_dashboard", "Dashboard",  "📊")
    object Expenses  : BottomTab("tab_expenses",  "Expenses",   "💸")
    object Savings   : BottomTab("tab_savings",   "Savings",    "🎯")
    object Analytics : BottomTab("tab_analytics", "Analytics",  "📈")
    object AICoach   : BottomTab("tab_ai",        "AI Coach",   "🤖")
    object Settings  : BottomTab("tab_settings",  "Settings",   "⚙️")
}

val bottomTabs = listOf(
    BottomTab.Dashboard,
    BottomTab.Expenses,
    BottomTab.Savings,
    BottomTab.Analytics,
    BottomTab.AICoach,
    BottomTab.Settings,
)
