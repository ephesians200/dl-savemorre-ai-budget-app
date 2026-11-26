package com.datalink.savemorre.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Local, on-device settings — independent of the user's Supabase profile.
 * Backed by Jetpack DataStore so values survive process death and are read
 * reactively via Flow.
 */
private val Context.dataStore by preferencesDataStore(name = "savemorre_settings")

object PreferencesManager {

    // ── Keys ──────────────────────────────────────────────────────────────────
    private val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    private val KEY_BUDGET_ALERTS         = booleanPreferencesKey("budget_alerts_enabled")
    private val KEY_EXPENSE_ALERTS        = booleanPreferencesKey("expense_alerts_enabled")
    private val KEY_WARNING_THRESHOLD     = intPreferencesKey("warning_threshold_pct")
    private val KEY_PERMISSION_ASKED      = booleanPreferencesKey("notification_permission_asked")

    // ── Defaults ──────────────────────────────────────────────────────────────
    // Notifications default ON — budgeting alerts are core to the app's value,
    // so new users are opted in and can turn them off in Settings.
    private const val DEFAULT_NOTIFICATIONS_ENABLED = true
    private const val DEFAULT_BUDGET_ALERTS          = true
    private const val DEFAULT_EXPENSE_ALERTS         = true
    private const val DEFAULT_WARNING_THRESHOLD      = 80 // percent of limit that triggers a "getting close" warning

    fun notificationsEnabled(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[KEY_NOTIFICATIONS_ENABLED] ?: DEFAULT_NOTIFICATIONS_ENABLED }

    fun budgetAlertsEnabled(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[KEY_BUDGET_ALERTS] ?: DEFAULT_BUDGET_ALERTS }

    fun expenseAlertsEnabled(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[KEY_EXPENSE_ALERTS] ?: DEFAULT_EXPENSE_ALERTS }

    fun warningThreshold(context: Context): Flow<Int> =
        context.dataStore.data.map { it[KEY_WARNING_THRESHOLD] ?: DEFAULT_WARNING_THRESHOLD }

    fun permissionAsked(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[KEY_PERMISSION_ASKED] ?: false }

    suspend fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setBudgetAlertsEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { it[KEY_BUDGET_ALERTS] = enabled }
    }

    suspend fun setExpenseAlertsEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { it[KEY_EXPENSE_ALERTS] = enabled }
    }

    suspend fun setWarningThreshold(context: Context, pct: Int) {
        context.dataStore.edit { it[KEY_WARNING_THRESHOLD] = pct }
    }

    suspend fun setPermissionAsked(context: Context, asked: Boolean) {
        context.dataStore.edit { it[KEY_PERMISSION_ASKED] = asked }
    }
}
