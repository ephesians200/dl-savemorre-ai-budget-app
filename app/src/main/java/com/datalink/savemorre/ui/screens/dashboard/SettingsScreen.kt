package com.datalink.savemorre.ui.screens.dashboard

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datalink.savemorre.data.PreferencesManager
import com.datalink.savemorre.data.models.CURRENCIES
import com.datalink.savemorre.data.models.UserProfile
import com.datalink.savemorre.data.repository.SaveMorreRepository
import com.datalink.savemorre.export.ReportExporter
import com.datalink.savemorre.notifications.NotificationHelper
import com.datalink.savemorre.ui.components.*
import com.datalink.savemorre.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onLogout: () -> Unit) {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    var profile        by remember { mutableStateOf<UserProfile?>(null) }
    var fullName        by remember { mutableStateOf("") }
    var currency         by remember { mutableStateOf("GHS") }
    var savingProfile   by remember { mutableStateOf(false) }
    var loading          by remember { mutableStateOf(true) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(NotificationHelper.hasPermission(context)) }

    var exportingCsv  by remember { mutableStateOf(false) }
    var exportingDocx by remember { mutableStateOf(false) }
    var exportingHtml by remember { mutableStateOf(false) }
    var exportError   by remember { mutableStateOf<String?>(null) }

    val notificationsEnabled by PreferencesManager.notificationsEnabled(context).collectAsState(initial = true)
    val budgetAlertsEnabled  by PreferencesManager.budgetAlertsEnabled(context).collectAsState(initial = true)
    val expenseAlertsEnabled by PreferencesManager.expenseAlertsEnabled(context).collectAsState(initial = true)
    val warningThreshold     by PreferencesManager.warningThreshold(context).collectAsState(initial = 80)

    fun reload() { scope.launch {
        loading  = true
        profile  = SaveMorreRepository.getProfile()
        fullName = profile?.fullName ?: ""
        currency = profile?.currency ?: "GHS"
        loading  = false
    }}

    LaunchedEffect(Unit) { reload() }

    // Re-check permission state each time this screen is composed (e.g. after
    // the user comes back from granting it in system settings).
    LaunchedEffect(Unit) { permissionGranted = NotificationHelper.hasPermission(context) }

    Column(
        modifier = Modifier.fillMaxSize().background(BgDark).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Text("Settings", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = TextPrimary)
        Text("Manage your account, notifications & preferences", fontSize = 12.sp, color = TextMuted)
        Spacer(Modifier.height(20.dp))

        if (loading) {
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentGreen, modifier = Modifier.size(28.dp))
            }
        } else {

            // ── Notification permission banner ─────────────────────────────────
            if (!permissionGranted) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("🔔", fontSize = 22.sp)
                        Column(Modifier.weight(1f)) {
                            Text("Notifications are off", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = WarningAmber)
                            Text(
                                "You won't be warned when you're close to or over a budget limit. This is important — please enable notifications for SaveMorre.",
                                fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(top = 2.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    } else {
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                            .setData(android.net.Uri.parse("package:${context.packageName}"))
                                    }
                                    context.startActivity(intent)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.Black)
                            ) { Text("Enable in Settings", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // ── Profile ───────────────────────────────────────────────────────
            SectionHeader(title = "Profile")
            Spacer(Modifier.height(8.dp))
            GlassCard {
                DarkTextField(value = fullName, onValueChange = { fullName = it }, label = "Full name")
                Spacer(Modifier.height(12.dp))
                Text("Currency", fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CURRENCIES.forEach { c ->
                        val sel = currency == c.code
                        FilterChip(
                            selected = sel,
                            onClick  = { currency = c.code },
                            label    = { Text("${c.symbol} ${c.code}", fontSize = 11.sp) },
                            colors   = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentGreen.copy(0.2f), selectedLabelColor = AccentGreen),
                            border   = FilterChipDefaults.filterChipBorder(enabled = true, selected = sel, selectedBorderColor = AccentGreen.copy(0.4f), borderColor = BorderColor)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton("Save Profile", loading = savingProfile, onClick = {
                    scope.launch {
                        savingProfile = true
                        SaveMorreRepository.updateProfile(fullName.trim(), currency)
                        savingProfile = false
                    }
                })
            }

            Spacer(Modifier.height(20.dp))

            // ── Notifications ─────────────────────────────────────────────────
            SectionHeader(title = "Notifications")
            Spacer(Modifier.height(8.dp))
            GlassCard {
                SettingsSwitchRow(
                    title = "Enable notifications",
                    subtitle = "Master switch for all SaveMorre alerts",
                    checked = notificationsEnabled,
                    onCheckedChange = { scope.launch { PreferencesManager.setNotificationsEnabled(context, it) } }
                )
                HorizontalDivider(color = BorderColor.copy(0.5f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))
                SettingsSwitchRow(
                    title = "Budget limit alerts",
                    subtitle = "Warn me when a category or my total budget is close to or over its limit",
                    checked = budgetAlertsEnabled && notificationsEnabled,
                    enabled = notificationsEnabled,
                    onCheckedChange = { scope.launch { PreferencesManager.setBudgetAlertsEnabled(context, it) } }
                )
                HorizontalDivider(color = BorderColor.copy(0.5f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))
                SettingsSwitchRow(
                    title = "Expense confirmations",
                    subtitle = "Notify me every time an expense is logged",
                    checked = expenseAlertsEnabled && notificationsEnabled,
                    enabled = notificationsEnabled,
                    onCheckedChange = { scope.launch { PreferencesManager.setExpenseAlertsEnabled(context, it) } }
                )
                HorizontalDivider(color = BorderColor.copy(0.5f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))
                Text("Warn me at", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text("How full a budget category should be before you get a warning", fontSize = 11.sp, color = TextMuted)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(70, 80, 90).forEach { pct ->
                        val sel = warningThreshold == pct
                        FilterChip(
                            selected = sel,
                            onClick  = { scope.launch { PreferencesManager.setWarningThreshold(context, pct) } },
                            enabled  = notificationsEnabled && budgetAlertsEnabled,
                            label    = { Text("$pct%", fontSize = 12.sp) },
                            colors   = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentGreen.copy(0.2f), selectedLabelColor = AccentGreen),
                            border   = FilterChipDefaults.filterChipBorder(enabled = true, selected = sel, selectedBorderColor = AccentGreen.copy(0.4f), borderColor = BorderColor)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Account ───────────────────────────────────────────────────────
            SectionHeader(title = "Account")
            Spacer(Modifier.height(8.dp))
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Log out", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = DangerRed)
                        Text("Sign out of your SaveMorre account", fontSize = 11.sp, color = TextMuted)
                    }
                    Button(
                        onClick = { showLogoutConfirm = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed.copy(0.15f), contentColor = DangerRed)
                    ) { Text("Log out", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Data Export ───────────────────────────────────────────────────
            SectionHeader(title = "Export Your Data")
            Spacer(Modifier.height(8.dp))
            GlassCard {
                Text(
                    "Get a full copy of your budgets, expenses and savings goals — as a spreadsheet, a formatted report, or a webpage you can open anywhere.",
                    fontSize = 12.sp, color = TextMuted
                )
                Spacer(Modifier.height(14.dp))

                ExportRow(
                    icon = "📊", title = "CSV Spreadsheet", subtitle = "Raw expense ledger — opens in Excel, Sheets, Numbers",
                    loading = exportingCsv,
                    onClick = {
                        scope.launch {
                            exportError = null; exportingCsv = true
                            ReportExporter.exportCsv(context).onFailure {
                                exportError = "Couldn't export CSV: ${it.message ?: "unknown error"}"
                            }
                            exportingCsv = false
                        }
                    }
                )
                HorizontalDivider(color = BorderColor.copy(0.5f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))
                ExportRow(
                    icon = "📄", title = "Word Report (.docx)", subtitle = "Full formatted report with charts — opens in Word",
                    loading = exportingDocx,
                    onClick = {
                        scope.launch {
                            exportError = null; exportingDocx = true
                            ReportExporter.exportDocx(context).onFailure {
                                exportError = "Couldn't export Word report: ${it.message ?: "unknown error"}"
                            }
                            exportingDocx = false
                        }
                    }
                )
                HorizontalDivider(color = BorderColor.copy(0.5f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))
                ExportRow(
                    icon = "🌐", title = "Web Report (.html)", subtitle = "Same report as a standalone webpage — opens in any browser",
                    loading = exportingHtml,
                    onClick = {
                        scope.launch {
                            exportError = null; exportingHtml = true
                            ReportExporter.exportHtml(context).onFailure {
                                exportError = "Couldn't export web report: ${it.message ?: "unknown error"}"
                            }
                            exportingHtml = false
                        }
                    }
                )

                if (exportError != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(exportError!!, fontSize = 12.sp, color = DangerRed)
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("SaveMorre v1.0.0", fontSize = 11.sp, color = TextMuted, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showLogoutConfirm) {
        AppDialog(title = "Log out?", onDismiss = { showLogoutConfirm = false }) {
            Text("You'll need to sign in again to access your budgets, expenses and savings.", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Cancel", onClick = { showLogoutConfirm = false }, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        scope.launch {
                            SaveMorreRepository.signOut()
                            showLogoutConfirm = false
                            onLogout()
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White)
                ) { Text("Log out", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
        }
    }
}

@Composable
private fun ExportRow(icon: String, title: String, subtitle: String, loading: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            Text(icon, fontSize = 20.sp)
            Column {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                Text(subtitle, fontSize = 11.sp, color = TextMuted)
            }
        }
        Button(
            onClick = onClick,
            enabled = !loading,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen.copy(0.15f), contentColor = AccentGreen)
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(16.dp), color = AccentGreen, strokeWidth = 2.dp)
            else Text("Export", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (enabled) TextPrimary else TextMuted)
            Text(subtitle, fontSize = 11.sp, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor   = Color.Black,
                checkedTrackColor   = AccentGreen,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = BorderColor,
            )
        )
    }
}
