package com.nadinee.snowglobe

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

internal fun DrawScope.drawVillageBackdrop(
    cx: Float,
    cy: Float,
    domeRadius: Float,
    sinYaw: Float,
    warmLight: Float,
) {
    val parallax = sinYaw * 24f

    // Силуэты альпийских гор на горизонте
    val mtnTopColor = if (warmLight > 0.2f) Color(0xFF22364C) else Color(0xFF2C4763)
    val mtnPath = Path().apply {
        moveTo(cx - domeRadius - 10f, cy + 45f)
        lineTo(cx - 210f + parallax * 0.45f, cy - 42f)
        lineTo(cx - 125f + parallax * 0.45f, cy + 8f)
        lineTo(cx - 30f + parallax * 0.45f, cy - 78f)
        lineTo(cx + 68f + parallax * 0.45f, cy - 12f)
        lineTo(cx + 155f + parallax * 0.45f, cy - 58f)
        lineTo(cx + domeRadius + 10f, cy + 35f)
        lineTo(cx + domeRadius + 10f, cy + domeRadius)
        lineTo(cx - domeRadius - 10f, cy + domeRadius)
        close()
    }
    drawPath(
        path = mtnPath,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to mtnTopColor,
                1.0f to Color(0xFF182A3D),
            ),
            startY = cy - 110f,
            endY = cy + 40f,
        ),
    )

    // Снежные гребни гор
    val ridge1 = Path().apply {
        moveTo(cx - 30f + parallax * 0.45f, cy - 78f)
        lineTo(cx - 56f + parallax * 0.45f, cy - 35f)
        lineTo(cx - 24f + parallax * 0.45f, cy - 45f)
        lineTo(cx + 8f + parallax * 0.45f, cy - 32f)
        close()
    }
    val ridge2 = Path().apply {
        moveTo(cx + 155f + parallax * 0.45f, cy - 58f)
        lineTo(cx + 128f + parallax * 0.45f, cy - 22f)
        lineTo(cx + 156f + parallax * 0.45f, cy - 30f)
        lineTo(cx + 184f + parallax * 0.45f, cy - 18f)
        close()
    }
    drawPath(path = ridge1, color = Color(0x42C9E6FF))
    drawPath(path = ridge2, color = Color(0x42C9E6FF))

    // Дальний холм
    val hill1 = Path().apply {
        moveTo(cx - domeRadius - 10f, cy + 48f)
        quadraticTo(cx - 140f + parallax * 0.6f, cy + 4f, cx - 10f + parallax * 0.4f, cy + 42f)
        quadraticTo(cx + 130f + parallax * 0.6f, cy + 80f, cx + domeRadius + 10f, cy + 28f)
        lineTo(cx + domeRadius + 10f, cy + domeRadius + 10f)
        lineTo(cx - domeRadius - 10f, cy + domeRadius + 10f)
        close()
    }
    drawPath(
        path = hill1,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(0.0f to Color(0xFFD4E8F8), 1.0f to Color(0xFF9ABCE0)),
            startY = cy + 5f,
            endY = cy + 120f,
        ),
    )

    // Средний холм
    val hill2 = Path().apply {
        moveTo(cx - domeRadius - 10f, cy + 92f)
        quadraticTo(cx - 95f + parallax * 0.8f, cy + 52f, cx + 18f + parallax * 0.5f, cy + 82f)
        quadraticTo(cx + 145f + parallax * 0.8f, cy + 112f, cx + domeRadius + 10f, cy + 76f)
        lineTo(cx + domeRadius + 10f, cy + domeRadius + 10f)
        lineTo(cx - domeRadius - 10f, cy + domeRadius + 10f)
        close()
    }
    drawPath(
        path = hill2,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(0.0f to Color(0xFFE6F3FD), 1.0f to Color(0xFFB4D1EB)),
            startY = cy + 50f,
            endY = cy + 160f,
        ),
    )

    // Передний склон
    val frontSlope = Path().apply {
        moveTo(cx - domeRadius - 10f, cy + 148f)
        quadraticTo(cx - 95f - parallax * 0.7f, cy + 114f, cx + 10f - parallax * 0.5f, cy + 132f)
        quadraticTo(cx + 130f - parallax * 0.7f, cy + 148f, cx + domeRadius + 10f, cy + 124f)
        lineTo(cx + domeRadius + 10f, cy + domeRadius + 10f)
        lineTo(cx - domeRadius - 10f, cy + domeRadius + 10f)
        close()
    }
    drawPath(
        path = frontSlope,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFF5FBFF),
                0.55f to Color(0xFFDCEEFB),
                1.0f to Color(0xFFA9CCE8),
            ),
            startY = cy + 110f,
            endY = cy + domeRadius,
        ),
    )

    // Извилистая деревенская тропинка
    val trailPath = Path().apply {
        moveTo(cx - 8f - parallax * 0.4f, cy + 122f)
        quadraticTo(cx - 52f - parallax * 0.5f, cy + 185f, cx - 18f - parallax * 0.6f, cy + 258f)
        lineTo(cx + 24f - parallax * 0.6f, cy + 258f)
        quadraticTo(cx - 12f - parallax * 0.5f, cy + 185f, cx + 12f - parallax * 0.4f, cy + 122f)
        close()
    }
    drawPath(path = trailPath, color = Color(0x859BC0E0))

    if (warmLight > 0.01f) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFE4AE).copy(alpha = 0.58f * warmLight),
                    0.45f to Color(0xFFF5BA6C).copy(alpha = 0.28f * warmLight),
                    1.0f to Color.Transparent,
                ),
                center = Offset(cx, cy + 188f),
                radius = 235f,
            ),
            radius = domeRadius,
            center = Offset(cx, cy),
        )
    }
}

