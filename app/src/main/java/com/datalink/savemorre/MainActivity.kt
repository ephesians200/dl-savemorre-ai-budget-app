package com.datalink.savemorre

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.datalink.savemorre.data.PreferencesManager
import com.datalink.savemorre.navigation.SaveMorreNavGraph
import com.datalink.savemorre.ui.theme.AccentGreen
import com.datalink.savemorre.ui.theme.BgCard
import com.datalink.savemorre.ui.theme.SaveMorreTheme
import com.datalink.savemorre.ui.theme.TextPrimary
import com.datalink.savemorre.ui.theme.TextSecondary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SaveMorreTheme {
                val navController = rememberNavController()
                SaveMorreNavGraph(navController = navController)
                NotificationPermissionGate()
            }
        }
    }
}

/**
 * Explains why notifications matter for SaveMorre, then requests the runtime
 * POST_NOTIFICATIONS permission (required on Android 13 / API 33+ only).
 *
 * On Android 12 and below, notifications are granted automatically at install
 * time, so this composable simply does nothing on those OS versions — there's
 * nothing to request.
 *
 * Android does not allow apps to force-grant this permission; if the person
 * declines, a reminder is shown again from Settings rather than repeatedly
 * interrupting them with the system dialog (which Android also blocks after
 * a couple of denials).
 */
@Composable
private fun NotificationPermissionGate() {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()
    var showRationale by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* result is re-read reactively wherever permission state is shown (e.g. Settings) */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val alreadyAsked = PreferencesManager.permissionAsked(context).first()
            val granted = ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted && !alreadyAsked) {
                showRationale = true
            }
        }
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = { /* intentionally no-op: force a deliberate choice below */ },
            containerColor = BgCard,
            title = { Text("Turn on notifications", color = TextPrimary) },
            text = {
                Text(
                    "SaveMorre uses notifications to warn you the moment you're close to or over a " +
                    "budget limit. This is important for staying in control of your spending — " +
                    "please allow notifications so we can keep you informed.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRationale = false
                    scope.launch { PreferencesManager.setPermissionAsked(context, true) }
                    permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }) { Text("Enable Notifications", color = AccentGreen) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRationale = false
                    scope.launch { PreferencesManager.setPermissionAsked(context, true) }
                }) { Text("Not now", color = TextSecondary) }
            }
        )
    }
}
