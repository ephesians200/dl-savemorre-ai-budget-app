package com.datalink.savemorre.ui.screens.dashboard

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datalink.savemorre.data.api.GroqApiException
import com.datalink.savemorre.data.models.*
import com.datalink.savemorre.data.repository.SaveMorreRepository
import com.datalink.savemorre.ui.components.*
import com.datalink.savemorre.ui.theme.*
import com.patrykandpatrick.vico.compose.cartesian.*
import com.patrykandpatrick.vico.compose.cartesian.axis.*
import com.patrykandpatrick.vico.compose.cartesian.layer.*
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.core.cartesian.data.*
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.core.common.shape.Shape
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AnalyticsScreen() {
    var categories by remember { mutableStateOf<List<BudgetCategory>>(emptyList()) }
    var expenses   by remember { mutableStateOf<List<Expense>>(emptyList()) }
    var profile    by remember { mutableStateOf<UserProfile?>(null) }
    var aiInsight  by remember { mutableStateOf("") }
    var aiLoading  by remember { mutableStateOf(false) }
    var loading    by remember { mutableStateOf(true) }
    val scope      = rememberCoroutineScope()
    val sym        = currencySymbol(profile?.currency ?: "GHS")
    val today      = LocalDate.now()

    LaunchedEffect(Unit) {
        scope.launch {
            profile    = SaveMorreRepository.getProfile()
            categories = SaveMorreRepository.getCategories()
            val sixAgo = today.minusMonths(5).withDayOfMonth(1)
            // fetch all months
            val allExp = mutableListOf<Expense>()
            var d = sixAgo
            while (!d.isAfter(today)) {
                allExp += SaveMorreRepository.getExpensesForMonth(d.format(DateTimeFormatter.ofPattern("yyyy-MM")))
                d = d.plusMonths(1)
            }
            expenses = allExp.distinctBy { it.id }
            loading  = false
        }
    }

    val thisMonthStr = today.format(DateTimeFormatter.ofPattern("yyyy-MM"))
    val thisMonth    = expenses.filter { it.date.startsWith(thisMonthStr) }
    val totalBudget  = categories.sumOf { it.monthlyLimit }
    val totalSpent   = thisMonth.sumOf { it.amount }
    val avgDaily     = totalSpent / today.dayOfMonth
    val projected    = avgDaily * today.lengthOfMonth()

    // ── 6-month bar chart data ────────────────────────────────────────────────
    val monthLabels = (5 downTo 0).map { i -> today.minusMonths(i.toLong()).format(DateTimeFormatter.ofPattern("MMM")) }
    val monthlySpent = (5 downTo 0).map { i ->
        val ym = today.minusMonths(i.toLong()).format(DateTimeFormatter.ofPattern("yyyy-MM"))
        expenses.filter { it.date.startsWith(ym) }.sumOf { it.amount }.toFloat()
    }

    Column(Modifier.fillMaxSize().background(BgDark).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))

        // Header
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Analytics", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = TextPrimary)
                Text(today.format(DateTimeFormatter.ofPattern("MMMM yyyy")), fontSize = 13.sp, color = TextSecondary)
            }
            Button(onClick = {
                scope.launch {
                    aiLoading = true
                    val catBreakdown = categories.joinToString("\n") { cat ->
                        val spent = thisMonth.filter { it.categoryId == cat.id }.sumOf { it.amount }
                        "${cat.name}: $sym${"%,.0f".format(spent)} of $sym${"%,.0f".format(cat.monthlyLimit)}"
                    }
                    val ctx = "Currency: ${profile?.currency}\nBudget: $sym${"%,.0f".format(totalBudget)}\nSpent: $sym${"%,.0f".format(totalSpent)}\nRemaining: $sym${"%,.0f".format(totalBudget-totalSpent)}\nAvg daily: $sym${"%,.0f".format(avgDaily)}\nProjected: $sym${"%,.0f".format(projected)}\n\nCategories:\n$catBreakdown\n\nMonth: ${today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))}"
                    try {
                        aiInsight = com.datalink.savemorre.data.api.GroqClient.chat(
                            "You are a financial analyst. Provide a concise 3-paragraph spending analysis. Be specific with numbers. Use the currency symbol provided.",
                            listOf(com.datalink.savemorre.data.api.GroqMessage("user", "Analyse my finances:\n$ctx"))
                        )
                    } catch (e: GroqApiException) {
                        aiInsight = "⚠️ ${e.message}"
                    } catch (e: Exception) {
                        aiInsight = "⚠️ Something went wrong generating this analysis. Please try again."
                    } finally {
                        aiLoading = false
                    }
                }
            }, shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen.copy(0.2f), contentColor = AccentGreen)) {
                if (aiLoading) CircularProgressIndicator(Modifier.size(16.dp), color = AccentGreen, strokeWidth = 2.dp)
                else Text(if (aiInsight.isEmpty()) "✨ AI Analysis" else "🔄 Regenerate", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // AI insight banner
        if (aiInsight.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(Modifier.clip(RoundedCornerShape(14.dp)).background(AccentGreen.copy(0.06f))
                .border(1.dp, AccentGreen.copy(0.25f), RoundedCornerShape(14.dp)).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🤖", fontSize = 20.sp)
                    Text("AI Spending Analyst", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(aiInsight, fontSize = 13.sp, color = TextPrimary, lineHeight = 20.sp)
            }
        }

        Spacer(Modifier.height(16.dp))

        if (loading) {
            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = AccentGreen) }
        } else {

            // ── KPI row ───────────────────────────────────────────────────────
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Spent",     "$sym${"%,.0f".format(totalSpent)}",   "💸", if (totalSpent > totalBudget) DangerRed else AccentGreen, "of $sym${"%,.0f".format(totalBudget)}", Modifier.weight(1f))
                StatCard("Daily Avg", "$sym${"%,.0f".format(avgDaily)}",     "📅", InfoBlue,   "per day",  Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Projected",  "$sym${"%,.0f".format(projected)}",   "📈", if (projected > totalBudget) DangerRed else AccentGreen, if (projected > totalBudget) "Over budget" else "On track", Modifier.weight(1f))
                StatCard("Saved",      "$sym${"%,.0f".format(totalBudget - totalSpent)}", "💰", AccentGreen, "remaining",  Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            // ── Spending by Category bars ─────────────────────────────────────
            val catData = categories.map { cat ->
                cat to thisMonth.filter { it.categoryId == cat.id }.sumOf { it.amount }
            }.filter { it.second > 0 }.sortedByDescending { it.second }

            if (catData.isNotEmpty()) {
                GlassCard {
                    Text("Spending by Category", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(16.dp))
                    catData.forEach { (cat, spent) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${cat.icon} ${cat.name}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("$sym${"%,.0f".format(spent)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = parseColor(cat.color))
                        }
                        Spacer(Modifier.height(6.dp))
                        BudgetProgressBar(if (cat.monthlyLimit > 0) (spent / cat.monthlyLimit) * 100 else 0.0, parseColor(cat.color))
                        Spacer(Modifier.height(10.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // ── 6-month Vico bar chart ────────────────────────────────────────
            if (monthlySpent.any { it > 0 }) {
                GlassCard {
                    Text("6-Month Spending Trend", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("How much you spent each month", fontSize = 12.sp, color = TextMuted)
                    Spacer(Modifier.height(16.dp))
                    // remember{} is required here: Vico's CartesianChartModelProducer must be
                    // a stable, persistent instance across recompositions — data goes in via
                    // runTransaction(), never by constructing a new producer. Without remember,
                    // any unrelated state change on this screen (e.g. the AI Analysis button
                    // toggling aiLoading/aiInsight) triggers a recomposition that used to hand
                    // CartesianChartHost a brand-new producer and crash the app.
                    val model = remember { CartesianChartModelProducer() }
                    LaunchedEffect(monthlySpent) {
                        model.runTransaction { columnSeries { series(monthlySpent) } }
                    }
                    CartesianChartHost(
                        chart = rememberCartesianChart(
                            rememberColumnCartesianLayer(
                                columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                                    rememberLineComponent(
                                        color = AccentGreen,
                                        thickness = 20.dp,
                                        shape = Shape.rounded(20)
                                    )
                                )
                            ),
                            startAxis = rememberStartAxis(label = rememberAxisLabelComponent(color = TextMuted)),
                            bottomAxis = rememberBottomAxis(
                                label       = rememberAxisLabelComponent(color = TextMuted),
                                valueFormatter = { value, _, _ -> monthLabels.getOrElse(value.toInt()) { "" } }
                            ),
                        ),
                        modelProducer = model,
                        modifier      = Modifier.fillMaxWidth().height(200.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            // ── Day of week breakdown ─────────────────────────────────────────
            val dayNames  = listOf("Sun","Mon","Tue","Wed","Thu","Fri","Sat")
            val dayTotals = dayNames.mapIndexed { idx, name ->
                name to thisMonth.filter { java.time.LocalDate.parse(it.date).dayOfWeek.value % 7 == idx }.sumOf { it.amount }
            }
            val maxDay = dayTotals.maxOfOrNull { it.second } ?: 1.0

            GlassCard {
                Text("Spending by Day of Week", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    dayTotals.forEach { (day, amt) ->
                        val pct    = if (maxDay > 0) amt / maxDay else 0.0
                        val isMax  = amt == maxDay && amt > 0
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Text("$sym${"%,.0f".format(amt)}", fontSize = 8.sp, color = if (isMax) DangerRed else TextMuted)
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier.width(28.dp).height((100 * pct.coerceAtLeast(0.02)).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (isMax) DangerRed else AccentGreen.copy(0.8f))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(day, fontSize = 10.sp, color = if (isMax) DangerRed else TextMuted, fontWeight = if (isMax) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Top spending days ─────────────────────────────────────────────
            val topDays = thisMonth.groupBy { it.date }
                .mapValues { (_, exps) -> exps.sumOf { it.amount } }
                .entries.sortedByDescending { it.value }.take(5)

            if (topDays.isNotEmpty()) {
                GlassCard {
                    Text("Top Spending Days", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(14.dp))
                    val maxAmt = topDays.first().value
                    topDays.forEachIndexed { i, (date, amt) ->
                        val medal = listOf("🥇","🥈","🥉","▪️","▪️")[i]
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$medal ${LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE, MMM d"))}", fontSize = 13.sp)
                            Text("$sym${"%,.0f".format(amt)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (i == 0) DangerRed else TextPrimary)
                        }
                        Spacer(Modifier.height(6.dp))
                        BudgetProgressBar((amt / maxAmt) * 100, if (i == 0) DangerRed else AccentGreen)
                        Spacer(Modifier.height(10.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}