internal fun DrawScope.drawCrescentMoon(
    cx: Float,
    cy: Float,
    sinYaw: Float,
    warmLight: Float,
) {
    val mx = cx - 125f + sinYaw * 24f
    val my = cy - 135f
    val moonColor = if (warmLight > 0.25f) Color(0xD9FFE6B2) else Color(0xD9F0E0B4)
    val cutColor = if (warmLight > 0.25f) Color(0xFF0E1926) else Color(0xFF182C40)

    drawCircle(color = moonColor, radius = 22f, center = Offset(mx, my))
    drawCircle(color = cutColor, radius = 20f, center = Offset(mx + 9f, my - 4f))
}

internal fun DrawScope.drawGiftBox3D(
    gx: Float,
    gy: Float,
    w: Float,
    h: Float,
    boxColor: Color,
    ribbonColor: Color,
    giftScale: Float,
    yaw: Float,
) {
    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val halfW = (w * 0.5f) * (0.68f + 0.32f * abs(cosY))
    val sideW = abs(sinY) * (w * 0.34f)

    withTransform({
        translate(left = gx, top = gy)
        scale(scaleX = giftScale, scaleY = giftScale, pivot = Offset.Zero)
    }) {
        drawOval(
            color = Color(0x6B82A8C9),
            topLeft = Offset(-(halfW + sideW * 0.5f + 4f), -3f),
            size = Size((halfW + sideW * 0.5f + 4f) * 2f, 14f),
        )

        drawRoundRect(
            color = boxColor,
            topLeft = Offset(-halfW, -h),
            size = Size(halfW * 2f, h),
            cornerRadius = CornerRadius(4f, 4f),
        )

        if (sideW > 2f) {
            val sideLeft = if (sinY >= 0f) -halfW else halfW - sideW
            drawRoundRect(
                color = Color(0x2E000000),
                topLeft = Offset(sideLeft, -h),
                size = Size(sideW, h),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }

        val ribbonX = sinY * halfW * 0.24f
        drawRect(
            color = ribbonColor,
            topLeft = Offset(ribbonX - 3.5f, -h),
            size = Size(7f, h),
        )
        drawRect(
            color = ribbonColor,
            topLeft = Offset(-halfW, -h * 0.55f - 3.5f),
            size = Size(halfW * 2f, 7f),
        )

        withTransform({
            rotate(degrees = -20f, pivot = Offset(ribbonX - 6f, -h - 3f))
        }) {
            drawOval(
                color = ribbonColor,
                topLeft = Offset(ribbonX - 12.5f, -h - 6.8f),
                size = Size(13f, 7.6f),
            )
        }
        withTransform({
            rotate(degrees = 20f, pivot = Offset(ribbonX + 6f, -h - 3f))
        }) {
            drawOval(
                color = ribbonColor,
                topLeft = Offset(ribbonX - 0.5f, -h - 6.8f),
                size = Size(13f, 7.6f),
            )
        }
    }
}

internal fun DrawScope.drawBunny3D(
    bx: Float,
    by: Float,
    bunnyScale: Float,
    yaw: Float,
) {
    val cosY = cos(yaw)
    val sinY = sin(yaw)

    withTransform({
        translate(left = bx, top = by)
        scale(scaleX = bunnyScale, scaleY = bunnyScale, pivot = Offset.Zero)
    }) {
        drawOval(
            color = Color(0x7382A8C9),
            topLeft = Offset(-24f, 17f),
            size = Size(48f, 14f),
        )

        val tailAngle = yaw + PI.toFloat()
        val tailZ = cos(tailAngle)
        val tailX = 16f * sin(tailAngle)

        fun drawTail() {
            drawCircle(
                color = if (tailZ < 0f) Color(0xFFDCEAF7) else Color.White,
                radius = 8f,
                center = Offset(tailX, 12f),
            )
        }

        if (tailZ < 0f) drawTail()

        drawOval(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White,
                    1.0f to Color(0xFFD6E8F8),
                ),
                center = Offset(-4f, 0f),
                radius = 22f,
            ),
            topLeft = Offset(-18f, -15f),
            size = Size(36f, 42f),
        )

        if (tailZ >= 0f) drawTail()

        val headX = -3f * cosY
        drawCircle(
            color = Color(0xFFF7FBFF),
            radius = 14f,
            center = Offset(headX, -18f),
        )

        val earSpecs = listOf(-0.35f to -8.6f, 0.35f to 6.9f)
            .sortedBy { cos(yaw + it.first) }

        for ((offset, tiltDeg) in earSpecs) {
            val ez = cos(yaw + offset)
            val ex = headX + 7.5f * sin(yaw + offset)
            val earW = 4.6f * (0.65f + 0.35f * abs(ez))

            withTransform({
                rotate(degrees = tiltDeg * cosY, pivot = Offset(ex, -40f))
            }) {
                drawOval(
                    color = if (ez < 0f) Color(0xFFE4F0FB) else Color.White,
                    topLeft = Offset(ex - earW, -54f),
                    size = Size(earW * 2f, 28f),
                )
                if (ez > -0.25f) {
                    val innerW = earW * 0.48f
                    drawOval(
                        color = Color(0xFFF4B6C2),
                        topLeft = Offset(ex - innerW, -47.8f),
                        size = Size(innerW * 2f, 17.6f),
                    )
                }
            }
        }

        for (eyeOffset in listOf(-0.38f, 0.38f)) {
            val ez = cos(yaw + eyeOffset)
            if (ez > 0.08f) {
                val ex = headX + 12.2f * sin(yaw + eyeOffset)
                val rx = 2.2f * ez
                drawOval(
                    color = Color(0xFF1E252B),
                    topLeft = Offset(ex - rx, -22.3f),
                    size = Size(rx * 2f, 4.6f),
                )
            }
        }

        if (cosY > -0.2f) {
            val nx = headX + 13.5f * sinY
            drawCircle(
                color = Color(0xFFE88FA0),
                radius = 2.3f * max(0.45f, abs(cosY)),
                center = Offset(nx, -16f),
            )
        }
    }
}

