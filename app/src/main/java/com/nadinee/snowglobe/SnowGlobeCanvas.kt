package com.nadinee.snowglobe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val W = SnowParticle.LOGICAL_WIDTH
private const val H = SnowParticle.LOGICAL_HEIGHT
private const val CX = SnowParticle.DOME_CENTER_X
private const val CY = SnowParticle.DOME_CENTER_Y
private const val DOME_RADIUS = SnowParticle.DOME_RADIUS

private enum class ScenePropType {
    TREE,
    BACK_TREE_WITH_LANTERN,
    SNOWMAN,
}

private data class ProjectedProp(
    val type: ScenePropType,
    val screenX: Float,
    val screenY: Float,
    val rz: Float,
    val scale: Float,
)

@Composable
fun SnowGlobeCanvas(
    snowfallState: SnowfallState,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .aspectRatio(W / H)
            .semantics {
                role = Role.Button
                contentDescription = "Снежный шар. Нажмите, встряхните или покрутите его."
                onClick {
                    snowfallState.triggerBurst()
                    true
                }
            }
            .pointerInput(snowfallState) {
                val touchSlop = viewConfiguration.touchSlop
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val scaleX = W / size.width.toFloat()
                        val scaleY = H / size.height.toFloat()
                        val startPx = down.position.x * scaleX
                        val startPy = down.position.y * scaleY

                        val distFromDome = hypot(startPx - CX, startPy - CY)
                        val inPedestal = startPy >= CY + DOME_RADIUS * 0.65f &&
                                startPy <= H - 40f &&
                                abs(startPx - CX) <= 230f

                        if (distFromDome > DOME_RADIUS + 24f && !inPedestal) {
                            continue
                        }

                        var totalDragX = 0f
                        var totalDragY = 0f
                        var isDragging = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (!change.pressed) {
                                if (isDragging) {
                                    snowfallState.onSpinEnd()
                                } else {
                                    snowfallState.triggerBurst()
                                }
                                break
                            }

                            val delta = change.positionChange()
                            totalDragX += delta.x
                            totalDragY += delta.y

                            if (!isDragging && hypot(totalDragX, totalDragY) > touchSlop) {
                                isDragging = true
                            }

                            if (isDragging) {
                                change.consume()
                                snowfallState.onSpinDrag(
                                    deltaPixelsX = delta.x,
                                    canvasWidthPx = size.width.toFloat(),
                                )
                            }
                        }
                    }
                }
            },
    ) {
        snowfallState.frameTick

        val scale = min(size.width / W, size.height / H)
        val offsetX = (size.width - W * scale) / 2f
        val offsetY = (size.height - H * scale) / 2f

        val yaw = snowfallState.yawRadians
        val cosYaw = cos(yaw)
        val sinYaw = sin(yaw)

        withTransform({
            translate(left = offsetX, top = offsetY)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            rotate(degrees = snowfallState.rollDegrees, pivot = Offset(CX, CY))
        }) {
            drawOuterGlow()
            drawPedestalShadow()

            val domeClipPath = Path().apply {
                addOval(Rect(CX - DOME_RADIUS, CY - DOME_RADIUS, CX + DOME_RADIUS, CY + DOME_RADIUS))
            }

            clipPath(domeClipPath) {
                drawDomeInteriorBackground(sinYaw = sinYaw)
                drawSnowGround(sinYaw = sinYaw)

                // Проецируем и сортируем объекты по глубине rz, чтобы при повороте они заходили друг за друга
                val props = listOf(
                    projectProp(ScenePropType.TREE, lx = -132f, lz = 18f, baseScale = 0.92f, cosYaw = cosYaw, sinYaw = sinYaw),
                    projectProp(ScenePropType.TREE, lx = 128f, lz = -8f, baseScale = 0.84f, cosYaw = cosYaw, sinYaw = sinYaw),
                    projectProp(ScenePropType.BACK_TREE_WITH_LANTERN, lx = 0f, lz = -125f, baseScale = 0.72f, cosYaw = cosYaw, sinYaw = sinYaw),
                    projectProp(ScenePropType.SNOWMAN, lx = -4f, lz = 16f, baseScale = 1.0f, cosYaw = cosYaw, sinYaw = sinYaw),
                ).sortedBy { it.rz }

                for (prop in props) {
                    when (prop.type) {
                        ScenePropType.TREE -> drawChristmasTree(
                            tx = prop.screenX,
                            ty = prop.screenY + 12f * prop.scale,
                            treeScale = prop.scale,
                        )
                        ScenePropType.BACK_TREE_WITH_LANTERN -> drawBackTreeAndLantern(
                            tx = prop.screenX,
                            ty = prop.screenY + 10f * prop.scale,
                            treeScale = prop.scale,
                        )
                        ScenePropType.SNOWMAN -> drawSnowman(
                            sx = prop.screenX,
                            sy = prop.screenY,
                            snowmanScale = prop.scale,
                            facingCos = cosYaw,
                            facingSin = sinYaw,
                        )
                    }
                }

                drawSnowParticles(
                    particles = snowfallState.particles,
                    intensity = snowfallState.burstIntensity.value,
                )
            }

            drawGlassDomeOverlay(shimmerAlpha = snowfallState.glassShimmer.value)
            drawPedestal(cosYaw = cosYaw, sinYaw = sinYaw)
        }
    }
}

