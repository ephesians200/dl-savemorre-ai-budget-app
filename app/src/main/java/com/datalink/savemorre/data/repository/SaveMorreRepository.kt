package com.datalink.savemorre.data.repository

import com.datalink.savemorre.data.api.SupabaseClient.client
import com.datalink.savemorre.data.models.*
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object SaveMorreRepository {

    // ── Auth ──────────────────────────────────────────────────────────────────
    suspend fun signUp(fullName: String, email: String, password: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                client.auth.signUpWith(Email) {
                    this.email    = email
                    this.password = password
                    data = kotlinx.serialization.json.buildJsonObject {
                        put("full_name", kotlinx.serialization.json.JsonPrimitive(fullName))
                    }
                }
                Unit
            }
        }

    suspend fun signIn(email: String, password: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                client.auth.signInWith(Email) {
                    this.email    = email
                    this.password = password
                }
                Unit
            }
        }

    suspend fun signOut() = withContext(Dispatchers.IO) { client.auth.signOut() }

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    fun isLoggedIn(): Boolean = client.auth.currentUserOrNull() != null

    // ── Profile ───────────────────────────────────────────────────────────────
    suspend fun getProfile(): UserProfile? = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: return@runCatching null
            client.postgrest["profiles"].select {
                filter { eq("id", uid) }
            }.decodeSingleOrNull<UserProfile>()
        }.getOrNull()
    }

    suspend fun updateProfile(fullName: String, currency: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uid = currentUserId() ?: throw Exception("Not logged in")
                client.postgrest["profiles"].update({
                    set("full_name", fullName)
                    set("currency", currency)
                }) { filter { eq("id", uid) } }
                Unit
            }
        }

    // ── Budget Categories ─────────────────────────────────────────────────────
    suspend fun getCategories(): List<BudgetCategory> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: return@runCatching emptyList()
            client.postgrest["budget_categories"].select {
                filter { eq("user_id", uid) }
                order("created_at", Order.ASCENDING)
            }.decodeList<BudgetCategory>()
        }.getOrElse { emptyList() }
    }

    suspend fun createCategory(
        name: String, monthlyLimit: Double, icon: String, color: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: throw Exception("Not logged in")
            client.postgrest["budget_categories"].insert(
                BudgetCategory(
                    userId       = uid,
                    name         = name,
                    monthlyLimit = monthlyLimit,
                    icon         = icon,
                    color        = color
                )
            )
            Unit
        }
    }

    suspend fun updateCategory(category: BudgetCategory): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                client.postgrest["budget_categories"].update({
                    set("name",          category.name)
                    set("monthly_limit", category.monthlyLimit)
                    set("icon",          category.icon)
                    set("color",         category.color)
                }) { filter { eq("id", category.id) } }
                Unit
            }
        }

    suspend fun deleteCategory(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest["budget_categories"].delete { filter { eq("id", id) } }
            Unit
        }
    }

    // ── Expenses ──────────────────────────────────────────────────────────────
    suspend fun getExpensesForMonth(yearMonth: String): List<Expense> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uid   = currentUserId() ?: return@runCatching emptyList()
                val start = "$yearMonth-01"
                val end   = LocalDate.parse(start).plusMonths(1).minusDays(1)
                    .format(DateTimeFormatter.ISO_LOCAL_DATE)
                client.postgrest["expenses"].select {
                    filter {
                        eq("user_id", uid)
                        gte("date", start)
                        lte("date", end)
                    }
                    order("date", Order.DESCENDING)
                }.decodeList<Expense>()
            }.getOrElse { emptyList() }
        }

    /** All of the current user's expenses, newest first — used by report/export features that need full history rather than a single month. */
    suspend fun getAllExpenses(): List<Expense> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: return@runCatching emptyList()
            client.postgrest["expenses"].select {
                filter { eq("user_id", uid) }
                order("date", Order.DESCENDING)
            }.decodeList<Expense>()
        }.getOrElse { emptyList() }
    }

    suspend fun createExpense(
        categoryId: String?, amount: Double, description: String, date: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: throw Exception("Not logged in")
            client.postgrest["expenses"].insert(
                Expense(
                    userId      = uid,
                    categoryId  = categoryId,
                    amount      = amount,
                    description = description,
                    date        = date
                )
            )
            Unit
        }
    }

    suspend fun deleteExpense(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest["expenses"].delete { filter { eq("id", id) } }
            Unit
        }
    }

    // ── Savings Goals ─────────────────────────────────────────────────────────
    suspend fun getSavingsGoals(): List<SavingsGoal> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: return@runCatching emptyList()
            client.postgrest["savings_goals"].select {
                filter { eq("user_id", uid) }
                order("created_at", Order.ASCENDING)
            }.decodeList<SavingsGoal>()
        }.getOrElse { emptyList() }
    }

    suspend fun createSavingsGoal(
        name: String, targetAmount: Double, savedAmount: Double = 0.0,
        deadline: String?, icon: String, color: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = currentUserId() ?: throw Exception("Not logged in")
            client.postgrest["savings_goals"].insert(
                SavingsGoal(
                    userId       = uid,
                    name         = name,
                    targetAmount = targetAmount,
                    savedAmount  = savedAmount,
                    deadline     = deadline,
                    icon         = icon,
                    color        = color
                )
            )
            Unit
        }
    }

    suspend fun addToSavingsGoal(id: String, newAmount: Double): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                client.postgrest["savings_goals"].update({
                    set("saved_amount", newAmount)
                }) { filter { eq("id", id) } }
                Unit
            }
        }

    suspend fun deleteSavingsGoal(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest["savings_goals"].delete { filter { eq("id", id) } }
            Unit
        }
    }
}
