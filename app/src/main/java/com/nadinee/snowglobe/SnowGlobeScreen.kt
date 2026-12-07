package com.nadinee.snowglobe

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

@Composable
fun SnowGlobeScreen(
    modifier: Modifier = Modifier,
) {
    val snowfallState = rememberSnowfallAnimation()
    val hintAlpha by animateFloatAsState(
        targetValue = if (snowfallState.isBurstActive) 0.35f else 0.75f,
        animationSpec = tween(durationMillis = 350),
        label = "TapHintAlpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0C0E10)),
        contentAlignment = Alignment.Center,
    ) {
        // Радиальный ночной фон и фоновые звёзды
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.42f)
            val radius = max(size.width, size.height) * 0.75f

            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF172738),
                        0.55f to Color(0xFF111416),
                        1.0f to Color(0xFF0C0E10),
                    ),
                    center = center,
                    radius = radius,
                ),
            )

            val ambientStars = listOf(
                Triple(Offset(size.width * 0.18f, size.height * 0.10f), 2.dp.toPx(), Color(0x66C9E6FF)),
                Triple(Offset(size.width * 0.78f, size.height * 0.16f), 2.dp.toPx(), Color(0x47A1CCED)),
                Triple(Offset(size.width * 0.12f, size.height * 0.25f), 1.dp.toPx(), Color(0x66C9E6FF)),
                Triple(Offset(size.width * 0.86f, size.height * 0.22f), 2.dp.toPx(), Color(0x3DF0BD81)),
                Triple(Offset(size.width * 0.16f, size.height * 0.82f), 1.dp.toPx(), Color(0x66A1CCED)),
                Triple(Offset(size.width * 0.81f, size.height * 0.78f), 2.dp.toPx(), Color(0x33C9E6FF)),
            )
            for ((pos, starRadius, starColor) in ambientStars) {
                drawCircle(color = starColor, radius = starRadius, center = pos)
            }
        }

        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SnowGlobeCanvas(snowfallState = snowfallState)

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Нажмите или встряхните шар",
                color = Color(0xFFC1C7CE),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.4.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(hintAlpha),
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SnowGlobeScreenPreview() {
    SnowGlobeScreen()
}
