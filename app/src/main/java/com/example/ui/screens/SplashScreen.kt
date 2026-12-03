package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.OwlMascotImage
import com.example.ui.theme.Ink
import com.example.ui.theme.LavenderSplashCenter
import com.example.ui.theme.LavenderSplashEdge
import com.example.ui.theme.SplashSubtitleColor
import com.example.ui.theme.Violet

@Composable
fun SplashScreen(
    onSkip: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "owlFloat")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to LavenderSplashCenter,
                        0.68f to LavenderSplashEdge,
                        1.0f to LavenderSplashEdge
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            OwlMascotImage(
                drawableRes = R.drawable.owl_splash,
                contentDescription = "کاراکتر جغد",
                radialFeather = true,
                modifier = Modifier
                    .size(230.dp)
                    .offset(y = floatOffset.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "جغد",
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                color = Ink
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "حواسش به مخارج ماهانه‌ت هست",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = SplashSubtitleColor
            )

            Spacer(modifier = Modifier.height(24.dp))

            TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("splash_skip_button")
            ) {
                Text(
                    text = "ادامه",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Violet,
                    textDecoration = TextDecoration.Underline
                )
            }
        }
    }
}
