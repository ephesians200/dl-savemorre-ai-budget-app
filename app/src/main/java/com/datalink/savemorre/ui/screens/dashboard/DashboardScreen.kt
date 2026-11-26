package com.datalink.savemorre.ui.screens.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datalink.savemorre.data.models.*
import com.datalink.savemorre.data.repository.SaveMorreRepository
import com.datalink.savemorre.ui.components.*
import com.datalink.savemorre.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen() {
    var categories    by remember { mutableStateOf<List<BudgetCategory>>(emptyList()) }
    var expenses      by remember { mutableStateOf<List<Expense>>(emptyList()) }
    var goals         by remember { mutableStateOf<List<SavingsGoal>>(emptyList()) }
    var profile       by remember { mutableStateOf<UserProfile?>(null) }
    var loading       by remember { mutableStateOf(true) }
    var showAddCat    by remember { mutableStateOf(false) }
    var showAddExp    by remember { mutableStateOf(false) }
    val scope         = rememberCoroutineScope()

    val today         = LocalDate.now()
    val yearMonth     = today.format(DateTimeFormatter.ofPattern("yyyy-MM"))
    val sym           = currencySymbol(profile?.currency ?: "GHS")

    fun reload() { scope.launch {
        loading     = true
        profile     = SaveMorreRepository.getProfile()
        categories  = SaveMorreRepository.getCategories()
        expenses    = SaveMorreRepository.getExpensesForMonth(yearMonth)
        goals       = SaveMorreRepository.getSavingsGoals()
        loading     = false
    }}

    LaunchedEffect(Unit) { reload() }

    val catStats = categories.map { cat ->
        val spent = expenses.filter { it.categoryId == cat.id }.sumOf { it.amount }
        CategoryStats(cat, spent, cat.monthlyLimit - spent, if (cat.monthlyLimit > 0) (spent / cat.monthlyLimit) * 100 else 0.0)
    }
    val totalBudget  = categories.sumOf { it.monthlyLimit }
    val totalSpent   = expenses.sumOf { it.amount }
    val overallPct   = if (totalBudget > 0) (totalSpent / totalBudget) * 100 else 0.0
    val statusColor  = when { overallPct > 90 -> DangerRed; overallPct > 70 -> WarningAmber; else -> AccentGreen }
    val hour         = today.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
    val greeting     = when (java.time.LocalTime.now().hour) { in 0..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }
    val firstName    = profile?.fullName?.split(" ")?.firstOrNull() ?: ""

    Column(
        modifier = Modifier.fillMaxSize().background(BgDark)
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        // ── Top bar ──────────────────────────────────────────────────────────
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("$greeting${if (firstName.isNotEmpty()) ", $firstName" else ""} 👋", fontSize = 12.sp, color = TextSecondary)
                Text("Dashboard", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = TextPrimary)
                Text(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")), fontSize = 12.sp, color = TextMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallIconButton("＋ Cat") { showAddCat = true }
                SmallIconButton("＋ Expense", filled = true) { showAddExp = true }
            }
        }

        Spacer(Modifier.height(20.dp))

        if (loading) {
            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = AccentGreen, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Loading your finances...", color = TextSecondary, fontSize = 13.sp)
                }
            }
        } else {

            // ── Stat cards ───────────────────────────────────────────────────
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Budget", "$sym${"%,.0f".format(totalBudget)}", "🎯",  InfoBlue,     "This month", Modifier.weight(1f))
                StatCard("Spent",  "$sym${"%,.0f".format(totalSpent)}",  "💸",  statusColor,  "${overallPct.toInt()}% used", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Remaining", "$sym${"%,.0f".format(totalBudget - totalSpent)}", "💰", if (totalBudget - totalSpent < 0) DangerRed else AccentGreen, if (totalBudget - totalSpent < 0) "Over budget!" else "Available", Modifier.weight(1f))
                StatCard("Transactions", "${expenses.size}", "📋", PurpleAccent, "This month", Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            // ── Budget health bar ────────────────────────────────────────────
            GlassCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Budget Health", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                        when { overallPct < 50 -> "✅ On track"; overallPct < 75 -> "⚠️ Watch it"; overallPct < 90 -> "🟠 Getting close"; else -> "🔴 Over limit" },
                        fontSize = 12.sp, color = statusColor
                    )
                }
                Spacer(Modifier.height(10.dp))
                BudgetProgressBar(overallPct, statusColor)
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Spent $sym${"%,.0f".format(totalSpent)}", fontSize = 11.sp, color = TextMuted)
                    Text("Budget $sym${"%,.0f".format(totalBudget)}", fontSize = 11.sp, color = TextMuted)
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Categories ───────────────────────────────────────────────────
            SectionHeader(title = "Budget Categories") {
                TextButton(onClick = { showAddCat = true }) { Text("＋ Add", color = AccentGreen, fontSize = 12.sp) }
            }
            Spacer(Modifier.height(8.dp))

            if (catStats.isEmpty()) {
                GlassCard {
                    EmptyState("📂", "No categories yet", "Tap '+ Add' to create your first budget category") {
                        PrimaryButton("Create Category", { showAddCat = true })
                    }
                }
            } else {
                GlassCard {
                    catStats.forEachIndexed { i, cs ->
                        CategoryBudgetRow(
                            icon   = cs.category.icon,
                            name   = cs.category.name,
                            spent  = cs.spent,
                            limit  = cs.category.monthlyLimit,
                            symbol = sym,
                            color  = parseColor(cs.category.color)
                        )
                        if (i < catStats.lastIndex) HorizontalDivider(color = BorderColor.copy(0.5f), thickness = 0.5.dp)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Quick savings goals preview ───────────────────────────────────
            if (goals.isNotEmpty()) {
                SectionHeader("Savings Goals")
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    goals.take(3).forEach { goal ->
                        val pct = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount) * 100 else 0.0
                        Column(
                            modifier = Modifier.width(160.dp).clip(RoundedCornerShape(14.dp))
                                .background(BgCard).border(1.dp, BorderColor, RoundedCornerShape(14.dp)).padding(14.dp)
                        ) {
                            Text(goal.icon, fontSize = 24.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(goal.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                            Text("${pct.toInt()}% saved", fontSize = 11.sp, color = TextSecondary)
                            Spacer(Modifier.height(8.dp))
                            BudgetProgressBar(pct, parseColor(goal.color))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // ── Recent expenses ───────────────────────────────────────────────
            SectionHeader("Recent Expenses")
            Spacer(Modifier.height(8.dp))

            if (expenses.isEmpty()) {
                GlassCard {
                    EmptyState("💸", "No expenses yet", "Tap '+ Expense' to log your first expense this month")
                }
            } else {
                GlassCard {
                    expenses.take(6).forEachIndexed { i, exp ->
                        val cat = categories.find { it.id == exp.categoryId }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp))
                                        .background(parseColor(cat?.color ?: "#22c55e").copy(0.15f)),
                                    contentAlignment = Alignment.Center
                                ) { Text(cat?.icon ?: "💸", fontSize = 18.sp) }
                                Column {
                                    Text(exp.description, fontWeight = FontWeight.Medium, fontSize = 13.sp, maxLines = 1)
                                    Text("${exp.date} · ${cat?.name ?: "—"}", fontSize = 11.sp, color = TextMuted)
                                }
                            }
                            Text("-$sym${"%,.0f".format(exp.amount)}", fontWeight = FontWeight.Bold, color = DangerRed, fontSize = 14.sp)
                        }
                        if (i < minOf(5, expenses.size - 1)) HorizontalDivider(color = BorderColor.copy(0.4f), thickness = 0.5.dp)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAddCat) AddCategoryDialog(onDismiss = { showAddCat = false }, onSaved = { showAddCat = false; reload() })
    if (showAddExp) AddExpenseDialog(categories = categories, sym = sym, expenses = expenses, onDismiss = { showAddExp = false }, onSaved = { showAddExp = false; reload() })
}

@Composable
private fun SmallIconButton(label: String, filled: Boolean = false, onClick: () -> Unit) {
    if (filled) {
        Button(onClick = onClick, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color.Black)) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    } else {
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            border = BorderStroke(1.dp, BorderColor)) {
            Text(label, fontSize = 12.sp, color = TextSecondary)
        }
    }
}

// ── Add Category Dialog ───────────────────────────────────────────────────────
@Composable
fun AddCategoryDialog(onDismiss: () -> Unit, onSaved: () -> Unit) {
    var name    by remember { mutableStateOf("") }
    var limit   by remember { mutableStateOf("") }
    var icon    by remember { mutableStateOf("💰") }
    var color   by remember { mutableStateOf("#22c55e") }
    var loading by remember { mutableStateOf(false) }
    val scope   = rememberCoroutineScope()

    AppDialog(title = "Add Budget Category", onDismiss = onDismiss) {
        DarkTextField(value = name, onValueChange = { name = it }, label = "Category name")
        Spacer(Modifier.height(10.dp))
        DarkTextField(value = limit, onValueChange = { limit = it }, label = "Monthly limit")
        Spacer(Modifier.height(12.dp))
        Text("Icon", fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        FlowRow(CATEGORY_ICONS, selected = icon, onSelect = { icon = it })
        Spacer(Modifier.height(12.dp))
        Text("Colour", fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        ColorRow(CATEGORY_COLORS, selected = color, onSelect = { color = it })
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Create Category", loading = loading, onClick = {
            if (name.isBlank() || limit.isBlank()) return@PrimaryButton
            scope.launch {
                loading = true
                SaveMorreRepository.createCategory(name.trim(), limit.toDoubleOrNull() ?: 0.0, icon, color)
                    .onSuccess { onSaved() }
                loading = false
            }
        })
    }
}

// ── Add Expense Dialog ────────────────────────────────────────────────────────
@Composable
fun AddExpenseDialog(
    categories: List<BudgetCategory>,
    sym: String,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    expenses: List<Expense> = emptyList()
) {
    var description by remember { mutableStateOf("") }
    var amount      by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(categories.firstOrNull()?.id ?: "") }
    var date        by remember { mutableStateOf(LocalDate.now().toString()) }
    var loading     by remember { mutableStateOf(false) }
    var aiLoading   by remember { mutableStateOf(false) }
    val scope       = rememberCoroutineScope()
    val context     = androidx.compose.ui.platform.LocalContext.current

    AppDialog(title = "Log Expense", onDismiss = onDismiss) {
        // AI parse row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            DarkTextField(value = description, onValueChange = { description = it }, label = "Description", modifier = Modifier.weight(1f))
            Button(onClick = {
                scope.launch {
                    aiLoading = true
                    val (amt, desc, cat) = com.datalink.savemorre.data.api.GroqClient.parseExpense(description, categories.map { it.name })
                    if (amt != null) amount = amt.toInt().toString()
                    if (desc != null) description = desc
                    if (cat  != null) categories.find { it.name.equals(cat, true) }?.let { selectedCat = it.id }
                    aiLoading = false
                }
            }, shape = RoundedCornerShape(12.dp), modifier = Modifier.height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentGlow, contentColor = AccentGreen)) {
                Text(if (aiLoading) "⏳" else "🤖", fontSize = 20.sp)
            }
        }
        Text("Tap 🤖 to auto-fill from natural language", fontSize = 11.sp, color = TextMuted, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(10.dp))
        DarkTextField(value = amount, onValueChange = { amount = it }, label = "Amount ($sym)")
        Spacer(Modifier.height(10.dp))
        // Category picker
        Text("Category", fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { cat ->
                val sel = selectedCat == cat.id
                FilterChip(selected = sel, onClick = { selectedCat = cat.id },
                    label = { Text("${cat.icon} ${cat.name}", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentGreen.copy(0.2f),
                        selectedLabelColor     = AccentGreen,
                    ), border = FilterChipDefaults.filterChipBorder(enabled = true, selected = sel,
                        selectedBorderColor = AccentGreen.copy(0.4f), borderColor = BorderColor))
            }
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Add Expense", loading = loading, onClick = {
            if (description.isBlank() || amount.isBlank()) return@PrimaryButton
            val amt = amount.toDoubleOrNull() ?: 0.0
            val desc = description.trim()
            val catId = selectedCat.ifEmpty { null }
            scope.launch {
                loading = true
                val result = SaveMorreRepository.createExpense(catId, amt, desc, date)
                if (result.isSuccess) {
                    // Smart notification: only alerts if this expense actually
                    // crosses the warning threshold or the 100% limit.
                    com.datalink.savemorre.notifications.NotificationHelper.checkExpenseAndNotify(
                        context = context,
                        categories = categories,
                        previousExpenses = expenses,
                        newExpenseCategoryId = catId,
                        newExpenseAmount = amt,
                        newExpenseDescription = desc,
                        symbol = sym
                    )
                    onSaved()
                }
                loading = false
            }
        })
    }
}

// ── Shared icon/color pickers ─────────────────────────────────────────────────
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRow(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(9.dp))
                .border(if (item == selected) 2.dp else 1.dp, if (item == selected) AccentGreen else BorderColor, RoundedCornerShape(9.dp))
                .background(if (item == selected) AccentGlow else Color.Transparent)
                .clickable { onSelect(item) }, contentAlignment = Alignment.Center) {
                Text(item, fontSize = 20.sp)
            }
        }
    }
}

@Composable
fun ColorRow(colors: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEach { c ->
            Box(modifier = Modifier.size(28.dp).clip(RoundedCornerShape(50))
                .background(parseColor(c))
                .border(if (c == selected) 3.dp else 1.dp, if (c == selected) Color.White else Color.Transparent, RoundedCornerShape(50))
                .clickable { onSelect(c) })
        }
    }
}

fun parseColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) { AccentGreen }
