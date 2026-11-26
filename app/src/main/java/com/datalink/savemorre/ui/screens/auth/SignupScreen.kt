package com.datalink.savemorre.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datalink.savemorre.data.models.CURRENCIES
import com.datalink.savemorre.data.repository.SaveMorreRepository
import com.datalink.savemorre.ui.components.*
import com.datalink.savemorre.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignupScreen(
    onSignupSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var fullName    by remember { mutableStateOf("") }
    var email       by remember { mutableStateOf("") }
    var password    by remember { mutableStateOf("") }
    var currency    by remember { mutableStateOf("GHS") }
    var loading     by remember { mutableStateOf(false) }
    var error       by remember { mutableStateOf("") }
    var expanded    by remember { mutableStateOf(false) }
    val scope       = rememberCoroutineScope()

    Box(
        modifier = Modifier.fillMaxSize().background(BgDark),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(500.dp).offset(y = (-80).dp).clip(RoundedCornerShape(50))
            .background(Brush.radialGradient(listOf(AccentGlow, BgDark))))

        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))

            Box(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(AccentGreen, AccentDim))),
                contentAlignment = Alignment.Center
            ) { Text("💰", fontSize = 30.sp) }

            Spacer(Modifier.height(16.dp))
            Text("Create your account", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = TextPrimary)
            Text("Free forever. No credit card needed.", fontSize = 13.sp, color = TextSecondary, modifier = Modifier.padding(top = 4.dp))

            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(BgCard).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarkTextField(value = fullName, onValueChange = { fullName = it }, label = "Full Name")
                DarkTextField(value = email,    onValueChange = { email    = it }, label = "Email address")
                DarkTextField(value = password, onValueChange = { password = it }, label = "Password (min 6 chars)")

                // Currency dropdown
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value         = CURRENCIES.find { it.code == currency }?.let { "${it.symbol} ${it.name} (${it.code})" } ?: currency,
                        onValueChange = {},
                        readOnly      = true,
                        label         = { Text("Currency", color = TextMuted, fontSize = 13.sp) },
                        modifier      = Modifier.fillMaxWidth().menuAnchor(),
                        shape         = RoundedCornerShape(12.dp),
                        trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        colors        = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGreen, unfocusedBorderColor = BorderColor,
                            focusedLabelColor  = AccentGreen, unfocusedLabelColor  = TextMuted,
                            focusedTextColor   = TextPrimary, unfocusedTextColor   = TextPrimary,
                        )
                    )
                    ExposedDropdownMenu(
                        expanded         = expanded,
                        onDismissRequest = { expanded = false },
                        modifier         = Modifier.background(BgCard)
                    ) {
                        CURRENCIES.forEach { c ->
                            DropdownMenuItem(
                                text    = { Text("${c.symbol} ${c.name} (${c.code})", color = TextPrimary, fontSize = 14.sp) },
                                onClick = { currency = c.code; expanded = false }
                            )
                        }
                    }
                }

                if (error.isNotEmpty()) {
                    Text(error, color = DangerRed, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(DangerRed.copy(0.1f)).padding(10.dp).fillMaxWidth())
                }

                Spacer(Modifier.height(4.dp))

                PrimaryButton(text = "Create Account", loading = loading, onClick = {
                    if (fullName.isBlank() || email.isBlank() || password.isBlank()) { error = "Please fill in all fields"; return@PrimaryButton }
                    if (password.length < 6) { error = "Password must be at least 6 characters"; return@PrimaryButton }
                    scope.launch {
                        loading = true; error = ""
                        SaveMorreRepository.signUp(fullName.trim(), email.trim(), password)
                            .onSuccess {
                                SaveMorreRepository.updateProfile(fullName.trim(), currency)
                                onSignupSuccess()
                            }
                            .onFailure { error = it.message ?: "Sign up failed. Try a different email." }
                        loading = false
                    }
                })
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("Already have an account?  ", fontSize = 14.sp, color = TextSecondary)
                TextButton(onClick = onNavigateToLogin) {
                    Text("Sign in", fontWeight = FontWeight.Bold, color = AccentGreen, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