private fun projectProp(
    type: ScenePropType,
    lx: Float,
    lz: Float,
    baseScale: Float,
    cosYaw: Float,
    sinYaw: Float,
): ProjectedProp {
    val rx = lx * cosYaw + lz * sinYaw
    val rz = -lx * sinYaw + lz * cosYaw
    val persp = (1f + rz / 680f).coerceIn(0.78f, 1.20f)
    return ProjectedProp(
        type = type,
        screenX = CX + rx,
        screenY = CY + 88f + (rz / 135f) * 14f,
        rz = rz,
        scale = baseScale * persp,
    )
}

private fun DrawScope.drawOuterGlow() {
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0x29A1CCED),
                0.55f to Color(0x14A1CCED),
                1.0f to Color.Transparent,
            ),
            center = Offset(CX, CY),
            radius = DOME_RADIUS + 75f,
        ),
        radius = DOME_RADIUS + 75f,
        center = Offset(CX, CY),
    )
}

private fun DrawScope.drawPedestalShadow() {
    withTransform({
        translate(left = CX, top = 782f)
        scale(scaleX = 1f, scaleY = 32f / 230f, pivot = Offset.Zero)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xA6000000),
                    0.6f to Color(0x40000000),
                    1.0f to Color.Transparent,
                ),
                center = Offset.Zero,
                radius = 230f,
            ),
            radius = 230f,
            center = Offset.Zero,
        )
    }
}

private fun DrawScope.drawDomeInteriorBackground(sinYaw: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF223B54),
                0.55f to Color(0xFF132436),
                1.0f to Color(0xFF0B1622),
            ),
            center = Offset(CX - 40f + sinYaw * 18f, CY - 80f),
            radius = DOME_RADIUS,
        ),
        radius = DOME_RADIUS,
        center = Offset(CX, CY),
    )

    val shift = sinYaw * 34f
    val stars = listOf(
        Triple(Offset(CX - 135f + shift, CY - 130f), 1.8f, 0.65f),
        Triple(Offset(CX + 120f + shift, CY - 145f), 2.0f, 0.70f),
        Triple(Offset(CX - 45f + shift, CY - 195f), 1.5f, 0.50f),
        Triple(Offset(CX + 55f + shift, CY - 175f), 1.4f, 0.55f),
        Triple(Offset(CX - 175f + shift, CY - 45f), 1.6f, 0.45f),
        Triple(Offset(CX + 180f + shift, CY - 55f), 1.7f, 0.50f),
    )
    for ((pos, radius, alpha) in stars) {
        drawCircle(
            color = Color(0xFFC9E6FF).copy(alpha = alpha),
            radius = radius,
            center = pos,
        )
    }
}

