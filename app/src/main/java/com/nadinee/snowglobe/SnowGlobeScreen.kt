package com.nadinee.snowglobe

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SnowGlobeScreen(
    modifier: Modifier = Modifier,
) {
    val snowfallState = rememberSnowfallAnimation()
    val musicPlayer = rememberMusicBoxPlayer()
    var warmLight by rememberSaveable { mutableFloatStateOf(0.65f) }
    var lastNonZeroLight by rememberSaveable { mutableFloatStateOf(0.65f) }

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
        // Радиальный ночной фон, тёплый отблеск подсветки и фоновые звёзды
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

            if (warmLight > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFF0BD81).copy(alpha = 0.16f * warmLight),
                            0.5f to Color(0xFFE87A24).copy(alpha = 0.06f * warmLight),
                            1.0f to Color.Transparent,
                        ),
                        center = center,
                        radius = radius * 0.65f,
                    ),
                    radius = radius * 0.65f,
                    center = center,
                )
            }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SnowGlobeCanvas(
                snowfallState = snowfallState,
                warmLight = warmLight,
            )

            Spacer(modifier = Modifier.height(12.dp))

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

            Spacer(modifier = Modifier.height(12.dp))

            WarmLightControl(
                warmLight = warmLight,
                onWarmLightChange = { value ->
                    val clamped = value.coerceIn(0f, 1f)
                    if (clamped > 0.02f) {
                        lastNonZeroLight = clamped
                    }
                    warmLight = clamped
                },
                onQuickToggle = {
                    if (warmLight > 0.02f) {
                        lastNonZeroLight = warmLight
                        warmLight = 0f
                    } else {
                        warmLight = if (lastNonZeroLight > 0.05f) lastNonZeroLight else 0.65f
                    }
                },
            )

            Spacer(modifier = Modifier.height(12.dp))

            MusicToggleButton(
                isPlaying = musicPlayer.isPlaying,
                onClick = { musicPlayer.toggle() },
            )
        }
    }
}

@Composable
private fun WarmLightControl(
    warmLight: Float,
    onWarmLightChange: (Float) -> Unit,
    onQuickToggle: () -> Unit,
) {
    val isLit = warmLight > 0.01f
    val accentColor = if (isLit) Color(0xFFF0BD81) else Color(0xFFC1C7CE)
    val containerColor = if (isLit) Color(0xEB1D2228) else Color(0xFF1A1C1E)
    val borderColor = if (isLit) Color(0x59F0BD81) else Color(0xFF41474D)
    val lightPercent = (warmLight * 100f).roundToInt()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .widthIn(max = 280.dp)
            .fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onQuickToggle)
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WarmLampIcon(
                        isLit = isLit,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Тёплый свет",
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = if (isLit) "$lightPercent%" else "Выкл",
                    color = if (isLit) accentColor else Color(0x99C1C7CE),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Slider(
                value = warmLight,
                onValueChange = onWarmLightChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFFE1B0),
                    activeTrackColor = Color(0xFFF0BD81),
                    inactiveTrackColor = Color(0xFF2D333A),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
            )
        }
    }
}

@Composable
private fun WarmLampIcon(
    isLit: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.11f

        // Колба лампочки
        drawCircle(
            color = tint,
            radius = w * 0.24f,
            center = Offset(w * 0.5f, h * 0.44f),
            style = Stroke(width = strokeWidth),
        )

        // Цоколь
        drawLine(
            color = tint,
            start = Offset(w * 0.40f, h * 0.78f),
            end = Offset(w * 0.60f, h * 0.78f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.44f, h * 0.90f),
            end = Offset(w * 0.56f, h * 0.90f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )

        if (isLit) {
            // Лучи тёплого света
            val rayAngles = listOf(-150f, -90f, -30f)
            for (deg in rayAngles) {
                val rad = deg * PI.toFloat() / 180f
                val startR = w * 0.34f
                val endR = w * 0.47f
                drawLine(
                    color = tint,
                    start = Offset(w * 0.5f + cos(rad) * startR, h * 0.44f + sin(rad) * startR),
                    end = Offset(w * 0.5f + cos(rad) * endR, h * 0.44f + sin(rad) * endR),
                    strokeWidth = strokeWidth * 0.9f,
                    cap = StrokeCap.Round,
                )
            }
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
