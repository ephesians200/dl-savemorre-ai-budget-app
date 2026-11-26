package com.datalink.savemorre.ui.screens.auth

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datalink.savemorre.data.repository.SaveMorreRepository
import com.datalink.savemorre.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onNavigateToMain: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val scale     by animateFloatAsState(targetValue = 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "scale")
    val logoScale = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        delay(1400)
        if (SaveMorreRepository.isLoggedIn()) onNavigateToMain() else onNavigateToLogin()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentAlignment = Alignment.Center
    ) {
        // Background glow
        Box(
            modifier = Modifier
                .size(400.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.radialGradient(listOf(AccentGlow, BgDark)))
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Logo icon
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .size(96.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(AccentGreen, AccentDim))),
                contentAlignment = Alignment.Center
            ) {
                Text("💰", fontSize = 46.sp)
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "SaveMorre",
                fontWeight = FontWeight.ExtraBold,
                fontSize   = 32.sp,
                color      = TextPrimary,
                modifier   = Modifier.scale(logoScale.value)
            )
            Text(
                "DL AI Budget App",
                fontWeight = FontWeight.Medium,
                fontSize   = 14.sp,
                color      = TextSecondary,
                modifier   = Modifier.padding(top = 4.dp)
            )
            Text(
                "Datalink Institute of Business & Technology",
                fontSize = 10.sp,
                color    = TextMuted,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(Modifier.height(48.dp))

            // Loading dots
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { i ->
                    val infiniteTransition = rememberInfiniteTransition(label = "dot$i")
                    val alpha by infiniteTransition.animateFloat(
                        initialValue    = 0.3f,
                        targetValue     = 1f,
                        animationSpec   = infiniteRepeatable(tween(600), RepeatMode.Reverse, initialStartOffset = StartOffset(i * 200)),
                        label           = "dot_alpha_$i"
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(AccentGreen.copy(alpha = alpha))
                    )
                }
            }
        }
    }
}
