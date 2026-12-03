package com.example.ui.screens

import android.content.Context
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.OwlMascotImage
import com.example.ui.theme.Ink
import com.example.ui.theme.LavenderSplashCenter
import com.example.ui.theme.LavenderSplashEdge
import com.example.ui.theme.SplashSubtitleColor
import kotlin.random.Random

private val SPLASH_TAGLINES = listOf(
    "حواسش به دخل‌وخرج ماهانه‌ت هست",
    "یه نگاه دقیق به بودجه، یه خیال راحت تا آخر ماه",
    "خرج‌های کوچیک امروز، پس‌انداز بزرگ فردا",
    "همراه هوشمندت برای حساب‌وکتاب شخصی و گروهی",
    "بیدار می‌مونه تا بودجه‌ت از دستت در نره",
    "شفافیت مالی یعنی آرامش بیشتر در طول ماه",
    "هر تومن برنامه‌ریزی‌شده، یه قدم به هدفت نزدیک‌تره",
    "دخل‌وخرج مشترک و شخصی، همه در یک نگاه ساده",
    "با جغد، آخر ماه هیچ غافلگیری‌ای در کار نیست",
    "مدیریت هوشمند هزینه‌ها؛ ساده، آنلاین و همیشه همراهت"
)

private const val PREFS_SPLASH = "joghd_splash_prefs"
private const val KEY_LAST_TAGLINE_INDEX = "last_tagline_index"

@Composable
fun SplashScreen() {
    val context = LocalContext.current

    val tagline = remember {
        val prefs = context.getSharedPreferences(PREFS_SPLASH, Context.MODE_PRIVATE)
        val lastIdx = prefs.getInt(KEY_LAST_TAGLINE_INDEX, -1)
        val candidates = SPLASH_TAGLINES.indices.filter { it != lastIdx }
        val nextIdx = candidates[Random.nextInt(candidates.size)]
        prefs.edit().putInt(KEY_LAST_TAGLINE_INDEX, nextIdx).apply()
        SPLASH_TAGLINES[nextIdx]
    }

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
            .padding(horizontal = 28.dp),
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

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "جغد",
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                color = Ink
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = tagline,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 24.sp,
                textAlign = TextAlign.Center,
                color = SplashSubtitleColor,
                modifier = Modifier.testTag("splash_tagline_text")
            )
        }
    }
}
