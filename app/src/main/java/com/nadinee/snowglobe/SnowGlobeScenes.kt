package com.nadinee.snowglobe

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val PITCH_Y = 0.22f

private data class ProjectedPt(
    val x: Float,
    val y: Float,
    val z: Float,
)

private fun proj3D(
    lx: Float,
    ly: Float,
    lz: Float,
    cosY: Float,
    sinY: Float,
): ProjectedPt {
    val rx = lx * cosY + lz * sinY
    val rz = -lx * sinY + lz * cosY
    return ProjectedPt(
        x = rx,
        y = ly + rz * PITCH_Y,
        z = rz,
    )
}

private fun DrawScope.drawPolygon(
    pts: List<ProjectedPt>,
    fillColor: Color,
    strokeColor: Color? = null,
    strokeWidth: Float = 1.5f,
) {
    if (pts.isEmpty()) return
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) {
            lineTo(pts[i].x, pts[i].y)
        }
        close()
    }
    drawPath(path = path, color = fillColor)
    if (strokeColor != null) {
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = strokeWidth, join = StrokeJoin.Round),
        )
    }
}

internal fun DrawScope.drawVillageBackdrop(
    cx: Float,
    cy: Float,
    domeRadius: Float,
    sinYaw: Float,
    warmLight: Float,
) {
    val parallax = sinYaw * 24f

    val mtnTopColor = if (warmLight > 0.2f) Color(0xFF22364C) else Color(0xFF2C4763)
    val mtnPath = Path().apply {
        moveTo(cx - domeRadius - 10f, cy + 56f)
        lineTo(cx - 210f + parallax * 0.45f, cy - 36f)
        lineTo(cx - 125f + parallax * 0.45f, cy + 12f)
        lineTo(cx - 30f + parallax * 0.45f, cy - 72f)
        lineTo(cx + 68f + parallax * 0.45f, cy - 8f)
        lineTo(cx + 155f + parallax * 0.45f, cy - 54f)
        lineTo(cx + domeRadius + 10f, cy + 44f)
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
            endY = cy + 70f,
        ),
    )

    val ridge1 = Path().apply {
        moveTo(cx - 30f + parallax * 0.45f, cy - 72f)
        lineTo(cx - 56f + parallax * 0.45f, cy - 29f)
        lineTo(cx - 24f + parallax * 0.45f, cy - 39f)
        lineTo(cx + 8f + parallax * 0.45f, cy - 26f)
        close()
    }
    val ridge2 = Path().apply {
        moveTo(cx + 155f + parallax * 0.45f, cy - 54f)
        lineTo(cx + 128f + parallax * 0.45f, cy - 18f)
        lineTo(cx + 156f + parallax * 0.45f, cy - 26f)
        lineTo(cx + 184f + parallax * 0.45f, cy - 14f)
        close()
    }
    drawPath(path = ridge1, color = Color(0x42C9E6FF))
    drawPath(path = ridge2, color = Color(0x42C9E6FF))

    val farRim = Path().apply {
        moveTo(cx - domeRadius - 10f, cy + 94f)
        quadraticTo(cx - 120f + parallax * 0.55f, cy + 72f, parallax * 0.35f + cx, cy + 84f)
        quadraticTo(cx + 125f + parallax * 0.55f, cy + 96f, cx + domeRadius + 10f, cy + 82f)
        lineTo(cx + domeRadius + 10f, cy + domeRadius + 10f)
        lineTo(cx - domeRadius - 10f, cy + domeRadius + 10f)
        close()
    }
    drawPath(
        path = farRim,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(0.0f to Color(0xFFC2DAF0), 1.0f to Color(0xFF9ABCE0)),
            startY = cy + 64f,
            endY = cy + 145f,
        ),
    )

    val frontSlope = Path().apply {
        moveTo(cx - domeRadius - 10f, cy + 114f)
        quadraticTo(cx - 95f - parallax * 0.45f, cy + 94f, cx - parallax * 0.3f, cy + 102f)
        quadraticTo(cx + 105f - parallax * 0.45f, cy + 110f, cx + domeRadius + 10f, cy + 100f)
        lineTo(cx + domeRadius + 10f, cy + domeRadius + 10f)
        lineTo(cx - domeRadius - 10f, cy + domeRadius + 10f)
        close()
    }
    drawPath(
        path = frontSlope,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFEBF6FE),
                0.45f to Color(0xFFDCEEFB),
                1.0f to Color(0xFFA9CCE8),
            ),
            startY = cy + 86f,
            endY = cy + domeRadius,
        ),
    )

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

internal fun DrawScope.drawVillagePath3D(
    cx: Float,
    cy: Float,
    cosYaw: Float,
    sinYaw: Float,
) {
    fun groundPt(lx: Float, lz: Float): Offset {
        val rx = lx * cosYaw + lz * sinYaw
        val rz = -lx * sinYaw + lz * cosYaw
        val persp = (1f + rz / 680f).coerceIn(0.78f, 1.2f)
        return Offset(
            x = cx + rx,
            y = cy + 88f + (rz / 135f) * 14f + 26f * persp,
        )
    }

    val p0L = groundPt(-14f, 78f)
    val p0R = groundPt(14f, 78f)
    val p1L = groundPt(-36f, 134f)
    val p1R = groundPt(-2f, 134f)
    val p2L = groundPt(-10f, 198f)
    val p2R = groundPt(34f, 198f)

    val trailPath = Path().apply {
        moveTo(p0L.x, p0L.y)
        quadraticTo(p1L.x, p1L.y, p2L.x, p2L.y)
        lineTo(p2R.x, p2R.y)
        quadraticTo(p1R.x, p1R.y, p0R.x, p0R.y)
        close()
    }
    drawPath(path = trailPath, color = Color(0x859BC0E0))
}

