package com.nadinee.snowglobe

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

@Composable
fun SnowGlobeScreen(
    modifier: Modifier = Modifier,
) {
    val snowfallState = rememberSnowfallAnimation()
    val musicPlayer = rememberMusicBoxPlayer()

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
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SnowGlobeCanvas(snowfallState = snowfallState)

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Нажмите, встряхните или покрутите шар",
                color = Color(0xFFC1C7CE),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.4.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(hintAlpha),
            )

            Spacer(modifier = Modifier.height(14.dp))

            MusicToggleButton(
                isPlaying = musicPlayer.isPlaying,
                onClick = { musicPlayer.toggle() },
            )
        }
    }
}

@Composable
private fun MusicToggleButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val accentColor = if (isPlaying) Color(0xFFF0BD81) else Color(0xFFC1C7CE)
    val containerColor = if (isPlaying) Color(0xFF1F2A36) else Color(0xFF1A1C1E)
    val borderColor = if (isPlaying) Color(0x66F0BD81) else Color(0xFF41474D)

    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = accentColor,
        ),
        border = BorderStroke(1.dp, borderColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = Modifier.height(44.dp),
    ) {
        MusicNoteIcon(
            isPlaying = isPlaying,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isPlaying) "Музыка вкл" else "Включить музыку",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MusicNoteIcon(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val stemPath = Path().apply {
            moveTo(w * 0.38f, h * 0.72f)
            lineTo(w * 0.38f, h * 0.22f)
            lineTo(w * 0.80f, h * 0.14f)
            lineTo(w * 0.80f, h * 0.62f)
        }
        drawPath(path = stemPath, color = tint, style = stroke)

        drawCircle(
            color = tint,
            radius = w * 0.13f,
            center = Offset(w * 0.27f, h * 0.75f),
        )
        drawCircle(
            color = tint,
            radius = w * 0.13f,
            center = Offset(w * 0.69f, h * 0.65f),
        )

        if (!isPlaying) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.18f),
                end = Offset(w * 0.86f, h * 0.86f),
                strokeWidth = w * 0.11f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SnowGlobeScreenPreview() {
    SnowGlobeScreen()
}