internal fun DrawScope.drawStreetLantern3D(
    lx: Float,
    ly: Float,
    lanternScale: Float,
    warmLight: Float,
) {
    withTransform({
        translate(left = lx, top = ly)
        scale(scaleX = lanternScale, scaleY = lanternScale, pivot = Offset.Zero)
    }) {
        drawRect(
            color = Color(0xFF2A221D),
            topLeft = Offset(-3f, -46f),
            size = Size(6f, 54f),
        )
        drawRoundRect(
            color = Color(0xFF2A221D),
            topLeft = Offset(-10f, -62f),
            size = Size(20f, 18f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = Color(0xFFFFE29A),
            topLeft = Offset(-6.5f, -59f),
            size = Size(13f, 12f),
            cornerRadius = CornerRadius(2f, 2f),
        )

        val glowR = 30f * (0.78f + 0.32f * warmLight)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xF2FFD682),
                    1.0f to Color.Transparent,
                ),
                center = Offset(0f, -53f),
                radius = glowR,
            ),
            radius = glowR,
            center = Offset(0f, -53f),
        )
    }
}

internal fun DrawScope.drawDecoratedChalet3D(
    hx: Float,
    hy: Float,
    chaletScale: Float,
    yaw: Float,
    elapsedSec: Float,
    warmLight: Float,
    wallTone: Color = Color(0xFFC9B59E),
    timberTone: Color = Color(0xFF473022),
    isHeroDetail: Boolean = true,
) {
    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val frontScale = abs(cosY)
    val sideScale = abs(sinY)

    val halfFrontW = 104f * (0.28f + 0.72f * frontScale)
    val sideDepth = 52f * sideScale
    val totalHalfW = halfFrontW + sideDepth * 0.5f
    val frontShiftX = sinY * sideDepth * 0.45f
    val isFrontVisible = cosY >= -0.05f

    withTransform({
        translate(left = hx, top = hy)
        scale(scaleX = chaletScale, scaleY = chaletScale, pivot = Offset.Zero)
    }) {
        drawOval(
            color = Color(0x5C82A8C9),
            topLeft = Offset(-(totalHalfW + 16f), 11f),
            size = Size((totalHalfW + 16f) * 2f, 30f),
        )

        // Каменный дымоход и анимация дыма
        val chimX = 68f * cosY - 22f * sinY
        drawRect(
            color = Color(0xFF524D4A),
            topLeft = Offset(chimX - 13f, -178f),
            size = Size(26f, 60f),
        )
        drawRoundRect(
            color = Color(0xFFF2F9FF),
            topLeft = Offset(chimX - 17f, -183f),
            size = Size(34f, 9f),
            cornerRadius = CornerRadius(4f, 4f),
        )

        val t = elapsedSec * 1.1f
        val puffCount = if (isHeroDetail) 4 else 3
        for (i in 0 until puffCount) {
            val offset = (t + i * 0.65f) % 2.6f
            val puffY = -194f - offset * 26f
            val puffX = chimX + sin(offset * 2.5f + hx * 0.02f) * 7f
            val puffR = (if (isHeroDetail) 7f else 5.5f) + offset * 3.8f
            val puffA = (0.36f - offset * 0.13f).coerceAtLeast(0f)
            drawCircle(
                color = Color(0xFFDCECF8).copy(alpha = puffA),
                radius = puffR,
                center = Offset(puffX, puffY),
            )
        }

        // Боковая стена при 3D-повороте
        if (sideDepth > 4f) {
            val sideLeft = if (sinY >= 0f) -totalHalfW else totalHalfW - sideDepth
            drawRect(color = Color(0xFF4A4440), topLeft = Offset(sideLeft, -42f), size = Size(sideDepth, 64f))
            drawRect(color = Color(0xFF9D8873), topLeft = Offset(sideLeft, -104f), size = Size(sideDepth, 62f))
            drawRect(color = timberTone, topLeft = Offset(sideLeft, -44f), size = Size(sideDepth, 7f))

            if (sideDepth > 18f) {
                val swx = sideLeft + sideDepth * 0.28f
                val sww = sideDepth * 0.44f
                drawRect(
                    color = Color(0xFFFFD27D).copy(alpha = 0.72f + 0.28f * warmLight),
                    topLeft = Offset(swx, -86f),
                    size = Size(sww, 26f),
                )
                drawRect(
                    color = timberTone,
                    topLeft = Offset(swx, -86f),
                    size = Size(sww, 26f),
                    style = Stroke(width = 2f),
                )
            }
        }

        val faceLeft = frontShiftX - halfFrontW
        val faceW = halfFrontW * 2f

        // Первый каменный этаж
        drawRoundRect(
            color = if (isFrontVisible) Color(0xFF5D5753) else Color(0xFF4E4946),
            topLeft = Offset(faceLeft - 2f, -42f),
            size = Size(faceW + 4f, 64f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        for (sy in listOf(-28f, -14f, 0f)) {
            drawLine(
                color = Color(0x591E1A18),
                start = Offset(faceLeft, sy),
                end = Offset(faceLeft + faceW, sy),
                strokeWidth = 1.5f,
            )
        }

        // Верхний фахверковый фасад
        drawRect(color = wallTone, topLeft = Offset(faceLeft, -104f), size = Size(faceW, 62f))

        val beamW = max(5f, 10f * (0.45f + 0.55f * frontScale))
        drawRect(color = timberTone, topLeft = Offset(faceLeft - 2f, -104f), size = Size(beamW, 64f))
        drawRect(color = timberTone, topLeft = Offset(faceLeft + faceW - beamW + 2f, -104f), size = Size(beamW, 64f))
        drawRect(color = timberTone, topLeft = Offset(frontShiftX - beamW * 0.5f, -104f), size = Size(beamW, 64f))
        drawRect(color = timberTone, topLeft = Offset(faceLeft - 2f, -44f), size = Size(faceW + 4f, 8f))

        if (frontScale > 0.32f) {
            val diagStroke = max(3f, 5.5f * frontScale)
            drawLine(timberTone, Offset(faceLeft + 4f, -44f), Offset(faceLeft + faceW * 0.18f, -102f), strokeWidth = diagStroke)
            drawLine(timberTone, Offset(faceLeft + faceW - 4f, -44f), Offset(faceLeft + faceW * 0.82f, -102f), strokeWidth = diagStroke)
        }

        val winGlowAlpha = (0.28f + 0.24f * warmLight) * (0.5f + 0.5f * frontScale)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFD180).copy(alpha = winGlowAlpha),
                    1.0f to Color.Transparent,
                ),
                center = Offset(frontShiftX, -42f),
                radius = 130f,
            ),
            radius = 130f,
            center = Offset(frontShiftX, -42f),
        )

        val winPaneColor = if (warmLight > 0.2f) Color(0xFFFFE08E) else Color(0xFFFFD27D)
        if (frontScale > 0.24f) {
            val wScale = 0.28f + 0.72f * frontScale
            val winCoords = listOf(
                floatArrayOf(-80f, -88f, 36f, 32f),
                floatArrayOf(44f, -88f, 36f, 32f),
                floatArrayOf(-82f, -26f, 38f, 34f),
                floatArrayOf(44f, -26f, 38f, 34f),
            )
            for (wc in winCoords) {
                val wx = frontShiftX + wc[0] * wScale
                val wy = wc[1]
                val ww = wc[2] * wScale
                val wh = wc[3]
                val shutterW = 7.5f * wScale

                drawRect(color = Color(0xFF382419), topLeft = Offset(wx - shutterW - 1f, wy), size = Size(shutterW, wh))
                drawRect(color = Color(0xFF382419), topLeft = Offset(wx + ww + 1f, wy), size = Size(shutterW, wh))
                drawRect(color = winPaneColor, topLeft = Offset(wx, wy), size = Size(ww, wh))
                drawRect(color = timberTone, topLeft = Offset(wx, wy), size = Size(ww, wh), style = Stroke(width = 2.2f))
                drawLine(timberTone, Offset(wx + ww / 2f, wy), Offset(wx + ww / 2f, wy + wh), strokeWidth = 2.2f)
                drawLine(timberTone, Offset(wx, wy + wh / 2f), Offset(wx + ww, wy + wh / 2f), strokeWidth = 2.2f)
            }
        }

        // Резной деревянный балкон со снегом
        drawRect(color = Color(0xFF4E3422), topLeft = Offset(faceLeft - 6f, -46f), size = Size(faceW + 12f, 7f))
        val balStep = max(9f, 14f * (0.4f + 0.6f * frontScale))
        var bx = faceLeft
        while (bx <= faceLeft + faceW) {
            drawRect(color = Color(0xFF4E3422), topLeft = Offset(bx, -60f), size = Size(3.5f, 14f))
            bx += balStep
        }
        drawRect(color = Color(0xFF4E3422), topLeft = Offset(faceLeft - 6f, -62f), size = Size(faceW + 12f, 4f))
        drawRect(color = Color(0xFFEEF7FF), topLeft = Offset(faceLeft - 6f, -65f), size = Size(faceW + 12f, 3f))

        // Арочная дубовая дверь с рождественским венком
        if (isFrontVisible && frontScale > 0.25f) {
            val doorW = 40f * (0.28f + 0.72f * frontScale)
            val archR = CornerRadius(18f * frontScale, 18f * frontScale)
            val doorPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(frontShiftX - doorW / 2f, -28f, frontShiftX + doorW / 2f, 22f),
                        topLeft = archR,
                        topRight = archR,
                        bottomLeft = CornerRadius.Zero,
                        bottomRight = CornerRadius.Zero,
                    ),
                )
            }
            drawPath(path = doorPath, color = Color(0xFF3E271B))
            drawPath(path = doorPath, color = Color(0xFF2A1A12), style = Stroke(width = 2.5f))

            if (frontScale > 0.4f) {
                val wrx = 10f * frontScale
                drawOval(
                    color = Color(0xFF1F4D3F),
                    topLeft = Offset(frontShiftX - wrx, -16f),
                    size = Size(wrx * 2f, 20f),
                    style = Stroke(width = 5f),
                )
                drawCircle(color = Color(0xFFC93B2B), radius = 3.5f, center = Offset(frontShiftX, 3f))
            }
        }

        // Скатная альпийская крыша и фронтон
        val roofOverhang = 32f * (0.35f + 0.65f * frontScale)
        val roofLeftX = faceLeft - roofOverhang
        val roofRightX = faceLeft + faceW + roofOverhang
        val apexX = frontShiftX

        val roofEaves = Path().apply {
            moveTo(apexX, -196f)
            lineTo(roofLeftX, -98f)
            lineTo(roofLeftX + 12f, -90f)
            lineTo(apexX, -178f)
            lineTo(roofRightX - 12f, -90f)
            lineTo(roofRightX, -98f)
            close()
        }
        drawPath(path = roofEaves, color = Color(0xFF2B1D17))

        val gablePath = Path().apply {
            moveTo(apexX, -178f)
            lineTo(faceLeft, -104f)
            lineTo(faceLeft + faceW, -104f)
            close()
        }
        drawPath(path = gablePath, color = Color(0xFF543A2A))

        val snowRoofPath = Path().apply {
            moveTo(apexX, -202f)
            lineTo(roofLeftX - 4f, -102f)
            quadraticTo((roofLeftX + apexX) * 0.5f, -88f, apexX, -184f)
            quadraticTo((roofRightX + apexX) * 0.5f, -88f, roofRightX + 4f, -102f)
            close()
        }
        drawPath(path = snowRoofPath, color = Color(0xFFF2F9FF))

        if (frontScale > 0.25f) {
            val atticW = 28f * (0.3f + 0.7f * frontScale)
            val atticR = CornerRadius(14f * frontScale, 14f * frontScale)
            val atticPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(apexX - atticW / 2f, -148f, apexX + atticW / 2f, -120f),
                        topLeft = atticR,
                        topRight = atticR,
                        bottomLeft = CornerRadius(2f, 2f),
                        bottomRight = CornerRadius(2f, 2f),
                    ),
                )
            }
            drawPath(path = atticPath, color = winPaneColor)
            drawPath(path = atticPath, color = Color(0xFF3E271B), style = Stroke(width = 2.2f))
        }

        // Мерцающая праздничная гирлянда под крышей
        if (isHeroDetail && frontScale > 0.28f) {
            val lightColors = listOf(Color(0xFFF0BD81), Color(0xFFE87A24), Color(0xFFC93B2B), Color(0xFFA1CCED))
            val pulse = 0.7f + 0.3f * sin(elapsedSec * 4.0f)
            val phaseShift = (elapsedSec * 2f).toInt()
            for (i in -5..5) {
                val lx = apexX + i * 22f * (0.32f + 0.68f * frontScale)
                val ly = -102f - (5 - abs(i)) * 13f
                val color = lightColors[(i + 5) % lightColors.size]
                val alpha = if ((i + phaseShift) % 2 == 0) 1f else pulse
                drawCircle(color = color.copy(alpha = alpha), radius = 4f, center = Offset(lx, ly))
            }
        }
    }
}