internal fun DrawScope.drawVillageSnowHill3D(
    hx: Float,
    valleyY: Float,
    summitY: Float,
    hillScale: Float,
    sinYaw: Float,
    warmLight: Float,
) {
    val rx = 114f * hillScale
    val skirtY = valleyY + 14f * hillScale
    val plateauW = 58f * hillScale
    val h = max(12f, valleyY - summitY)

    val hillPath = Path().apply {
        moveTo(hx - rx, skirtY)
        cubicTo(
            hx - rx * 0.65f,
            skirtY - h * 0.25f,
            hx - plateauW * 1.45f,
            summitY,
            hx - plateauW,
            summitY,
        )
        lineTo(hx + plateauW, summitY)
        cubicTo(
            hx + plateauW * 1.45f,
            summitY,
            hx + rx * 0.65f,
            skirtY - h * 0.25f,
            hx + rx,
            skirtY,
        )
        quadraticTo(hx, skirtY + 12f * hillScale, hx - rx, skirtY)
        close()
    }

    drawPath(
        path = hillPath,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFF7FBFF),
                0.45f to Color(0xFFE2F0FC),
                1.0f to Color(0xFFBCD7EE),
            ),
            startY = summitY - 4f,
            endY = skirtY,
        ),
    )

    val shadeShift = (sinYaw * 0.45f).coerceIn(-0.5f, 0.5f)
    val leftShade = if (shadeShift > 0f) Color.White.copy(alpha = 0.22f) else Color(0x3882A8CC)
    val rightShade = if (shadeShift > 0f) Color(0x3D82A8CC) else Color.White.copy(alpha = 0.20f)
    drawPath(
        path = hillPath,
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to leftShade,
                0.5f to Color.Transparent,
                1.0f to rightShade,
            ),
            startX = hx - rx,
            endX = hx + rx,
        ),
    )

    if (warmLight > 0.02f) {
        withTransform({
            translate(left = hx, top = summitY + h * 0.42f)
            scale(scaleX = 1f, scaleY = (h * 0.55f) / (rx * 0.78f), pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFFFE0A2).copy(alpha = 0.34f * warmLight),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = rx * 0.85f,
                ),
                radius = rx * 0.78f,
                center = Offset.Zero,
            )
        }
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

