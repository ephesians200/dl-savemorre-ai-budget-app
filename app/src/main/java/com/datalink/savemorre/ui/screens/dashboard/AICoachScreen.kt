package com.datalink.savemorre.ui.screens.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datalink.savemorre.data.api.GroqApiException
import com.datalink.savemorre.data.api.GroqClient
import com.datalink.savemorre.data.api.GroqMessage
import com.datalink.savemorre.data.models.*
import com.datalink.savemorre.data.repository.SaveMorreRepository
import com.datalink.savemorre.ui.components.DarkTextField
import com.datalink.savemorre.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private data class ChatMsg(val role: String, val content: String)

private val SUGGESTIONS = listOf(
    "Summarise my spending this month",
    "Which category am I overspending in?",
    "Can I afford to eat out this weekend?",
    "How much have I spent on food?",
    "Give me 3 tips to save more",
    "Am I on track to stay within budget?",
    "Compare my top 3 spending categories",
)

@Composable
fun AICoachScreen() {
    var messages    by remember { mutableStateOf<List<ChatMsg>>(emptyList()) }
    var input       by remember { mutableStateOf("") }
    var loading     by remember { mutableStateOf(false) }
    var context     by remember { mutableStateOf("") }
    var profile     by remember { mutableStateOf<UserProfile?>(null) }
    val listState   = rememberLazyListState()
    val scope       = rememberCoroutineScope()
    val today       = LocalDate.now()

    LaunchedEffect(Unit) {
        scope.launch {
            profile    = SaveMorreRepository.getProfile()
            val cats   = SaveMorreRepository.getCategories()
            val exps   = SaveMorreRepository.getExpensesForMonth(today.format(DateTimeFormatter.ofPattern("yyyy-MM")))
            val curr   = profile?.currency ?: "GHS"
            val sym    = currencySymbol(curr)
            val totalBudget = cats.sumOf { it.monthlyLimit }
            val totalSpent  = exps.sumOf { it.amount }
            val catBreakdown = cats.joinToString("\n") { cat ->
                val spent = exps.filter { it.categoryId == cat.id }.sumOf { it.amount }
                val pct   = if (cat.monthlyLimit > 0) (spent / cat.monthlyLimit * 100).toInt() else 0
                "- ${cat.icon} ${cat.name}: $sym${"%,.0f".format(spent)} of $sym${"%,.0f".format(cat.monthlyLimit)} ($pct%)"
            }
            context = """
USER FINANCIAL DATA — ${today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))}
Currency: $curr ($sym)
Total Monthly Budget: $sym${"%,.0f".format(totalBudget)}
Total Spent This Month: $sym${"%,.0f".format(totalSpent)}
Remaining: $sym${"%,.0f".format(totalBudget - totalSpent)}
Budget Used: ${if (totalBudget > 0) ((totalSpent / totalBudget) * 100).toInt() else 0}%

CATEGORY BREAKDOWN:
${catBreakdown.ifEmpty { "No categories set up yet." }}

Today: ${today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d yyyy"))}
            """.trimIndent()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val systemPrompt = """You are SaveMorre's AI Budget Coach — a friendly, sharp, and practical financial advisor for a Ghanaian user.
You have access to the user's real financial data below. Give specific, data-driven advice.
$context

GUIDELINES:
- Be conversational but concise. Use bullet points for lists.
- Always reference their actual numbers.
- If they're overspending, be honest but constructive.
- Keep responses under 200 words unless a breakdown is needed.
- Use the user's currency symbol from their data.
- Never make up data."""

    Column(Modifier.fillMaxSize().background(BgDark)) {

        // ── Header ────────────────────────────────────────────────────────────
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(AccentGreen, AccentDim))),
                    contentAlignment = Alignment.Center
                ) { Text("🤖", fontSize = 22.sp) }
                Column {
                    Text("AI Budget Coach", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = TextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(AccentGreen))
                        Text("Powered by Groq · llama-3.3-70b", fontSize = 11.sp, color = TextSecondary)
                    }
                }
            }
        }

        HorizontalDivider(color = BorderColor, thickness = 1.dp)

        // ── Chat messages ─────────────────────────────────────────────────────
        LazyColumn(
            state           = listState,
            modifier        = Modifier.weight(1f).padding(horizontal = 14.dp),
            contentPadding  = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(24.dp))
                        Text("🤖", fontSize = 52.sp)
                        Spacer(Modifier.height(14.dp))
                        Text("Your AI Financial Coach", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text("I know your budgets, expenses & goals.\nAsk me anything.", fontSize = 13.sp, color = TextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 20.sp)
                        Spacer(Modifier.height(24.dp))
                        // Suggestion chips
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SUGGESTIONS.forEach { suggestion ->
                                Surface(
                                    onClick = {
                                        scope.launch {
                                            val userMsg = ChatMsg("user", suggestion)
                                            messages = messages + userMsg
                                            loading  = true
                                            try {
                                                val reply = GroqClient.chat(systemPrompt, messages.map { GroqMessage(it.role, it.content) })
                                                messages = messages + ChatMsg("assistant", reply)
                                            } catch (e: GroqApiException) {
                                                messages = messages + ChatMsg("assistant", "⚠️ ${e.message}")
                                            } catch (e: Exception) {
                                                messages = messages + ChatMsg("assistant", "⚠️ Something went wrong. Please try again.")
                                            } finally {
                                                loading  = false
                                            }
                                        }
                                    },
                                    shape  = RoundedCornerShape(10.dp),
                                    color  = BgCard,
                                    border = BorderStroke(1.dp, BorderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(suggestion, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }
                    }
                }
            }

            items(messages) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    if (!isUser) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(BorderLight), contentAlignment = Alignment.Center) {
                            Text("🤖", fontSize = 16.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart    = if (isUser) 16.dp else 4.dp,
                                    topEnd      = if (isUser) 4.dp else 16.dp,
                                    bottomStart = 16.dp,
                                    bottomEnd   = 16.dp,
                                )
                            )
                            .background(if (isUser) AccentGreen else BgCard)
                            .border(if (!isUser) 1.dp else 0.dp, BorderColor,
                                RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                            .padding(12.dp, 10.dp)
                    ) {
                        Text(
                            msg.content,
                            fontSize   = 14.sp,
                            color      = if (isUser) androidx.compose.ui.graphics.Color.Black else TextPrimary,
                            lineHeight = 21.sp
                        )
                    }
                    if (isUser) {
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(32.dp).clip(CircleShape).background(AccentGreen), contentAlignment = Alignment.Center) {
                            Text("👤", fontSize = 16.sp)
                        }
                    }
                }
            }

            // Typing indicator
            if (loading) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(BorderLight), contentAlignment = Alignment.Center) {
                            Text("🤖", fontSize = 16.sp)
                        }
                        Row(
                            modifier = Modifier.clip(RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp))
                                .background(BgCard).border(1.dp, BorderColor, RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp)).padding(14.dp, 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) { i ->
                                val inf = rememberInfiniteTransition(label = "dot$i")
                                val dy by inf.animateFloat(0f, -6f, infiniteRepeatable(tween(500), RepeatMode.Reverse, StartOffset(i * 160)), label = "dy$i")
                                Box(Modifier.size(7.dp).offset(y = dy.dp).clip(CircleShape).background(AccentGreen))
                            }
                        }
                    }
                }
            }
        }

        // ── Input bar ─────────────────────────────────────────────────────────
        HorizontalDivider(color = BorderColor, thickness = 1.dp)
        Row(
            modifier = Modifier.background(BgCard).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value         = input,
                onValueChange = { input = it },
                placeholder   = { Text("Ask about your finances...", color = TextMuted, fontSize = 13.sp) },
                modifier      = Modifier.weight(1f),
                shape         = RoundedCornerShape(14.dp),
                maxLines      = 4,
                colors        = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentGreen, unfocusedBorderColor = BorderColor,
                    focusedTextColor   = TextPrimary, unfocusedTextColor   = TextPrimary,
                    cursorColor        = AccentGreen,
                )
            )
            IconButton(
                onClick  = {
                    val text = input.trim()
                    if (text.isEmpty() || loading) return@IconButton
                    input = ""
                    scope.launch {
                        val userMsg = ChatMsg("user", text)
                        messages = messages + userMsg
                        loading  = true
                        try {
                            val reply = GroqClient.chat(systemPrompt, messages.map { GroqMessage(it.role, it.content) })
                            messages = messages + ChatMsg("assistant", reply)
                        } catch (e: GroqApiException) {
                            messages = messages + ChatMsg("assistant", "⚠️ ${e.message}")
                        } catch (e: Exception) {
                            messages = messages + ChatMsg("assistant", "⚠️ Something went wrong. Please try again.")
                        } finally {
                            loading  = false
                        }
                    }
                },
                enabled  = input.isNotBlank() && !loading,
                modifier = Modifier.size(50.dp).clip(CircleShape)
                    .background(if (input.isNotBlank() && !loading) AccentGreen else BorderColor)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = if (input.isNotBlank() && !loading) androidx.compose.ui.graphics.Color.Black else TextMuted, modifier = Modifier.size(20.dp))
            }
        }
    }
}