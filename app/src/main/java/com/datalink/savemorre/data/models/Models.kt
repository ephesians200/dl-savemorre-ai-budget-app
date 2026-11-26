package com.datalink.savemorre.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ── User Profile ─────────────────────────────────────────────────────────────
@Serializable
data class UserProfile(
    val id: String = "",
    @SerialName("full_name") val fullName: String? = null,
    val currency: String = "GHS",
    @SerialName("created_at") val createdAt: String = ""
)

// ── Budget Category ───────────────────────────────────────────────────────────
@Serializable
data class BudgetCategory(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val name: String = "",
    @SerialName("monthly_limit") val monthlyLimit: Double = 0.0,
    val color: String = "#22c55e",
    val icon: String = "💰",
    @SerialName("created_at") val createdAt: String = ""
)

// ── Expense ───────────────────────────────────────────────────────────────────
@Serializable
data class Expense(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("category_id") val categoryId: String? = null,
    val amount: Double = 0.0,
    val description: String = "",
    val date: String = "",
    @SerialName("receipt_url") val receiptUrl: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

// ── Savings Goal ──────────────────────────────────────────────────────────────
@Serializable
data class SavingsGoal(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val name: String = "",
    @SerialName("target_amount") val targetAmount: Double = 0.0,
    @SerialName("saved_amount") val savedAmount: Double = 0.0,
    val deadline: String? = null,
    val icon: String = "🎯",
    val color: String = "#22c55e",
    @SerialName("created_at") val createdAt: String = ""
)

// ── UI helper: category + spending stats ──────────────────────────────────────
data class CategoryStats(
    val category: BudgetCategory,
    val spent: Double,
    val remaining: Double,
    val percentage: Double
)

// ── Groq AI chat message ──────────────────────────────────────────────────────
data class ChatMessage(
    val role: String,   // "user" | "assistant"
    val content: String
)

// ── Currency list ─────────────────────────────────────────────────────────────
data class Currency(val code: String, val symbol: String, val name: String)

val CURRENCIES = listOf(
    Currency("GHS", "GH₵", "Ghanaian Cedi"),
    Currency("USD", "$",   "US Dollar"),
    Currency("EUR", "€",   "Euro"),
    Currency("GBP", "£",   "British Pound"),
    Currency("NGN", "₦",   "Nigerian Naira"),
)

fun currencySymbol(code: String) = CURRENCIES.find { it.code == code }?.symbol ?: "GH₵"

// ── Category icons & colors ───────────────────────────────────────────────────
val CATEGORY_ICONS = listOf(
    "🍔","🚗","🏠","💊","📚","👗","✈️","🎮",
    "💡","📱","🎬","🏋️","💰","🛒","☕","🎁"
)

val CATEGORY_COLORS = listOf(
    "#22c55e","#3b82f6","#f59e0b","#ef4444","#8b5cf6",
    "#06b6d4","#ec4899","#84cc16","#f97316","#6366f1"
)