private data class GiftFace3D(
    val pts: List<ProjectedPt>,
    val ribbonA: List<ProjectedPt>,
    val ribbonB: List<ProjectedPt>,
    val shade: Float,
    val z: Float,
)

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
    val hw = w * 0.5f
    val hd = w * 0.44f
    fun p(lx: Float, ly: Float, lz: Float) = proj3D(lx, ly, lz, cosY, sinY)

    withTransform({
        translate(left = gx, top = gy)
        scale(scaleX = giftScale, scaleY = giftScale, pivot = Offset.Zero)
    }) {
        drawOval(
            color = Color(0x6B82A8C9),
            topLeft = Offset(-(hw * 1.32f), -4f),
            size = Size(hw * 2.64f, 16f),
        )

        val faces = listOf(
            GiftFace3D(
                pts = listOf(p(-hw, -h, hd), p(hw, -h, hd), p(hw, 0f, hd), p(-hw, 0f, hd)),
                ribbonA = listOf(p(-3.5f, -h, hd), p(3.5f, -h, hd), p(3.5f, 0f, hd), p(-3.5f, 0f, hd)),
                ribbonB = listOf(p(-hw, -h * 0.55f - 3f, hd), p(hw, -h * 0.55f - 3f, hd), p(hw, -h * 0.55f + 3f, hd), p(-hw, -h * 0.55f + 3f, hd)),
                shade = 0f,
                z = cosY,
            ),
            GiftFace3D(
                pts = listOf(p(hw, -h, -hd), p(-hw, -h, -hd), p(-hw, 0f, -hd), p(hw, 0f, -hd)),
                ribbonA = listOf(p(3.5f, -h, -hd), p(-3.5f, -h, -hd), p(-3.5f, 0f, -hd), p(3.5f, 0f, -hd)),
                ribbonB = listOf(p(hw, -h * 0.55f - 3f, -hd), p(-hw, -h * 0.55f - 3f, -hd), p(-hw, -h * 0.55f + 3f, -hd), p(hw, -h * 0.55f + 3f, -hd)),
                shade = 0.16f,
                z = -cosY,
            ),
            GiftFace3D(
                pts = listOf(p(-hw, -h, -hd), p(-hw, -h, hd), p(-hw, 0f, hd), p(-hw, 0f, -hd)),
                ribbonA = listOf(p(-hw, -h, -3.5f), p(-hw, -h, 3.5f), p(-hw, 0f, 3.5f), p(-hw, 0f, -3.5f)),
                ribbonB = listOf(p(-hw, -h * 0.55f - 3f, -hd), p(-hw, -h * 0.55f - 3f, hd), p(-hw, -h * 0.55f + 3f, hd), p(-hw, -h * 0.55f + 3f, -hd)),
                shade = 0.24f,
                z = sinY,
            ),
            GiftFace3D(
                pts = listOf(p(hw, -h, hd), p(hw, -h, -hd), p(hw, 0f, -hd), p(hw, 0f, hd)),
                ribbonA = listOf(p(hw, -h, 3.5f), p(hw, -h, -3.5f), p(hw, 0f, -3.5f), p(hw, 0f, 3.5f)),
                ribbonB = listOf(p(hw, -h * 0.55f - 3f, hd), p(hw, -h * 0.55f - 3f, -hd), p(hw, -h * 0.55f + 3f, -hd), p(hw, -h * 0.55f + 3f, hd)),
                shade = 0.12f,
                z = -sinY,
            ),
        ).filter { it.z > -0.02f }.sortedBy { it.z }

        for (wall in faces) {
            drawPolygon(wall.pts, boxColor)
            if (wall.shade > 0f) {
                drawPolygon(wall.pts, Color.Black.copy(alpha = wall.shade))
            }
            drawPolygon(wall.ribbonA, ribbonColor)
            drawPolygon(wall.ribbonB, ribbonColor)
        }

        val lid = listOf(
            p(-hw - 1.5f, -h, -hd - 1.5f),
            p(hw + 1.5f, -h, -hd - 1.5f),
            p(hw + 1.5f, -h, hd + 1.5f),
            p(-hw - 1.5f, -h, hd + 1.5f),
        )
        drawPolygon(lid, boxColor)
        drawPolygon(lid, Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.15f), 1f)

        drawPolygon(
            listOf(p(-3.5f, -h, -hd - 1.5f), p(3.5f, -h, -hd - 1.5f), p(3.5f, -h, hd + 1.5f), p(-3.5f, -h, hd + 1.5f)),
            ribbonColor,
        )
        drawPolygon(
            listOf(p(-hw - 1.5f, -h, -3.5f), p(hw + 1.5f, -h, -3.5f), p(hw + 1.5f, -h, 3.5f), p(-hw - 1.5f, -h, 3.5f)),
            ribbonColor,
        )

        val bowLeft = p(-6f, -h - 3f, 0f)
        val bowRight = p(6f, -h - 3f, 0f)
        val bowCenter = p(0f, -h - 2f, 0f)

        withTransform({
            rotate(degrees = -20f * cosY, pivot = Offset(bowLeft.x, bowLeft.y))
        }) {
            drawOval(
                color = ribbonColor,
                topLeft = Offset(bowLeft.x - 6.2f, bowLeft.y - 3.5f),
                size = Size(12.4f, 7f),
            )
        }
        withTransform({
            rotate(degrees = 20f * cosY, pivot = Offset(bowRight.x, bowRight.y))
        }) {
            drawOval(
                color = ribbonColor,
                topLeft = Offset(bowRight.x - 6.2f, bowRight.y - 3.5f),
                size = Size(12.4f, 7f),
            )
        }
        drawCircle(color = ribbonColor, radius = 3.2f, center = Offset(bowCenter.x, bowCenter.y))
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
    fun p(lx: Float, ly: Float, lz: Float) = proj3D(lx, ly, lz, cosY, sinY)

    val hw = 98f
    val hd = 64f
    val baseY = 22f
    val midY = -42f
    val eaveY = -104f
    val ridgeY = -194f

    val roofW = hw + 28f
    val roofD = hd + 14f
    val roofEaveY = -92f
    val roofRidgeY = -200f

    withTransform({
        translate(left = hx, top = hy)
        scale(scaleX = chaletScale, scaleY = chaletScale, pivot = Offset.Zero)
    }) {
        drawOval(
            color = Color(0x5C82A8C9),
            topLeft = Offset(-126f, 6f),
            size = Size(252f, 44f),
        )

        fun drawGableEndWall(zSide: Float, isFront: Boolean, facingZ: Float) {
            val stoneQuad = listOf(p(-hw, midY, zSide), p(hw, midY, zSide), p(hw, baseY, zSide), p(-hw, baseY, zSide))
            drawPolygon(stoneQuad, if (isFront) Color(0xFF5D5753) else Color(0xFF504A46))

            for (sy in listOf(-28f, -12f, 4f)) {
                val a = p(-hw, sy, zSide)
                val b = p(hw, sy, zSide)
                drawLine(Color(0x571C1816), Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 1.4f)
            }

            val upperQuad = listOf(p(-hw, eaveY, zSide), p(hw, eaveY, zSide), p(hw, midY, zSide), p(-hw, midY, zSide))
            drawPolygon(upperQuad, wallTone)
            if (!isFront) {
                drawPolygon(upperQuad, Color.Black.copy(alpha = 0.1f))
            }

            val gablePts = listOf(p(-hw, eaveY, zSide), p(0f, ridgeY, zSide), p(hw, eaveY, zSide))
            drawPolygon(gablePts, Color(0xFF543A2A))

            val beamW = max(3.5f, 7f * abs(facingZ))
            fun drawBeam(x1: Float, y1: Float, x2: Float, y2: Float) {
                val a = p(x1, y1, zSide)
                val b = p(x2, y2, zSide)
                drawLine(timberTone, Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = beamW, cap = StrokeCap.Butt)
            }
            drawBeam(-hw + 3f, eaveY, -hw + 3f, midY)
            drawBeam(hw - 3f, eaveY, hw - 3f, midY)
            drawBeam(0f, eaveY, 0f, midY)
            drawBeam(-hw, midY, hw, midY)
            drawBeam(-hw, eaveY, hw, eaveY)
            drawBeam(-hw + 4f, midY, -hw * 0.62f, eaveY)
            drawBeam(hw - 4f, midY, hw * 0.62f, eaveY)

            val glowCenter = p(0f, -42f, zSide)
            val winGlowAlpha = (0.26f + 0.24f * warmLight) * abs(facingZ)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFFFD180).copy(alpha = winGlowAlpha),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(glowCenter.x, glowCenter.y),
                    radius = 120f,
                ),
                radius = 120f,
                center = Offset(glowCenter.x, glowCenter.y),
            )

            val winColor = if (warmLight > 0.2f) Color(0xFFFFE08E) else Color(0xFFFFD27D)
            fun drawWindow3D(wx1: Float, wy1: Float, wx2: Float, wy2: Float, withShutters: Boolean) {
                if (withShutters) {
                    val sw = 7.5f
                    drawPolygon(listOf(p(wx1 - sw, wy1, zSide), p(wx1 - 1f, wy1, zSide), p(wx1 - 1f, wy2, zSide), p(wx1 - sw, wy2, zSide)), Color(0xFF382419))
                    drawPolygon(listOf(p(wx2 + 1f, wy1, zSide), p(wx2 + sw, wy1, zSide), p(wx2 + sw, wy2, zSide), p(wx2 + 1f, wy2, zSide)), Color(0xFF382419))
                }
                val wPts = listOf(p(wx1, wy1, zSide), p(wx2, wy1, zSide), p(wx2, wy2, zSide), p(wx1, wy2, zSide))
                drawPolygon(wPts, winColor, timberTone, 2f)

                val mx1 = p((wx1 + wx2) * 0.5f, wy1, zSide)
                val mx2 = p((wx1 + wx2) * 0.5f, wy2, zSide)
                val my1 = p(wx1, (wy1 + wy2) * 0.5f, zSide)
                val my2 = p(wx2, (wy1 + wy2) * 0.5f, zSide)
                drawLine(timberTone, Offset(mx1.x, mx1.y), Offset(mx2.x, mx2.y), strokeWidth = 1.6f)
                drawLine(timberTone, Offset(my1.x, my1.y), Offset(my2.x, my2.y), strokeWidth = 1.6f)
            }

            drawWindow3D(-76f, -88f, -42f, -56f, true)
            drawWindow3D(42f, -88f, 76f, -56f, true)
            drawWindow3D(-78f, -26f, -42f, 8f, true)
            drawWindow3D(42f, -26f, 78f, 8f, true)
            drawWindow3D(-13f, -148f, 13f, -122f, false)

            fun drawBalcony(zBalBase: Float, balIsFront: Boolean) {
                val balOutZ = if (balIsFront) zBalBase + 14f else zBalBase - 12f
                val balW = hw + 8f
                drawPolygon(
                    listOf(p(-balW, -46f, zBalBase), p(balW, -46f, zBalBase), p(balW, -46f, balOutZ), p(-balW, -46f, balOutZ)),
                    Color(0xFF4E3422),
                )
                var bx = -balW + 6f
                while (bx <= balW - 6f) {
                    val bBot = p(bx, -46f, balOutZ)
                    val bTop = p(bx, -61f, balOutZ)
                    drawLine(Color(0xFF4E3422), Offset(bBot.x, bBot.y), Offset(bTop.x, bTop.y), strokeWidth = 3f)
                    bx += 14f
                }
                val railL = p(-balW, -62f, balOutZ)
                val railR = p(balW, -62f, balOutZ)
                drawLine(Color(0xFF4E3422), Offset(railL.x, railL.y), Offset(railR.x, railR.y), strokeWidth = 4f)
                val snowL = p(-balW, -64.5f, balOutZ)
                val snowR = p(balW, -64.5f, balOutZ)
                drawLine(Color(0xFFEEF7FF), Offset(snowL.x, snowL.y), Offset(snowR.x, snowR.y), strokeWidth = 2.6f)
            }

            if (!isFront) {
                drawBalcony(zSide, false)
            }

            if (isFront) {
                val doorPts = listOf(p(-18f, -26f, zSide), p(18f, -26f, zSide), p(18f, baseY, zSide), p(-18f, baseY, zSide))
                drawPolygon(doorPts, Color(0xFF3E271B), Color(0xFF2A1A12), 2.2f)
                val archTop = p(0f, -32f, zSide)
                val archL = p(-18f, -25f, zSide)
                val archR = p(18f, -25f, zSide)
                val archPath = Path().apply {
                    moveTo(archL.x, archL.y)
                    quadraticTo(archTop.x, archTop.y - 6f, archR.x, archR.y)
                    close()
                }
                drawPath(path = archPath, color = Color(0xFF3E271B))

                val wreathCenter = p(0f, -6f, zSide)
                val wrx = max(3f, 9.5f * abs(facingZ))
                drawOval(
                    color = Color(0xFF1F4D3F),
                    topLeft = Offset(wreathCenter.x - wrx, wreathCenter.y - 9.5f),
                    size = Size(wrx * 2f, 19f),
                    style = Stroke(width = 4.8f),
                )
                val bowPt = p(0f, 3f, zSide)
                drawCircle(color = Color(0xFFC93B2B), radius = 3.2f, center = Offset(bowPt.x, bowPt.y))
            }
        }

        fun drawSideWall(xSide: Float, isLeft: Boolean) {
            val z1 = if (isLeft) -hd else hd
            val z2 = if (isLeft) hd else -hd
            val stoneQuad = listOf(p(xSide, midY, z1), p(xSide, midY, z2), p(xSide, baseY, z2), p(xSide, baseY, z1))
            drawPolygon(stoneQuad, Color(0xFF47423E))

            for (sy in listOf(-28f, -12f, 4f)) {
                val a = p(xSide, sy, z1)
                val b = p(xSide, sy, z2)
                drawLine(Color(0x57191614), Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 1.4f)
            }

            val upperQuad = listOf(p(xSide, eaveY, z1), p(xSide, eaveY, z2), p(xSide, midY, z2), p(xSide, midY, z1))
            drawPolygon(upperQuad, Color(0xFFAE9881))

            val sideBeams = listOf(
                floatArrayOf(-hd, midY, hd, midY),
                floatArrayOf(-hd, eaveY, hd, eaveY),
                floatArrayOf(-hd + 3f, eaveY, -hd + 3f, midY),
                floatArrayOf(0f, eaveY, 0f, midY),
                floatArrayOf(hd - 3f, eaveY, hd - 3f, midY),
            )
            for (b in sideBeams) {
                val pa = p(xSide, b[1], b[0])
                val pb = p(xSide, b[3], b[2])
                drawLine(timberTone, Offset(pa.x, pa.y), Offset(pb.x, pb.y), strokeWidth = 5f)
            }

            val winColor = if (warmLight > 0.2f) Color(0xFFFFE08E) else Color(0xFFFFD27D)
            for ((zStart, zEnd) in listOf(-44f to -14f, 14f to 44f)) {
                drawPolygon(listOf(p(xSide, -88f, zStart), p(xSide, -88f, zEnd), p(xSide, -56f, zEnd), p(xSide, -56f, zStart)), winColor, timberTone, 2f)
                drawPolygon(listOf(p(xSide, -26f, zStart), p(xSide, -26f, zEnd), p(xSide, 8f, zEnd), p(xSide, 8f, zStart)), winColor, timberTone, 2f)
            }
        }

        val wallList = mutableListOf<Pair<Float, () -> Unit>>()
        if (cosY > -0.02f) wallList.add(cosY to { drawGableEndWall(hd, true, cosY) })
        if (-cosY > -0.02f) wallList.add(-cosY to { drawGableEndWall(-hd, false, -cosY) })
        if (sinY > -0.02f) wallList.add(sinY to { drawSideWall(-hw, true) })
        if (-sinY > -0.02f) wallList.add(-sinY to { drawSideWall(hw, false) })
        wallList.sortedBy { it.first }.forEach { it.second() }

        if (cosY > -0.02f) {
            val balOutZ = hd + 14f
            val balW = hw + 8f
            drawPolygon(
                listOf(p(-balW, -46f, hd), p(balW, -46f, hd), p(balW, -46f, balOutZ), p(-balW, -46f, balOutZ)),
                Color(0xFF4E3422),
            )
            var bx = -balW + 6f
            while (bx <= balW - 6f) {
                val bBot = p(bx, -46f, balOutZ)
                val bTop = p(bx, -61f, balOutZ)
                drawLine(Color(0xFF4E3422), Offset(bBot.x, bBot.y), Offset(bTop.x, bTop.y), strokeWidth = 3f)
                bx += 14f
            }
            val railL = p(-balW, -62f, balOutZ)
            val railR = p(balW, -62f, balOutZ)
            drawLine(Color(0xFF4E3422), Offset(railL.x, railL.y), Offset(railR.x, railR.y), strokeWidth = 4f)
            val snowL = p(-balW, -64.5f, balOutZ)
            val snowR = p(balW, -64.5f, balOutZ)
            drawLine(Color(0xFFEEF7FF), Offset(snowL.x, snowL.y), Offset(snowR.x, snowR.y), strokeWidth = 2.6f)
        }

        fun drawChimney3D() {
            val cx0 = 56f
            val cz0 = -12f
            val cw = 13f
            val cTopY = -182f
            val cBotY = -114f

            val cWalls = listOf(
                Triple(listOf(p(cx0 - cw, cTopY, cz0 + cw), p(cx0 + cw, cTopY, cz0 + cw), p(cx0 + cw, cBotY, cz0 + cw), p(cx0 - cw, cBotY, cz0 + cw)), Color(0xFF5A5450), cosY),
                Triple(listOf(p(cx0 + cw, cTopY, cz0 - cw), p(cx0 - cw, cTopY, cz0 - cw), p(cx0 - cw, cBotY, cz0 - cw), p(cx0 + cw, cBotY, cz0 - cw)), Color(0xFF484340), -cosY),
                Triple(listOf(p(cx0 - cw, cTopY, cz0 - cw), p(cx0 - cw, cTopY, cz0 + cw), p(cx0 - cw, cBotY, cz0 + cw), p(cx0 - cw, cBotY, cz0 - cw)), Color(0xFF443F3C), sinY),
                Triple(listOf(p(cx0 + cw, cTopY, cz0 + cw), p(cx0 + cw, cTopY, cz0 - cw), p(cx0 + cw, cBotY, cz0 - cw), p(cx0 + cw, cBotY, cz0 + cw)), Color(0xFF524D4A), -sinY),
            ).filter { it.third > -0.05f }.sortedBy { it.third }

            for ((pts, shade, _) in cWalls) {
                drawPolygon(pts, shade)
            }

            val cap = listOf(
                p(cx0 - cw - 3f, cTopY, cz0 - cw - 3f),
                p(cx0 + cw + 3f, cTopY, cz0 - cw - 3f),
                p(cx0 + cw + 3f, cTopY, cz0 + cw + 3f),
                p(cx0 - cw - 3f, cTopY, cz0 + cw + 3f),
            )
            drawPolygon(cap, Color(0xFFF2FAFF), Color(0xFFC9DDF0), 1f)

            val chimTop = p(cx0, cTopY - 4f, cz0)
            val t = elapsedSec * 1.1f
            val puffCount = if (isHeroDetail) 4 else 3
            for (i in 0 until puffCount) {
                val offset = (t + i * 0.65f) % 2.6f
                val puffY = chimTop.y - 10f - offset * 26f
                val puffX = chimTop.x + sin(offset * 2.5f + hx * 0.02f) * 7f
                val puffR = (if (isHeroDetail) 7f else 5.5f) + offset * 3.8f
                val puffA = (0.36f - offset * 0.13f).coerceAtLeast(0f)
                drawCircle(
                    color = Color(0xFFDCECF8).copy(alpha = puffA),
                    radius = puffR,
                    center = Offset(puffX, puffY),
                )
            }
        }

        val leftRoofCenter = p(-roofW * 0.5f, (roofRidgeY + roofEaveY) * 0.5f, 0f)
        val rightRoofCenter = p(roofW * 0.5f, (roofRidgeY + roofEaveY) * 0.5f, 0f)

        fun drawRoofSlope(isLeft: Boolean) {
            val xEave = if (isLeft) -roofW else roofW
            val underPts = listOf(
                p(0f, roofRidgeY + 8f, -roofD),
                p(0f, roofRidgeY + 8f, roofD),
                p(xEave, roofEaveY + 6f, roofD),
                p(xEave, roofEaveY + 6f, -roofD),
            )
            drawPolygon(underPts, Color(0xFF2B1D17))

            val snowPts = listOf(
                p(0f, roofRidgeY, -roofD),
                p(0f, roofRidgeY, roofD),
                p(xEave, roofEaveY, roofD),
                p(xEave, roofEaveY, -roofD),
            )
            val slopeTone = if (isLeft) {
                if (sinY > 0f) Color(0xFFF4FAFF) else Color(0xFFDCECF9)
            } else {
                if (sinY < 0f) Color(0xFFF4FAFF) else Color(0xFFDCECF9)
            }
            drawPolygon(snowPts, slopeTone, Color(0xFFB6CFE5), 1.4f)
        }

        val chimCenter = p(56f, -150f, -12f)
        listOf(
            leftRoofCenter.z to { drawRoofSlope(true) },
            rightRoofCenter.z to { drawRoofSlope(false) },
            (chimCenter.z + 22f) to { drawChimney3D() },
        ).sortedBy { it.first }.forEach { it.second() }

        if (isHeroDetail) {
            val lightColors = listOf(Color(0xFFF0BD81), Color(0xFFE87A24), Color(0xFFC93B2B), Color(0xFFA1CCED))
            val pulse = 0.7f + 0.3f * sin(elapsedSec * 4.0f)
            val phaseShift = (elapsedSec * 2f).toInt()
            val activeZ = if (cosY >= 0f) roofD else -roofD
            for (i in -5..5) {
                val frac = abs(i) / 5f
                val lx = (i / 5f) * (roofW - 8f)
                val ly = roofRidgeY + 12f + frac * (roofEaveY - roofRidgeY - 4f)
                val pt = p(lx, ly, activeZ)
                val color = lightColors[(i + 5) % lightColors.size]
                val alpha = if ((i + phaseShift) % 2 == 0) 1f else pulse
                drawCircle(color = color.copy(alpha = alpha), radius = 4f, center = Offset(pt.x, pt.y))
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
    fun p(lx: Float, ly: Float, lz: Float) = proj3D(lx, ly, lz, cosY, sinY)

    withTransform({
        translate(left = sx, top = sy)
        scale(scaleX = sleighScale, scaleY = sleighScale, pivot = Offset.Zero)
    }) {
        val sleighShadow = p(-46f, 22f, 0f)
        val deerShadow = p(114f, 24f, 0f)
        val shadowScaleX = max(0.38f, abs(cosY))
        val sRx = 90f * shadowScaleX + 18f
        val dRx = 46f * shadowScaleX + 16f
        drawOval(
            color = Color(0x7082A8C9),
            topLeft = Offset(sleighShadow.x - sRx, sleighShadow.y - 13f),
            size = Size(sRx * 2f, 26f),
        )
        drawOval(
            color = Color(0x7082A8C9),
            topLeft = Offset(deerShadow.x - dRx, deerShadow.y - 11f),
            size = Size(dRx * 2f, 22f),
        )

        fun drawRunner(zSide: Float) {
            val pts = listOf(p(-134f, 20f, zSide), p(24f, 20f, zSide), p(44f, 16f, zSide), p(48f, 2f, zSide))
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                lineTo(pts[1].x, pts[1].y)
                quadraticTo(pts[2].x, pts[2].y, pts[3].x, pts[3].y)
            }
            drawPath(
                path = path,
                color = Color(0xFFD2A269),
                style = Stroke(width = 4.8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            for (sxLeg in listOf(-92f, -12f)) {
                val top = p(sxLeg, 8f, zSide)
                val bot = p(sxLeg, 20f, zSide)
                drawLine(Color(0xFFD2A269), Offset(top.x, top.y), Offset(bot.x, bot.y), strokeWidth = 4.8f, cap = StrokeCap.Round)
            }
        }

        fun drawSleighSide(zSide: Float, isDarker: Boolean) {
            val pts = listOf(
                p(-128f, -32f, zSide),
                p(-82f, -32f, zSide),
                p(-42f, -14f, zSide),
                p(26f, -26f, zSide),
                p(24f, 8f, zSide),
                p(-104f, 8f, zSide),
                p(-126f, -2f, zSide),
            )
            drawPolygon(pts, if (isDarker) Color(0xFF8E1E18) else Color(0xFFA82820), Color(0xFFF0BD81), 3.4f)
        }

        fun drawSleighFrontOrBack(xPos: Float, yTop: Float, yBot: Float, zHalf: Float, fill: Color) {
            drawPolygon(
                listOf(p(xPos, yTop, -zHalf), p(xPos, yTop, zHalf), p(xPos, yBot, zHalf), p(xPos, yBot, -zHalf)),
                fill,
                Color(0xFFF0BD81),
                2.8f,
            )
        }

        fun drawGiftSack() {
            val sackCenter = p(-94f, -30f, 0f)
            val tiePt = p(-94f, -56f, 0f)
            val rx = 26f * (0.72f + 0.28f * abs(cosY))
            withTransform({
                rotate(degrees = -5.7f * cosY, pivot = Offset(sackCenter.x, sackCenter.y))
            }) {
                drawOval(
                    color = Color(0xFF2E5E4E),
                    topLeft = Offset(sackCenter.x - rx, sackCenter.y - 28f),
                    size = Size(rx * 2f, 56f),
                )
            }
            drawRoundRect(
                color = Color(0xFFF0BD81),
                topLeft = Offset(tiePt.x - 11f, tiePt.y - 3f),
                size = Size(22f, 6f),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }

        fun drawFatherFrost3D() {
            val base = p(-34f, -26f, 0f)
            val coatRx = 22f * (0.78f + 0.22f * abs(sinY))
            drawOval(
                color = Color(0xFFB83A2D),
                topLeft = Offset(base.x - coatRx, base.y - 26f),
                size = Size(coatRx * 2f, 52f),
            )

            val dirToCam = -sinY
            if (dirToCam > -0.25f) {
                val stripX = base.x + 16f * cos(-yaw)
                val stripW = 8f * max(0.35f, abs(dirToCam))
                drawRoundRect(
                    color = Color(0xFFF4FAFF),
                    topLeft = Offset(stripX - stripW * 0.5f, base.y - 16f),
                    size = Size(stripW, 34f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
            }

            val collar = p(-34f, -46f, 0f)
            drawOval(
                color = Color(0xFFF4FAFF),
                topLeft = Offset(collar.x - 20f, collar.y - 7f),
                size = Size(40f, 14f),
            )

            val head = p(-32f, -62f, 0f)
            drawCircle(color = Color(0xFFFAD3BA), radius = 13f, center = Offset(head.x, head.y))

            for (a in listOf(-0.55f, 0f, 0.55f)) {
                val bx = head.x + 9.5f * cos(a - yaw)
                val bz = sin(a - yaw)
                if (bz > -0.35f) {
                    drawOval(
                        color = Color.White,
                        topLeft = Offset(bx - 7.5f, head.y),
                        size = Size(15f, 22f),
                    )
                }
            }

            for (ea in listOf(-0.42f, 0.42f)) {
                val ez = sin(ea - yaw)
                if (ez > 0.12f) {
                    val ex = head.x + 11.2f * cos(ea - yaw)
                    val erx = 1.9f * ez
                    drawOval(
                        color = Color(0xFF1E252B),
                        topLeft = Offset(ex - erx, head.y - 4f),
                        size = Size(erx * 2f, 4f),
                    )
                }
            }

            val noseZ = sin(-yaw)
            if (noseZ > -0.15f) {
                val nx = head.x + 12.2f * cos(-yaw)
                drawCircle(color = Color(0xFFE87E72), radius = 2.6f, center = Offset(nx, head.y + 1f))
            }

            drawArc(
                color = Color(0xFFB83A2D),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(head.x - 13.5f, head.y - 17.5f),
                size = Size(27f, 27f),
            )
            drawOval(
                color = Color.White,
                topLeft = Offset(head.x - 14f, head.y - 8.2f),
                size = Size(28f, 8.4f),
            )
            val pom = p(-42f, -74f, 0f)
            drawCircle(color = Color.White, radius = 4f, center = Offset(pom.x, pom.y))
        }

        fun drawReins(zSide: Float) {
            val start = p(-18f, -32f, zSide)
            val mid = p(42f, -22f, zSide * 0.85f)
            val end = p(134f, -22f, zSide * 0.65f)
            val path = Path().apply {
                moveTo(start.x, start.y)
                quadraticTo(mid.x, mid.y, end.x, end.y)
            }
            drawPath(path = path, color = Color(0xD9F0BD81), style = Stroke(width = 2.2f))
        }

        fun drawDeerLeg(lxTop: Float, lxBot: Float, zSide: Float) {
            val a = p(lxTop, -6f, zSide)
            val b = p(lxBot, 20f, zSide)
            drawLine(Color(0xFF6D4832), Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 5.6f, cap = StrokeCap.Round)
        }

        fun drawDeerBodyAndHead() {
            val rear = p(94f, -12f, 0f)
            val chest = p(134f, -13f, 0f)
            val tail = p(84f, -18f, 0f)
            val neck = p(148f, -36f, 0f)
            val snout = p(169f, -36f, 0f)

            drawCircle(color = Color(0xFFA87452), radius = 6f, center = Offset(tail.x, tail.y))
            drawLine(Color(0xFF8B5A3C), Offset(rear.x, rear.y), Offset(chest.x, chest.y), strokeWidth = 30f, cap = StrokeCap.Round)
            drawCircle(color = Color(0xFFA36D4B), radius = 12f, center = Offset(chest.x, chest.y - 2f))
            drawLine(Color(0xFF8B5A3C), Offset(chest.x, chest.y - 4f), Offset(neck.x, neck.y), strokeWidth = 17f, cap = StrokeCap.Round)
            drawLine(Color(0xFF8B5A3C), Offset(neck.x, neck.y), Offset(snout.x, snout.y), strokeWidth = 15f, cap = StrokeCap.Round)

            val antlerSides = listOf(-1f, 1f)
                .map { s -> s to p(148f, -44f, s * 8f).z }
                .sortedBy { it.second }

            for ((s, _) in antlerSides) {
                val ear = p(144f, -44f, s * 9f)
                withTransform({
                    rotate(degrees = -23f * s, pivot = Offset(ear.x, ear.y))
                }) {
                    drawOval(
                        color = Color(0xFF73482F),
                        topLeft = Offset(ear.x - 4.5f, ear.y - 2.5f),
                        size = Size(9f, 5f),
                    )
                }

                val aBase = p(147f, -45f, s * 6f)
                val aTip = p(138f, -69f, s * 11f)
                val aMid = p(143f, -57f, s * 8f)
                val aFork = p(153f, -64f, s * 12f)
                drawLine(Color(0xFFD2A269), Offset(aBase.x, aBase.y), Offset(aTip.x, aTip.y), strokeWidth = 2.8f, cap = StrokeCap.Round)
                drawLine(Color(0xFFD2A269), Offset(aMid.x, aMid.y), Offset(aFork.x, aFork.y), strokeWidth = 2.8f, cap = StrokeCap.Round)

                val eye = p(155f, -39f, s * 7.2f)
                if (eye.z >= neck.z - 2f) {
                    drawCircle(color = Color(0xFF1E252B), radius = 1.9f, center = Offset(eye.x, eye.y))
                }
            }

            if (warmLight > 0.1f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFFF6E5A).copy(alpha = 0.75f * warmLight),
                            1.0f to Color.Transparent,
                        ),
                        center = Offset(snout.x, snout.y),
                        radius = 14f,
                    ),
                    radius = 14f,
                    center = Offset(snout.x, snout.y),
                )
            }
            drawCircle(color = Color(0xFFD93B2B), radius = 4.4f, center = Offset(snout.x, snout.y))
        }

        val parts = listOf(
            p(-42f, 16f, -26f).z to { drawRunner(-26f) },
            p(-42f, 16f, 26f).z to { drawRunner(26f) },
            p(-42f, -10f, -26f).z to { drawSleighSide(-26f, sinY < 0f) },
            p(-42f, -10f, 26f).z to { drawSleighSide(26f, sinY > 0f) },
            p(25f, -10f, 0f).z to { drawSleighFrontOrBack(25f, -26f, 8f, 26f, Color(0xFF96221B)) },
            p(-127f, -15f, 0f).z to { drawSleighFrontOrBack(-127f, -32f, 4f, 26f, Color(0xFF881D17)) },
            (p(-45f, 0f, 0f).z - 2f) to {
                drawPolygon(
                    listOf(p(-104f, 4f, -24f), p(20f, 4f, -24f), p(20f, 4f, 24f), p(-104f, 4f, 24f)),
                    Color(0xFF54120E),
                )
            },
            p(-94f, -30f, 0f).z to { drawGiftSack() },
            p(-34f, -40f, 0f).z to { drawFatherFrost3D() },
            p(58f, -24f, -13f).z to { drawReins(-15f) },
            p(58f, -24f, 13f).z to { drawReins(15f) },
            p(95f, 8f, -11f).z to { drawDeerLeg(95f, 90f, -11f) },
            p(95f, 8f, 11f).z to { drawDeerLeg(95f, 92f, 11f) },
            p(133f, 8f, -11f).z to { drawDeerLeg(133f, 132f, -11f) },
            p(133f, 8f, 11f).z to { drawDeerLeg(133f, 144f, 11f) },
            p(120f, -22f, 0f).z to { drawDeerBodyAndHead() },
        )

        parts.sortedBy { it.first }.forEach { it.second() }
    }
}