private fun DrawScope.drawSnowGround(sinYaw: Float) {
    val parallax = sinYaw * 24f

    val backHill = Path().apply {
        moveTo(CX - DOME_RADIUS - 10f, CY + 116f)
        quadraticTo(CX - 115f + parallax * 0.6f, CY + 68f, CX + parallax * 0.4f, CY + 96f)
        quadraticTo(CX + 130f + parallax * 0.6f, CY + 122f, CX + DOME_RADIUS + 10f, CY + 86f)
        lineTo(CX + DOME_RADIUS + 10f, CY + DOME_RADIUS + 10f)
        lineTo(CX - DOME_RADIUS - 10f, CY + DOME_RADIUS + 10f)
        close()
    }
    drawPath(path = backHill, color = Color(0xFFC9E0F5))

    val midHill = Path().apply {
        moveTo(CX - DOME_RADIUS - 10f, CY + 132f)
        quadraticTo(CX - 55f + parallax, CY + 94f, CX + 75f + parallax * 0.8f, CY + 112f)
        quadraticTo(CX + 175f + parallax, CY + 124f, CX + DOME_RADIUS + 10f, CY + 104f)
        lineTo(CX + DOME_RADIUS + 10f, CY + DOME_RADIUS + 10f)
        lineTo(CX - DOME_RADIUS - 10f, CY + DOME_RADIUS + 10f)
        close()
    }
    drawPath(path = midHill, color = Color(0xFFE3F2FD))

    val frontSnow = Path().apply {
        moveTo(CX - DOME_RADIUS - 10f, CY + 138f)
        quadraticTo(CX - 90f - parallax * 0.8f, CY + 102f, CX + 15f - parallax * 0.6f, CY + 118f)
        quadraticTo(CX + 140f - parallax * 0.8f, CY + 136f, CX + DOME_RADIUS + 10f, CY + 114f)
        lineTo(CX + DOME_RADIUS + 10f, CY + DOME_RADIUS + 10f)
        lineTo(CX - DOME_RADIUS - 10f, CY + DOME_RADIUS + 10f)
        close()
    }
    drawPath(
        path = frontSnow,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFF7FBFF),
                0.55f to Color(0xFFDCEEFB),
                1.0f to Color(0xFFA9CCE8),
            ),
            startY = CY + 90f,
            endY = CY + DOME_RADIUS,
        ),
    )

    val sparkles = listOf(
        Offset(CX - 145f - parallax * 0.5f, CY + 146f) to 2.2f,
        Offset(CX - 78f - parallax * 0.5f, CY + 132f) to 1.8f,
        Offset(CX + 62f - parallax * 0.5f, CY + 142f) to 2.4f,
        Offset(CX + 138f - parallax * 0.5f, CY + 156f) to 1.9f,
        Offset(CX - 30f - parallax * 0.5f, CY + 166f) to 2.0f,
        Offset(CX + 105f - parallax * 0.5f, CY + 174f) to 1.7f,
    )
    for ((pos, r) in sparkles) {
        drawCircle(color = Color.White.copy(alpha = 0.8f), radius = r, center = pos)
    }
}

private fun DrawScope.drawChristmasTree(tx: Float, ty: Float, treeScale: Float) {
    withTransform({
        translate(left = tx, top = ty)
        scale(scaleX = treeScale, scaleY = treeScale, pivot = Offset.Zero)
    }) {
        drawRect(
            color = Color(0xFF4E3422),
            topLeft = Offset(-10f, 0f),
            size = Size(20f, 28f),
        )

        val tiers = listOf(
            Triple(-12f, 72f, 68f) to Color(0xFF15322B),
            Triple(-52f, 58f, 60f) to Color(0xFF1B4338),
            Triple(-88f, 42f, 52f) to Color(0xFF225445),
        )

        for ((geom, color) in tiers) {
            val (y, w, h) = geom
            val tierPath = Path().apply {
                moveTo(0f, y - h)
                lineTo(-w, y)
                quadraticTo(0f, y + 10f, w, y)
                close()
            }
            drawPath(path = tierPath, color = color)

            val snowCap = Path().apply {
                moveTo(0f, y - h)
                lineTo(-w * 0.42f, y - h + h * 0.42f)
                quadraticTo(0f, y - h + h * 0.50f, w * 0.42f, y - h + h * 0.42f)
                close()
            }
            drawPath(path = snowCap, color = Color(0xEBF2FAFF))
        }

        drawCircle(
            color = Color(0xFFF0BD81),
            radius = 6f,
            center = Offset(0f, -143f),
        )

        val ornaments = listOf(
            Offset(-22f, -28f) to Color(0xFFF0BD81),
            Offset(24f, -22f) to Color(0xFFE87A24),
            Offset(-14f, -68f) to Color(0xFFE87A24),
            Offset(16f, -64f) to Color(0xFFF0BD81),
        )
        for ((pos, color) in ornaments) {
            drawCircle(color = color, radius = 3.8f, center = pos)
        }
    }
}

