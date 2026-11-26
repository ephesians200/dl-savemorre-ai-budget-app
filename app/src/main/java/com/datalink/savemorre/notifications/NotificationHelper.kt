package com.datalink.savemorre.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.datalink.savemorre.R
import com.datalink.savemorre.data.PreferencesManager
import com.datalink.savemorre.data.models.BudgetCategory
import com.datalink.savemorre.data.models.Expense
import kotlinx.coroutines.flow.first

/**
 * Central place for building & showing SaveMorre's local notifications.
 *
 * Handles both:
 *  - Old Android (< 8 / API 26): no notification channels exist, permission is
 *    granted automatically at install time — we just post directly.
 *  - New Android (8+ / API 26+): notifications require a channel.
 *  - New Android (13+ / API 33+): additionally requires the runtime
 *    POST_NOTIFICATIONS permission, checked before every post.
 */
object NotificationHelper {

    const val CHANNEL_BUDGET_ID   = "budget_alerts"
    const val CHANNEL_EXPENSE_ID  = "expense_alerts"

    private const val CHANNEL_BUDGET_NAME  = "Budget Limit Alerts"
    private const val CHANNEL_EXPENSE_NAME = "Expense Alerts"

    private var notificationId = 1000

    /** Call once at app start (Application.onCreate). Safe to call repeatedly. */
    fun createNotificationChannels(context: Context) {
        // NotificationChannel only exists on API 26 (Oreo)+. On older Android
        // versions this is a no-op and notifications post directly.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val budgetChannel = NotificationChannel(
                CHANNEL_BUDGET_ID,
                CHANNEL_BUDGET_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a budget category is close to or over its monthly limit"
                enableVibration(true)
            }

            val expenseChannel = NotificationChannel(
                CHANNEL_EXPENSE_ID,
                CHANNEL_EXPENSE_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Confirmations and reminders about logged expenses"
                enableVibration(false)
            }

            manager.createNotificationChannel(budgetChannel)
            manager.createNotificationChannel(expenseChannel)
        }
    }

    /** True if this app is currently allowed to post notifications on this device/OS version. */
    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Pre-Android 13: notification permission is granted at install time,
            // but the user can still disable notifications from system settings —
            // NotificationManagerCompat reflects that too.
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun show(context: Context, channelId: String, id: Int, title: String, body: String) {
        if (!hasPermission(context)) return

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH) // ignored on API 26+, used pre-26
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Permission was revoked between the check above and the call — ignore safely.
        }
    }

    /** Warn the user a category is approaching its monthly limit (e.g. 80%+). */
    suspend fun notifyCategoryWarning(context: Context, categoryName: String, percentage: Int, symbol: String, spent: Double, limit: Double) {
        if (!PreferencesManager.notificationsEnabled(context).first()) return
        if (!PreferencesManager.budgetAlertsEnabled(context).first()) return
        show(
            context, CHANNEL_BUDGET_ID, categoryName.hashCode() and 0xFFFF,
            "⚠️ $categoryName is at $percentage%",
            "You've spent $symbol${"%,.0f".format(spent)} of your $symbol${"%,.0f".format(limit)} limit for $categoryName."
        )
    }

    /** Alert the user a category has gone over its monthly limit. */
    suspend fun notifyCategoryExceeded(context: Context, categoryName: String, symbol: String, spent: Double, limit: Double) {
        if (!PreferencesManager.notificationsEnabled(context).first()) return
        if (!PreferencesManager.budgetAlertsEnabled(context).first()) return
        show(
            context, CHANNEL_BUDGET_ID, categoryName.hashCode() and 0xFFFF,
            "🔴 $categoryName limit exceeded",
            "You've spent $symbol${"%,.0f".format(spent)}, which is over your $symbol${"%,.0f".format(limit)} limit for $categoryName."
        )
    }

    /** Alert for total monthly budget (across all categories) crossing the threshold/limit. */
    suspend fun notifyOverallBudget(context: Context, exceeded: Boolean, percentage: Int, symbol: String, spent: Double, budget: Double) {
        if (!PreferencesManager.notificationsEnabled(context).first()) return
        if (!PreferencesManager.budgetAlertsEnabled(context).first()) return
        show(
            context, CHANNEL_BUDGET_ID, 9001,
            if (exceeded) "🔴 Monthly budget exceeded" else "⚠️ $percentage% of your budget used",
            if (exceeded)
                "You've spent $symbol${"%,.0f".format(spent)}, over your $symbol${"%,.0f".format(budget)} monthly budget."
            else
                "You've used $percentage% of your $symbol${"%,.0f".format(budget)} monthly budget."
        )
    }

    /** Lightweight confirmation that an expense was logged. */
    suspend fun notifyExpenseLogged(context: Context, description: String, symbol: String, amount: Double) {
        if (!PreferencesManager.notificationsEnabled(context).first()) return
        if (!PreferencesManager.expenseAlertsEnabled(context).first()) return
        show(
            context, CHANNEL_EXPENSE_ID, notificationId++,
            "Expense logged",
            "$symbol${"%,.0f".format(amount)} for \"$description\" was added."
        )
    }

    /**
     * "Smart" check run right after a new expense is created: it only fires a
     * budget alert when the new expense actually *crosses* the warning
     * threshold or the 100% limit — comparing spend before vs. after this one
     * expense — rather than re-alerting every time the screen reloads.
     *
     * Also sends a lightweight expense-logged confirmation, gated separately
     * by its own "Expense confirmations" setting.
     */
    suspend fun checkExpenseAndNotify(
        context: Context,
        categories: List<BudgetCategory>,
        previousExpenses: List<Expense>,
        newExpenseCategoryId: String?,
        newExpenseAmount: Double,
        newExpenseDescription: String,
        symbol: String
    ) {
        notifyExpenseLogged(context, newExpenseDescription, symbol, newExpenseAmount)

        if (!PreferencesManager.notificationsEnabled(context).first()) return
        if (!PreferencesManager.budgetAlertsEnabled(context).first()) return
        val threshold = PreferencesManager.warningThreshold(context).first()

        // ── Per-category crossing check ─────────────────────────────────────
        val category = categories.find { it.id == newExpenseCategoryId }
        if (category != null && category.monthlyLimit > 0) {
            val prevSpent = previousExpenses.filter { it.categoryId == category.id }.sumOf { it.amount }
            val newSpent  = prevSpent + newExpenseAmount
            val prevPct   = (prevSpent / category.monthlyLimit) * 100
            val newPct    = (newSpent / category.monthlyLimit) * 100
            when {
                newPct >= 100 && prevPct < 100 ->
                    notifyCategoryExceeded(context, category.name, symbol, newSpent, category.monthlyLimit)
                newPct >= threshold && prevPct < threshold ->
                    notifyCategoryWarning(context, category.name, newPct.toInt(), symbol, newSpent, category.monthlyLimit)
            }
        }

        // ── Overall monthly budget crossing check ───────────────────────────
        val totalBudget = categories.sumOf { it.monthlyLimit }
        if (totalBudget > 0) {
            val prevTotal = previousExpenses.sumOf { it.amount }
            val newTotal  = prevTotal + newExpenseAmount
            val prevPct   = (prevTotal / totalBudget) * 100
            val newPct    = (newTotal / totalBudget) * 100
            when {
                newPct >= 100 && prevPct < 100 ->
                    notifyOverallBudget(context, true, newPct.toInt(), symbol, newTotal, totalBudget)
                newPct >= threshold && prevPct < threshold ->
                    notifyOverallBudget(context, false, newPct.toInt(), symbol, newTotal, totalBudget)
            }
        }
    }
}
