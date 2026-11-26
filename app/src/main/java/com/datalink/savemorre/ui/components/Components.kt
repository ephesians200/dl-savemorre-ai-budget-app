package com.datalink.savemorre.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.window.Dialog
import com.datalink.savemorre.ui.theme.*

// ── Glass Card ────────────────────────────────────────────────────────────────
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = Modifier
        .clip(RoundedCornerShape(16.dp))
        .background(BgCard)
        .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
        .padding(16.dp)
        .then(modifier)

    if (onClick != null) {
        Column(modifier = base.clickable { onClick() }, content = content)
    } else {
        Column(modifier = base, content = content)
    }
}

// ── Stat Card ─────────────────────────────────────────────────────────────────
@Composable
fun StatCard(
    label: String,
    value: String,
    icon: String,
    valueColor: Color = AccentGreen,
    subLabel: String = "",
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Text(icon, fontSize = 22.sp)
        Spacer(Modifier.height(10.dp))
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = valueColor)
        Text(label, fontSize = 11.sp, color = TextSecondary, modifier = Modifier.padding(top = 4.dp))
        if (subLabel.isNotEmpty()) {
            Text(subLabel, fontSize = 10.sp, color = TextMuted, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

// ── Progress Bar ──────────────────────────────────────────────────────────────
@Composable
fun BudgetProgressBar(
    percentage: Double,
    color: Color = AccentGreen,
    modifier: Modifier = Modifier
) {
    val animPct by animateFloatAsState(
        targetValue = percentage.toFloat().coerceIn(0f, 100f),
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(BorderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animPct / 100f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(color)
        )
    }
}

// ── Primary Button ────────────────────────────────────────────────────────────
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    Button(
        onClick    = onClick,
        enabled    = enabled && !loading,
        modifier   = modifier.fillMaxWidth().height(52.dp),
        shape      = RoundedCornerShape(12.dp),
        colors     = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color.Black),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color    = Color.Black,
                strokeWidth = 2.dp
            )
        } else {
            Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

// ── Ghost Button ──────────────────────────────────────────────────────────────
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick    = onClick,
        modifier   = modifier.fillMaxWidth().height(52.dp),
        shape      = RoundedCornerShape(12.dp),
        border     = BorderStroke(1.dp, BorderColor),
        colors     = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
    ) {
        Text(text, fontWeight = FontWeight.Medium, fontSize = 15.sp)
    }
}

// ── Styled TextField ──────────────────────────────────────────────────────────
@Composable
fun DarkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value         = value,
        onValueChange = onValueChange,
        label         = { Text(label, color = TextMuted, fontSize = 13.sp) },
        modifier      = modifier.fillMaxWidth(),
        singleLine    = singleLine,
        shape         = RoundedCornerShape(12.dp),
        trailingIcon  = trailingIcon,
        colors        = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = AccentGreen,
            unfocusedBorderColor = BorderColor,
            focusedLabelColor    = AccentGreen,
            unfocusedLabelColor  = TextMuted,
            cursorColor          = AccentGreen,
            focusedTextColor     = TextPrimary,
            unfocusedTextColor   = TextPrimary,
        )
    )
}

// ── Section Header ────────────────────────────────────────────────────────────
@Composable
fun SectionHeader(title: String, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        action?.invoke()
    }
}

// ── App Modal / Bottom Sheet Dialog ──────────────────────────────────────────
@Composable
fun AppDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(BgCard)
                .border(1.dp, BorderColor, RoundedCornerShape(20.dp))
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                IconButton(onClick = onDismiss) {
                    Text("✕", color = TextSecondary, fontSize = 18.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

// ── Category Budget Row ───────────────────────────────────────────────────────
@Composable
fun CategoryBudgetRow(
    icon: String,
    name: String,
    spent: Double,
    limit: Double,
    symbol: String,
    color: Color,
    onClick: () -> Unit = {}
) {
    val pct = if (limit > 0) (spent / limit) * 100 else 0.0
    val barColor = when {
        pct > 90 -> DangerRed
        pct > 70 -> WarningAmber
        else     -> color
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(color.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) { Text(icon, fontSize = 20.sp) }
                Column {
                    Text(name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Limit: $symbol${"%,.0f".format(limit)}", fontSize = 11.sp, color = TextMuted)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$symbol${"%,.0f".format(spent)}", fontWeight = FontWeight.Bold, color = barColor, fontSize = 15.sp)
                val remaining = limit - spent
                Text(
                    if (remaining < 0) "Over by $symbol${"%,.0f".format(-remaining)}"
                    else "$symbol${"%,.0f".format(remaining)} left",
                    fontSize = 11.sp,
                    color    = if (remaining < 0) DangerRed else TextMuted
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        BudgetProgressBar(pct, barColor)
    }
}

// ── Empty State ───────────────────────────────────────────────────────────────
@Composable
fun EmptyState(icon: String, title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 52.sp)
        Spacer(Modifier.height(16.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, fontSize = 13.sp, color = TextSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            action()
        }
    }
}

// ── Logo Header ───────────────────────────────────────────────────────────────
@Composable
fun LogoHeader(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(AccentGreen, AccentDim))),
            contentAlignment = Alignment.Center
        ) { Text("💰", fontSize = 18.sp) }
        Column {
            Text("SaveMorre", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = TextPrimary)
            Text("DL AI Budget App", fontSize = 9.sp, color = TextMuted)
        }
    }
}

// ── Animated counter ──────────────────────────────────────────────────────────
@Composable
fun AnimatedCounter(
    targetValue: Double,
    prefix: String = "",
    suffix: String = "",
    color: Color = AccentGreen,
    fontSize: androidx.compose.ui.unit.TextUnit = 24.sp
) {
    val animValue by animateFloatAsState(
        targetValue    = targetValue.toFloat(),
        animationSpec  = tween(1000, easing = FastOutSlowInEasing),
        label          = "counter"
    )
    Text(
        text       = "$prefix${"%,.0f".format(animValue)}$suffix",
        fontWeight = FontWeight.ExtraBold,
        fontSize   = fontSize,
        color      = color
    )
}
