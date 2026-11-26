package com.datalink.savemorre.ui.screens.dashboard

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datalink.savemorre.data.models.*
import com.datalink.savemorre.data.repository.SaveMorreRepository
import com.datalink.savemorre.ui.components.*
import com.datalink.savemorre.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun SavingsScreen() {
    var goals       by remember { mutableStateOf<List<SavingsGoal>>(emptyList()) }
    var profile     by remember { mutableStateOf<UserProfile?>(null) }
    var loading     by remember { mutableStateOf(true) }
    var showAdd     by remember { mutableStateOf(false) }
    var depositGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var depositAmt  by remember { mutableStateOf("") }
    var goalPendingDelete by remember { mutableStateOf<SavingsGoal?>(null) }
    val scope       = rememberCoroutineScope()
    val sym         = currencySymbol(profile?.currency ?: "GHS")

    fun reload() { scope.launch {
        loading = true
        profile = SaveMorreRepository.getProfile()
        goals   = SaveMorreRepository.getSavingsGoals()
        loading = false
    }}

    LaunchedEffect(Unit) { reload() }

    val totalSaved   = goals.sumOf { it.savedAmount }
    val totalTarget  = goals.sumOf { it.targetAmount }
    val completed    = goals.count { it.savedAmount >= it.targetAmount }

    Column(Modifier.fillMaxSize().background(BgDark)) {

        // ── Header ────────────────────────────────────────────────────────────
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Savings Goals", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = TextPrimary)
                    Text("Track what you're building towards", fontSize = 13.sp, color = TextSecondary)
                }
                Button(onClick = { showAdd = true }, shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = androidx.compose.ui.graphics.Color.Black)) {
                    Text("＋ Goal", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (!loading && goals.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                // Summary stats
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Total Saved",  "$sym${"%,.0f".format(totalSaved)}",  "💰", AccentGreen,   "",          Modifier.weight(1f))
                    StatCard("Total Target", "$sym${"%,.0f".format(totalTarget)}", "🎯", InfoBlue,      "",          Modifier.weight(1f))
                    StatCard("Completed",    "$completed",                          "✅", AccentGreen,   "of ${goals.size}", Modifier.weight(1f))
                }
                if (totalTarget > 0) {
                    Spacer(Modifier.height(12.dp))
                    GlassCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Overall Progress", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${((totalSaved / totalTarget) * 100).toInt()}%", color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        BudgetProgressBar((totalSaved / totalTarget) * 100)
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Saved $sym${"%,.0f".format(totalSaved)}", fontSize = 11.sp, color = TextMuted)
                            Text("Target $sym${"%,.0f".format(totalTarget)}", fontSize = 11.sp, color = TextMuted)
                        }
                    }
                }
            }
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = AccentGreen) }
        } else if (goals.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState("🎯", "No savings goals yet", "New phone, vacation, emergency fund\n— set a goal and watch it grow") {
                    PrimaryButton("Create your first goal", { showAdd = true }, Modifier.padding(horizontal = 40.dp))
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(goals, key = { it.id }) { goal ->
                    SavingsGoalCard(goal = goal, sym = sym,
                        onAddSavings = { depositGoal = goal; depositAmt = "" },
                        onDelete     = { goalPendingDelete = goal }
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showAdd) AddGoalDialog(onDismiss = { showAdd = false }, onSaved = { showAdd = false; reload() }, sym = sym)

    // Deposit dialog
    depositGoal?.let { goal ->
        AlertDialog(
            onDismissRequest  = { depositGoal = null },
            containerColor    = BgCard,
            title = { Text("Add Savings to ${goal.name}", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text  = {
                Column {
                    Text("Current: $sym${"%,.0f".format(goal.savedAmount)} / $sym${"%,.0f".format(goal.targetAmount)}", fontSize = 13.sp, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    DarkTextField(value = depositAmt, onValueChange = { depositAmt = it }, label = "Amount to add ($sym)")
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val newAmount = goal.savedAmount + (depositAmt.toDoubleOrNull() ?: 0.0)
                        SaveMorreRepository.addToSavingsGoal(goal.id, newAmount.coerceAtMost(goal.targetAmount))
                        depositGoal = null; reload()
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = androidx.compose.ui.graphics.Color.Black)) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { depositGoal = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Delete confirmation
    goalPendingDelete?.let { goal ->
        AppDialog(title = "Delete goal?", onDismiss = { goalPendingDelete = null }) {
            Text(
                "This will permanently delete \"${goal.name}\" and the $sym${"%,.0f".format(goal.savedAmount)} saved toward it. This can't be undone.",
                color = TextSecondary, fontSize = 13.sp
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Cancel", onClick = { goalPendingDelete = null }, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        scope.launch {
                            SaveMorreRepository.deleteSavingsGoal(goal.id)
                            goalPendingDelete = null
                            reload()
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = androidx.compose.ui.graphics.Color.White)
                ) { Text("Delete", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
        }
    }
}

@Composable
private fun SavingsGoalCard(goal: SavingsGoal, sym: String, onAddSavings: () -> Unit, onDelete: () -> Unit) {
    val pct        = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount) * 100 else 0.0
    val isComplete = pct >= 100
    val remaining  = goal.targetAmount - goal.savedAmount
    val color      = parseColor(goal.color)
    val daysLeft   = goal.deadline?.let {
        runCatching { ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(it)) }.getOrNull()
    }

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(BgCard)
            .border(1.dp, if (isComplete) AccentGreen.copy(0.35f) else BorderColor, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        if (isComplete) {
            Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(999.dp))
                .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(AccentGreen, parseColor("#86efac")))))
            Spacer(Modifier.height(12.dp))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(0.15f)), contentAlignment = Alignment.Center) {
                    Text(goal.icon, fontSize = 24.sp)
                }
                Column {
                    Text(goal.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        when {
                            isComplete              -> "✅ Goal reached!"
                            goal.deadline != null   -> "Due ${goal.deadline}"
                            else                    -> "No deadline"
                        },
                        fontSize = 11.sp,
                        color    = if (isComplete) AccentGreen else TextMuted
                    )
                    if (daysLeft != null && daysLeft < 30 && !isComplete) {
                        Text("⚠️ ${daysLeft}d left!", fontSize = 11.sp, color = WarningAmber)
                    }
                }
            }
            if (isComplete) Text("🏆", fontSize = 22.sp)
        }

        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column {
                Text("$sym${"%,.0f".format(goal.savedAmount)}", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = color)
                Text("saved so far", fontSize = 11.sp, color = TextMuted)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${pct.toInt()}%", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = if (isComplete) AccentGreen else TextSecondary)
                Text("of $sym${"%,.0f".format(goal.targetAmount)}", fontSize = 11.sp, color = TextMuted)
            }
        }

        Spacer(Modifier.height(10.dp))
        BudgetProgressBar(pct, if (isComplete) AccentGreen else color)

        if (!isComplete) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(BgCardHover).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$sym${"%,.0f".format(remaining)} to go", fontSize = 12.sp, color = TextSecondary)
                if (daysLeft != null && daysLeft > 0) Text("≈ $sym${"%,.0f".format(remaining / daysLeft)}/day", fontSize = 11.sp, color = TextMuted)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isComplete) {
                Button(onClick = onAddSavings, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = androidx.compose.ui.graphics.Color.Black)) {
                    Text("＋ Add Savings", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            OutlinedButton(onClick = onDelete, shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, DangerRed.copy(0.3f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                modifier = if (isComplete) Modifier.fillMaxWidth() else Modifier) {
                Text("🗑 Delete", fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun AddGoalDialog(onDismiss: () -> Unit, onSaved: () -> Unit, sym: String) {
    var name    by remember { mutableStateOf("") }
    var target  by remember { mutableStateOf("") }
    var saved   by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    var icon    by remember { mutableStateOf("🎯") }
    var color   by remember { mutableStateOf("#22c55e") }
    var loading by remember { mutableStateOf(false) }
    val scope   = rememberCoroutineScope()
    val goalIcons = listOf("🎯","🏠","🚗","✈️","📱","💍","🎓","🏋️","💻","🛒","🎸","🌍","💰","🏦","🎁","👶")

    AppDialog(title = "New Savings Goal", onDismiss = onDismiss) {
        DarkTextField(value = name, onValueChange = { name = it }, label = "Goal name")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DarkTextField(value = target, onValueChange = { target = it }, label = "Target ($sym)", modifier = Modifier.weight(1f))
            DarkTextField(value = saved,  onValueChange = { saved  = it }, label = "Already saved", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        DarkTextField(value = deadline, onValueChange = { deadline = it }, label = "Deadline (YYYY-MM-DD, optional)")
        Spacer(Modifier.height(12.dp))
        Text("Icon", fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        FlowRow(goalIcons, selected = icon, onSelect = { icon = it })
        Spacer(Modifier.height(12.dp))
        Text("Colour", fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        ColorRow(CATEGORY_COLORS, selected = color, onSelect = { color = it })
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Create Goal", loading = loading, onClick = {
            if (name.isBlank() || target.isBlank()) return@PrimaryButton
            scope.launch {
                loading = true
                SaveMorreRepository.createSavingsGoal(
                    name         = name.trim(),
                    targetAmount = target.toDoubleOrNull() ?: 0.0,
                    savedAmount  = saved.toDoubleOrNull() ?: 0.0,
                    deadline     = deadline.ifBlank { null },
                    icon         = icon,
                    color        = color
                ).onSuccess { onSaved() }
                loading = false
            }
        })
    }
}
