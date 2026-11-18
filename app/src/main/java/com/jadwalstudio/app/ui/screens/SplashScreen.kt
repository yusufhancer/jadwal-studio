package com.jadwalstudio.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jadwalstudio.app.R
import com.jadwalstudio.app.ui.theme.BgCream
import com.jadwalstudio.app.ui.theme.JadwalStudioTheme
import com.jadwalstudio.app.ui.theme.LoraFontFamily
import com.jadwalstudio.app.ui.theme.PlusJakartaFontFamily
import com.jadwalstudio.app.ui.theme.TextDark
import com.jadwalstudio.app.ui.theme.TextSubtitle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SplashScreen(
    onTimeout: () -> Unit
) {
    val logoScale = remember { Animatable(0.65f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoOffsetY = remember { Animatable(48f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(28f) }

    LaunchedEffect(Unit) {
        // Beri jeda singkat agar window Android siap menggambar frame pertama animasi masuk
        delay(120L)
        val easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

        val logoFade = launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 600, easing = easing))
        }
        val logoZoom = launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        val logoRise = launch {
            logoOffsetY.animateTo(0f, tween(durationMillis = 650, easing = easing))
        }

        delay(240L)
        val titleFade = launch {
            textAlpha.animateTo(1f, tween(durationMillis = 550, easing = easing))
        }
        val titleRise = launch {
            textOffsetY.animateTo(0f, tween(durationMillis = 550, easing = easing))
        }

        logoFade.join()
        logoZoom.join()
        logoRise.join()
        titleFade.join()
        titleRise.join()

        delay(1500L)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Logo Jadwal Studio",
                modifier = Modifier
                    .size(260.dp)
                    .offset { IntOffset(0, logoOffsetY.value.roundToInt()) }
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(0, textOffsetY.value.roundToInt()) }
                    .alpha(textAlpha.value)
            ) {
                Text(
                    text = "JadwalStudio",
                    color = TextDark,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily,
                    letterSpacing = 0.2.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Merencanakan, Mempelajari, Berkembang",
                    color = TextSubtitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = PlusJakartaFontFamily
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SplashScreenPreview() {
    JadwalStudioTheme {
        SplashScreen(onTimeout = {})
    }
}