private fun DrawScope.drawBackTreeAndLantern(tx: Float, ty: Float, treeScale: Float) {
    drawChristmasTree(tx = tx - 20f * treeScale, ty = ty, treeScale = treeScale)

    // Уютный тёплый фонарик на обратной стороне зимней композиции
    withTransform({
        translate(left = tx + 42f * treeScale, top = ty + 8f * treeScale)
        scale(scaleX = treeScale, scaleY = treeScale, pivot = Offset.Zero)
    }) {
        // Тёплое свечение фонаря
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0x88F0BD81),
                    0.5f to Color(0x33E87A24),
                    1.0f to Color.Transparent,
                ),
                center = Offset(0f, -38f),
                radius = 48f,
            ),
            radius = 48f,
            center = Offset(0f, -38f),
        )
        // Столбик
        drawRect(
            color = Color(0xFF2E2218),
            topLeft = Offset(-3.5f, -30f),
            size = Size(7f, 44f),
        )
        // Плафон фонаря
        drawRoundRect(
            color = Color(0xFFF0BD81),
            topLeft = Offset(-9f, -48f),
            size = Size(18f, 18f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = Color(0xFF1E242B),
            topLeft = Offset(-12f, -52f),
            size = Size(24f, 6f),
            cornerRadius = CornerRadius(3f, 3f),
        )
    }
}