internal fun DrawScope.drawSleighAndReindeer3D(
    sx: Float,
    sy: Float,
    sleighScale: Float,
    yaw: Float,
    warmLight: Float,
) {
    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val dir = if (cosY >= 0f) 1f else -1f
    val widthScale = max(0.28f, abs(cosY))

    withTransform({
        translate(left = sx, top = sy + sinY * 4f)
        scale(scaleX = sleighScale * dir * widthScale, scaleY = sleighScale, pivot = Offset.Zero)
    }) {
        drawOval(color = Color(0x7382A8C9), topLeft = Offset(-137f, 10f), size = Size(184f, 24f))
        drawOval(color = Color(0x7382A8C9), topLeft = Offset(69f, 14f), size = Size(92f, 20f))

        // Мешок с подарками
        withTransform({
            rotate(degrees = -8.6f, pivot = Offset(-96f, -34f))
        }) {
            drawOval(color = Color(0xFF2E5E4E), topLeft = Offset(-126f, -66f), size = Size(60f, 64f))
        }
        drawRect(color = Color(0xFFF0BD81), topLeft = Offset(-108f, -62f), size = Size(24f, 6f))

        // Корпус саней
        val sleighPath = Path().apply {
            moveTo(-132f, -32f)
            lineTo(-82f, -32f)
            quadraticTo(-56f, -12f, -26f, -16f)
            lineTo(28f, -28f)
            quadraticTo(36f, 4f, 4f, 10f)
            lineTo(-104f, 10f)
            quadraticTo(-132f, 4f, -132f, -32f)
            close()
        }
        drawPath(path = sleighPath, color = Color(0xFFA82820))
        drawPath(path = sleighPath, color = Color(0xFFF0BD81), style = Stroke(width = 4f))

        // Полозья саней
        val runnerPath = Path().apply {
            moveTo(-136f, 20f)
            lineTo(26f, 20f)
            quadraticTo(44f, 20f, 48f, 2f)
            moveTo(-94f, 10f)
            lineTo(-94f, 20f)
            moveTo(-12f, 10f)
            lineTo(-12f, 20f)
        }
        drawPath(path = runnerPath, color = Color(0xFFD2A269), style = Stroke(width = 5f, cap = StrokeCap.Round))

        // Дед Мороз
        withTransform({
            translate(left = -34f, top = -36f)
        }) {
            drawOval(color = Color(0xFFB83A2D), topLeft = Offset(-24f, -22f), size = Size(48f, 56f))
            drawRoundRect(
                color = Color(0xFFF4FAFF),
                topLeft = Offset(-22f, -16f),
                size = Size(44f, 10f),
                cornerRadius = CornerRadius(5f, 5f),
            )
            drawCircle(color = Color(0xFFFAD3BA), radius = 13f, center = Offset(2f, -28f))
            val beard = Path().apply {
                moveTo(-10f, -24f)
                quadraticTo(4f, 2f, 18f, -20f)
                close()
            }
            drawPath(path = beard, color = Color.White)
            drawArc(
                color = Color(0xFFB83A2D),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(-12f, -47f),
                size = Size(28f, 28f),
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(-13f, -36f),
                size = Size(30f, 7f),
                cornerRadius = CornerRadius(3.5f, 3.5f),
            )
        }

        // Золотые вожжи
        val reinsPath = Path().apply {
            moveTo(-14f, -36f)
            quadraticTo(45f, -24f, 96f, -34f)
        }
        drawPath(path = reinsPath, color = Color(0xD9F0BD81), style = Stroke(width = 2.5f))

        // Северный олень
        withTransform({
            translate(left = 115f, top = -10f)
        }) {
            val legColor = Color(0xFF6D4832)
            drawLine(legColor, Offset(-18f, 6f), Offset(-24f, 30f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(legColor, Offset(-6f, 6f), Offset(-4f, 30f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(legColor, Offset(14f, 6f), Offset(12f, 30f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(legColor, Offset(22f, 6f), Offset(34f, 26f), strokeWidth = 6f, cap = StrokeCap.Round)

            val deerColor = Color(0xFF8B5A3C)
            drawOval(color = deerColor, topLeft = Offset(-30f, -18f), size = Size(64f, 32f))

            val neckPath = Path().apply {
                moveTo(18f, -10f)
                lineTo(32f, -32f)
                lineTo(44f, -26f)
                lineTo(30f, 0f)
                close()
            }
            drawPath(path = neckPath, color = deerColor)

            withTransform({
                rotate(degrees = 14.3f, pivot = Offset(42f, -32f))
            }) {
                drawOval(color = deerColor, topLeft = Offset(28f, -41f), size = Size(28f, 18f))
            }

            if (warmLight > 0.1f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFFF6E5A).copy(alpha = 0.75f * warmLight),
                            1.0f to Color.Transparent,
                        ),
                        center = Offset(56f, -30f),
                        radius = 14f,
                    ),
                    radius = 14f,
                    center = Offset(56f, -30f),
                )
            }
            drawCircle(color = Color(0xFFD93B2B), radius = 4.2f, center = Offset(56f, -30f))

            val antlerColor = Color(0xFFD2A269)
            drawLine(antlerColor, Offset(34f, -40f), Offset(26f, -62f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(antlerColor, Offset(30f, -52f), Offset(38f, -58f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(antlerColor, Offset(38f, -40f), Offset(44f, -60f), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }
}
