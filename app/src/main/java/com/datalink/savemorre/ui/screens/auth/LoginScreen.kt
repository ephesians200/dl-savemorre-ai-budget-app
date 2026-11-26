package com.datalink.savemorre.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datalink.savemorre.data.repository.SaveMorreRepository
import com.datalink.savemorre.ui.components.*
import com.datalink.savemorre.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToSignup: () -> Unit
) {
    var email       by remember { mutableStateOf("") }
    var password    by remember { mutableStateOf("") }
    var showPass    by remember { mutableStateOf(false) }
    var loading     by remember { mutableStateOf(false) }
    var error       by remember { mutableStateOf("") }
    val scope       = rememberCoroutineScope()

    Box(
        modifier = Modifier.fillMaxSize().background(BgDark),
        contentAlignment = Alignment.Center
    ) {
        // Background glow
        Box(
            modifier = Modifier.size(500.dp).offset(y = (-100).dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.radialGradient(listOf(AccentGlow, BgDark)))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(40.dp))

            // Logo
            Box(
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(AccentGreen, AccentDim))),
                contentAlignment = Alignment.Center
            ) { Text("💰", fontSize = 34.sp) }

            Spacer(Modifier.height(20.dp))
            Text("Welcome back", fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = TextPrimary)
            Text("Sign in to your SaveMorre account", fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(top = 6.dp))

            Spacer(Modifier.height(36.dp))

            // Form card
            Column(
                modifier = Modifier.clip(RoundedCornerShape(20.dp))
                    .background(BgCard)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarkTextField(value = email, onValueChange = { email = it }, label = "Email address")

                OutlinedTextField(
                    value         = password,
                    onValueChange = { password = it },
                    label         = { Text("Password", color = TextMuted, fontSize = 13.sp) },
                    modifier      = Modifier.fillMaxWidth(),
                    singleLine    = true,
                    shape         = RoundedCornerShape(12.dp),
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions      = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon  = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null, tint = TextMuted)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGreen, unfocusedBorderColor = BorderColor,
                        focusedLabelColor  = AccentGreen, unfocusedLabelColor  = TextMuted,
                        cursorColor = AccentGreen, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                    )
                )

                if (error.isNotEmpty()) {
                    Text(error, color = DangerRed, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .background(DangerRed.copy(0.1f)).padding(10.dp).fillMaxWidth())
                }

                Spacer(Modifier.height(4.dp))

                PrimaryButton(text = "Sign In", loading = loading, onClick = {
                    if (email.isBlank() || password.isBlank()) { error = "Please fill in all fields"; return@PrimaryButton }
                    scope.launch {
                        loading = true; error = ""
                        SaveMorreRepository.signIn(email.trim(), password)
                            .onSuccess  { onLoginSuccess() }
                            .onFailure  { error = it.message ?: "Sign in failed. Check your email and password." }
                        loading = false
                    }
                })
            }

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("Don't have an account?  ", fontSize = 14.sp, color = TextSecondary)
                TextButton(onClick = onNavigateToSignup) {
                    Text("Sign up free", fontWeight = FontWeight.Bold, color = AccentGreen, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