private fun DrawScope.drawSnowman(
    sx: Float,
    sy: Float,
    snowmanScale: Float,
    facingCos: Float,
    facingSin: Float,
) {
    withTransform({
        translate(left = sx, top = sy)
        scale(scaleX = snowmanScale, scaleY = snowmanScale, pivot = Offset.Zero)
    }) {
        drawOval(
            color = Color(0x7382A8C9),
            topLeft = Offset(-54f, 48f),
            size = Size(108f, 28f),
        )

        fun drawSnowSphere(x: Float, y: Float, r: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White,
                        0.72f to Color(0xFFEAF4FC),
                        1.0f to Color(0xFFBDD8EE),
                    ),
                    center = Offset(x - r * 0.32f, y - r * 0.32f),
                    radius = r,
                ),
                radius = r,
                center = Offset(x, y),
            )
        }

        drawSnowSphere(0f, 14f, 48f)
        drawSnowSphere(0f, -48f, 36f)
        drawSnowSphere(0f, -100f, 26f)

        // Руки-веточки
        val stickColor = Color(0xFF5B3E28)
        drawLine(stickColor, Offset(-32f, -52f), Offset(-68f, -76f), strokeWidth = 4.5f, cap = StrokeCap.Round)
        drawLine(stickColor, Offset(-54f, -67f), Offset(-62f, -82f), strokeWidth = 4.5f, cap = StrokeCap.Round)
        drawLine(stickColor, Offset(32f, -52f), Offset(68f, -72f), strokeWidth = 4.5f, cap = StrokeCap.Round)
        drawLine(stickColor, Offset(54f, -64f), Offset(64f, -78f), strokeWidth = 4.5f, cap = StrokeCap.Round)

        // Шарф
        val scarfColor = Color(0xFFB83A2D)
        drawRoundRect(
            color = scarfColor,
            topLeft = Offset(-24f, -78f),
            size = Size(48f, 12f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        val scarfTailX = (8f * facingCos - 14f * facingSin).coerceIn(-20f, 12f)
        drawRoundRect(
            color = scarfColor,
            topLeft = Offset(scarfTailX, -74f),
            size = Size(13f, 30f),
            cornerRadius = CornerRadius(5f, 5f),
        )

        // Лицевые детали и пуговицы видны, когда снеговик повёрнут к зрителю
        if (facingCos > -0.15f) {
            val frontSpread = max(0.25f, facingCos)
            val faceOffsetX = facingSin * 13f
            val torsoOffsetX = facingSin * 15f

            val buttonColor = Color(0xFF1E252B)
            for (by in listOf(-44f, -26f, -8f)) {
                drawCircle(color = buttonColor, radius = 3.6f, center = Offset(torsoOffsetX, by))
            }

            val eyeColor = Color(0xFF1A2026)
            drawCircle(
                color = eyeColor,
                radius = 3.1f,
                center = Offset(faceOffsetX - 9f * frontSpread, -106f),
            )
            drawCircle(
                color = eyeColor,
                radius = 3.1f,
                center = Offset(faceOffsetX + 9f * frontSpread, -106f),
            )

            val smilePoints = listOf(
                Offset(faceOffsetX - 9f * frontSpread, -92f),
                Offset(faceOffsetX - 4f * frontSpread, -89f),
                Offset(faceOffsetX + 4f * frontSpread, -89f),
                Offset(faceOffsetX + 9f * frontSpread, -92f),
            )
            for (pt in smilePoints) {
                drawCircle(color = eyeColor, radius = 1.8f, center = pt)
            }

            val noseTipX = faceOffsetX + facingCos * 23f + facingSin * 6f
            val carrotPath = Path().apply {
                moveTo(faceOffsetX, -101f)
                lineTo(noseTipX, -96f)
                lineTo(faceOffsetX, -93f)
                close()
            }
            drawPath(path = carrotPath, color = Color(0xFFE87A24))
        }

        // Цилиндр с золотой лентой
        val hatColor = Color(0xFF1E242B)
        drawRoundRect(
            color = hatColor,
            topLeft = Offset(-26f, -124f),
            size = Size(52f, 7f),
            cornerRadius = CornerRadius(3.5f, 3.5f),
        )
        drawRoundRect(
            color = hatColor,
            topLeft = Offset(-17f, -152f),
            size = Size(34f, 30f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRect(
            color = Color(0xFFF0BD81),
            topLeft = Offset(-17f, -130f),
            size = Size(34f, 5f),
        )
    }
}

private fun DrawScope.drawSnowParticles(
    particles: List<SnowParticle>,
    intensity: Float,
) {
    for (i in particles.indices) {
        val p = particles[i]
        val depthScale = 0.85f + (p.z + 1f) * 0.16f
        val r = p.radius * depthScale
        val alpha = min(1f, (p.alpha + intensity * 0.15f) * (0.75f + (p.z + 1f) * 0.16f))
        if (p.depth >= 0.72f || p.z > 0.45f) {
            drawCircle(
                color = Color(0xFFF4FAFF).copy(alpha = alpha * 0.22f),
                radius = r * 1.75f,
                center = Offset(p.x, p.y),
            )
        }
        drawCircle(
            color = Color(0xFFF4FAFF).copy(alpha = alpha),
            radius = r,
            center = Offset(p.x, p.y),
        )
    }
}

private fun DrawScope.drawGlassDomeOverlay(shimmerAlpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.72f to Color.Transparent,
                0.85f to Color(0x14A1CCED),
                1.0f to Color(0x47C9E6FF),
            ),
            center = Offset(CX, CY),
            radius = DOME_RADIUS,
        ),
        radius = DOME_RADIUS,
        center = Offset(CX, CY),
    )

    val highlightRadius = DOME_RADIUS - 22f
    drawArc(
        color = Color(0xFFEBF7FF).copy(alpha = 0.42f + shimmerAlpha * 0.35f),
        startAngle = 201.6f,
        sweepAngle = 46.8f,
        useCenter = false,
        topLeft = Offset(CX - highlightRadius, CY - highlightRadius),
        size = Size(highlightRadius * 2f, highlightRadius * 2f),
        style = Stroke(width = 10f, cap = StrokeCap.Round),
    )

    val innerRadius = DOME_RADIUS - 38f
    drawArc(
        color = Color.White.copy(alpha = 0.55f),
        startAngle = 208.8f,
        sweepAngle = 21.6f,
        useCenter = false,
        topLeft = Offset(CX - innerRadius, CY - innerRadius),
        size = Size(innerRadius * 2f, innerRadius * 2f),
        style = Stroke(width = 3.5f, cap = StrokeCap.Round),
    )

    val bounceRadius = DOME_RADIUS - 18f
    drawArc(
        color = Color(0x3DA1CCED),
        startAngle = 25.2f,
        sweepAngle = 32.4f,
        useCenter = false,
        topLeft = Offset(CX - bounceRadius, CY - bounceRadius),
        size = Size(bounceRadius * 2f, bounceRadius * 2f),
        style = Stroke(width = 5f, cap = StrokeCap.Round),
    )

    drawCircle(
        color = Color(0xFFC9E6FF).copy(alpha = 0.55f + shimmerAlpha * 0.35f),
        radius = DOME_RADIUS,
        center = Offset(CX, CY),
        style = Stroke(width = 3f),
    )
}

