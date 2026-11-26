package com.datalink.savemorre.ui.screens.dashboard

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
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
import java.time.format.DateTimeFormatter

@Composable
fun ExpensesScreen() {
    var expenses    by remember { mutableStateOf<List<Expense>>(emptyList()) }
    var categories  by remember { mutableStateOf<List<BudgetCategory>>(emptyList()) }
    var profile     by remember { mutableStateOf<UserProfile?>(null) }
    var search      by remember { mutableStateOf("") }
    var filterCatId by remember { mutableStateOf("") }
    var yearMonth   by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))) }
    var loading     by remember { mutableStateOf(true) }
    var showAdd     by remember { mutableStateOf(false) }
    val scope       = rememberCoroutineScope()
    val sym         = currencySymbol(profile?.currency ?: "GHS")

    fun reload() { scope.launch {
        loading    = true
        profile    = SaveMorreRepository.getProfile()
        categories = SaveMorreRepository.getCategories()
        expenses   = SaveMorreRepository.getExpensesForMonth(yearMonth)
        loading    = false
    }}

    LaunchedEffect(yearMonth) { reload() }

    val filtered = expenses.filter { exp ->
        (search.isEmpty() || exp.description.contains(search, ignoreCase = true)) &&
        (filterCatId.isEmpty() || exp.categoryId == filterCatId)
    }
    val total = filtered.sumOf { it.amount }

    Column(modifier = Modifier.fillMaxSize().background(BgDark)) {
        // ── Header ────────────────────────────────────────────────────────────
        Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Expenses", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = TextPrimary)
                    Text("${filtered.size} transactions · $sym${"%,.0f".format(total)}", fontSize = 13.sp, color = TextSecondary)
                }
                Button(onClick = { showAdd = true }, shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = androidx.compose.ui.graphics.Color.Black)) {
                    Text("＋ Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Search bar
            OutlinedTextField(
                value         = search,
                onValueChange = { search = it },
                placeholder   = { Text("Search expenses...", color = TextMuted, fontSize = 13.sp) },
                leadingIcon   = { Icon(Icons.Default.Search, null, tint = TextMuted) },
                modifier      = Modifier.fillMaxWidth(),
                shape         = RoundedCornerShape(12.dp),
                singleLine    = true,
                colors        = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = BorderColor, focusedBorderColor = AccentGreen,
                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = AccentGreen,
                )
            )

            Spacer(Modifier.height(10.dp))

            // Month picker + category filter chips
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Month buttons
                (0..4).map { i ->
                    LocalDate.now().minusMonths(i.toLong()).format(DateTimeFormatter.ofPattern("yyyy-MM"))
                }.forEach { ym ->
                    val label = LocalDate.parse("$ym-01").format(DateTimeFormatter.ofPattern("MMM yy"))
                    FilterChip(
                        selected = yearMonth == ym,
                        onClick  = { yearMonth = ym },
                        label    = { Text(label, fontSize = 11.sp) },
                        colors   = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentGreen.copy(0.2f), selectedLabelColor = AccentGreen),
                        border   = FilterChipDefaults.filterChipBorder(enabled = true, selected = yearMonth == ym,
                            selectedBorderColor = AccentGreen.copy(0.4f), borderColor = BorderColor)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Category filter
            if (categories.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filterCatId.isEmpty(), onClick = { filterCatId = "" },
                        label = { Text("All", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentGreen.copy(0.2f), selectedLabelColor = AccentGreen),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = filterCatId.isEmpty(), selectedBorderColor = AccentGreen.copy(0.4f), borderColor = BorderColor))
                    categories.forEach { cat ->
                        FilterChip(selected = filterCatId == cat.id, onClick = { filterCatId = if (filterCatId == cat.id) "" else cat.id },
                            label = { Text("${cat.icon} ${cat.name}", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentGreen.copy(0.2f), selectedLabelColor = AccentGreen),
                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = filterCatId == cat.id, selectedBorderColor = AccentGreen.copy(0.4f), borderColor = BorderColor))
                    }
                }
            }
        }

        // ── List ──────────────────────────────────────────────────────────────
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentGreen)
            }
        } else if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState("💸", "No expenses found", "Try adjusting your search or add a new expense")
            }
        } else {
            LazyColumn(
                modifier            = Modifier.fillMaxSize(),
                contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filtered, key = { it.id }) { exp ->
                    val cat = categories.find { it.id == exp.categoryId }
                    SwipeToDeleteExpenseRow(
                        expense  = exp,
                        category = cat,
                        sym      = sym,
                        onDelete = {
                            scope.launch {
                                SaveMorreRepository.deleteExpense(exp.id)
                                expenses = expenses.filter { it.id != exp.id }
                            }
                        }
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showAdd) AddExpenseDialog(categories = categories, sym = sym, expenses = expenses, onDismiss = { showAdd = false }, onSaved = { showAdd = false; reload() })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteExpenseRow(
    expense: Expense,
    category: BudgetCategory?,
    sym: String,
    onDelete: () -> Unit
) {
    var showConfirm by remember { mutableStateOf(false) }
    val confirmScope = rememberCoroutineScope()
    val dismissState = rememberSwipeToDismissBoxState(
        // Never let the swipe itself confirm the delete — just surface the
        // confirmation dialog and snap the row back until the user decides.
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) showConfirm = true
            false
        }
    )

    if (showConfirm) {
        AppDialog(title = "Delete expense?", onDismiss = {
            showConfirm = false
            confirmScope.launch { dismissState.reset() }
        }) {
            Text(
                "This will permanently delete \"${expense.description}\" ($sym${"%,.0f".format(expense.amount)}). This can't be undone.",
                color = TextSecondary, fontSize = 13.sp
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Cancel", onClick = {
                    showConfirm = false
                    confirmScope.launch { dismissState.reset() }
                }, modifier = Modifier.weight(1f))
                Button(
                    onClick = { showConfirm = false; onDelete() },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = androidx.compose.ui.graphics.Color.White)
                ) { Text("Delete", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            }
        }
    }

    SwipeToDismissBox(
        state            = dismissState,
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                    .background(DangerRed.copy(0.15f)).padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.Delete, "Delete", tint = DangerRed, modifier = Modifier.size(24.dp))
            }
        },
        enableDismissFromStartToEnd = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(BgCard).border(1.dp, BorderColor, RoundedCornerShape(12.dp)).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                        .background(parseColor(category?.color ?: "#22c55e").copy(0.15f)),
                    contentAlignment = Alignment.Center
                ) { Text(category?.icon ?: "💸", fontSize = 21.sp) }
                Column {
                    Text(expense.description, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
                    Text("${expense.date} · ${category?.name ?: "—"}", fontSize = 11.sp, color = TextMuted)
                }
            }
            Text("-$sym${"%,.0f".format(expense.amount)}", fontWeight = FontWeight.Bold, color = DangerRed, fontSize = 15.sp)
        }
    }
}