private fun DrawScope.drawPedestal(cosYaw: Float, sinYaw: Float) {
    val topY = CY + DOME_RADIUS - 44f

    val collarBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFF6B481B),
            0.28f to Color(0xFFD2A269),
            0.50f to Color(0xFFF0BD81),
            0.75f to Color(0xFFB58851),
            1.0f to Color(0xFF583A13),
        ),
        startX = CX - 190f,
        endX = CX + 190f,
    )

    drawRoundRect(
        brush = collarBrush,
        topLeft = Offset(CX - 178f, topY),
        size = Size(356f, 28f),
        cornerRadius = CornerRadius(14f, 14f),
    )

    val bodyPath = Path().apply {
        moveTo(CX - 168f, topY + 26f)
        lineTo(CX + 168f, topY + 26f)
        quadraticTo(CX + 194f, topY + 78f, CX + 216f, topY + 120f)
        lineTo(CX - 216f, topY + 120f)
        quadraticTo(CX - 194f, topY + 78f, CX - 168f, topY + 26f)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF1C1612),
                0.22f to Color(0xFF3C2D20),
                0.48f to Color(0xFF543F2B),
                0.78f to Color(0xFF2E2218),
                1.0f to Color(0xFF14100D),
            ),
            startX = CX - 210f,
            endX = CX + 210f,
        ),
    )

    drawRoundRect(
        brush = collarBrush,
        topLeft = Offset(CX - 224f, topY + 116f),
        size = Size(448f, 22f),
        cornerRadius = CornerRadius(11f, 11f),
    )

    // Декоративная табличка вращается вместе с подставкой
    if (cosYaw > -0.1f) {
        val plaqueWidth = 132f * max(0.18f, cosYaw)
        val plaqueCenterX = CX + sinYaw * 82f
        val plaqueLeft = plaqueCenterX - plaqueWidth / 2f

        drawRoundRect(
            color = Color(0xFF241A12),
            topLeft = Offset(plaqueLeft, topY + 56f),
            size = Size(plaqueWidth, 34f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
            color = Color(0xFFD2A269),
            topLeft = Offset(plaqueLeft, topY + 56f),
            size = Size(plaqueWidth, 34f),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2f),
        )

        val filigreeColor = Color(0xFFF0BD81)
        drawCircle(color = filigreeColor, radius = 3.5f, center = Offset(plaqueCenterX, topY + 73f))
        if (plaqueWidth > 68f) {
            val sideOffset = 34f * max(0.18f, cosYaw)
            drawCircle(color = filigreeColor, radius = 2f, center = Offset(plaqueCenterX - sideOffset, topY + 73f))
            drawCircle(color = filigreeColor, radius = 2f, center = Offset(plaqueCenterX + sideOffset, topY + 73f))
        }
    }
}
