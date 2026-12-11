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
import kotlin.math.PI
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
    GIFT_RED,
    GIFT_NAVY,
    GIFT_GOLD,
    BUNNY,
    CHALET_HERO,
    CHALET_UPPER_LEFT,
    CHALET_UPPER_RIGHT,
    VILLAGE_HILL,
    STREET_LANTERN,
    SLEIGH,
}

private data class ProjectedProp(
    val type: ScenePropType,
    val screenX: Float,
    val screenY: Float,
    val valleyY: Float,
    val rz: Float,
    val sortRz: Float,
    val scale: Float,
    val persp: Float,
    val elevation: Float,
)

private data class StickArm(
    val baseX: Float,
    val baseY: Float,
    val tipX: Float,
    val tipY: Float,
    val twigStartX: Float,
    val twigStartY: Float,
    val twigEndX: Float,
    val twigEndY: Float,
    val z: Float,
)

@Composable
fun SnowGlobeCanvas(
    snowfallState: SnowfallState,
    warmLight: Float = 0.65f,
    sceneId: GlobeSceneId = GlobeSceneId.SNOWMAN,
    modifier: Modifier = Modifier,
) {
    val light = warmLight.coerceIn(0f, 1f)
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
                        if (distFromDome > DOME_RADIUS + 24f) {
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
            drawOuterGlow(warmLight = light)
            drawPedestalShadow()

            val domeClipPath = Path().apply {
                addOval(Rect(CX - DOME_RADIUS, CY - DOME_RADIUS, CX + DOME_RADIUS, CY + DOME_RADIUS))
            }

            clipPath(domeClipPath) {
                drawDomeInteriorBackground(sinYaw = sinYaw, warmLight = light)
                if (sceneId == GlobeSceneId.SANTA_SLEIGH) {
                    drawCrescentMoon(cx = CX, cy = CY, sinYaw = sinYaw, warmLight = light)
                }

                if (sceneId == GlobeSceneId.WINTER_VILLAGE) {
                    drawVillageBackdrop(cx = CX, cy = CY, domeRadius = DOME_RADIUS, sinYaw = sinYaw, warmLight = light)
                    drawVillagePath3D(cx = CX, cy = CY, cosYaw = cosYaw, sinYaw = sinYaw)
                } else {
                    drawSnowGround(sinYaw = sinYaw, warmLight = light)
                }

                // Проецируем и сортируем объекты по глубине rz, чтобы при повороте они заходили друг за друга
                val props = when (sceneId) {
                    GlobeSceneId.TREE_BUNNY -> listOf(
                        projectProp(ScenePropType.TREE, lx = 0f, lz = -6f, baseScale = 1.38f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.GIFT_RED, lx = -82f, lz = 42f, baseScale = 1.0f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.GIFT_NAVY, lx = -42f, lz = 62f, baseScale = 1.0f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.GIFT_GOLD, lx = 38f, lz = 52f, baseScale = 1.0f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.BUNNY, lx = 96f, lz = 30f, baseScale = 1.02f, cosYaw = cosYaw, sinYaw = sinYaw),
                    )
                    GlobeSceneId.DECORATED_HOUSE -> listOf(
                        projectProp(ScenePropType.TREE, lx = -164f, lz = -18f, baseScale = 0.88f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.TREE, lx = 166f, lz = -12f, baseScale = 0.82f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.CHALET_HERO, lx = -8f, lz = 6f, baseScale = 0.94f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.STREET_LANTERN, lx = 128f, lz = 36f, baseScale = 1.0f, cosYaw = cosYaw, sinYaw = sinYaw),
                    )
                    GlobeSceneId.WINTER_VILLAGE -> listOf(
                        projectProp(ScenePropType.VILLAGE_HILL, lx = -124f, lz = -70f, baseScale = 0.96f, cosYaw = cosYaw, sinYaw = sinYaw, elevation = 36f, sortBias = -6f),
                        projectProp(ScenePropType.CHALET_UPPER_LEFT, lx = -124f, lz = -70f, baseScale = 0.52f, cosYaw = cosYaw, sinYaw = sinYaw, elevation = 36f),
                        projectProp(ScenePropType.TREE, lx = -190f, lz = -88f, baseScale = 0.52f, cosYaw = cosYaw, sinYaw = sinYaw, elevation = 16f),
                        projectProp(ScenePropType.VILLAGE_HILL, lx = 124f, lz = -64f, baseScale = 0.92f, cosYaw = cosYaw, sinYaw = sinYaw, elevation = 32f, sortBias = -6f),
                        projectProp(ScenePropType.CHALET_UPPER_RIGHT, lx = 124f, lz = -64f, baseScale = 0.50f, cosYaw = cosYaw, sinYaw = sinYaw, elevation = 32f),
                        projectProp(ScenePropType.TREE, lx = 190f, lz = -82f, baseScale = 0.54f, cosYaw = cosYaw, sinYaw = sinYaw, elevation = 14f),
                        projectProp(ScenePropType.TREE, lx = -14f, lz = -102f, baseScale = 0.58f, cosYaw = cosYaw, sinYaw = sinYaw, elevation = 4f),
                        projectProp(ScenePropType.TREE, lx = -156f, lz = 46f, baseScale = 0.78f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.TREE, lx = 158f, lz = 48f, baseScale = 0.76f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.CHALET_HERO, lx = 0f, lz = 34f, baseScale = 0.80f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.STREET_LANTERN, lx = -44f, lz = 106f, baseScale = 0.72f, cosYaw = cosYaw, sinYaw = sinYaw),
                    )
                    GlobeSceneId.SANTA_SLEIGH -> listOf(
                        projectProp(ScenePropType.TREE, lx = -184f, lz = -46f, baseScale = 0.84f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.TREE, lx = 188f, lz = -42f, baseScale = 0.78f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.SLEIGH, lx = -10f, lz = 18f, baseScale = 1.0f, cosYaw = cosYaw, sinYaw = sinYaw),
                    )
                    GlobeSceneId.SNOWMAN -> listOf(
                        projectProp(ScenePropType.TREE, lx = -132f, lz = 18f, baseScale = 0.92f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.TREE, lx = 128f, lz = -8f, baseScale = 0.84f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.BACK_TREE_WITH_LANTERN, lx = 0f, lz = -125f, baseScale = 0.72f, cosYaw = cosYaw, sinYaw = sinYaw),
                        projectProp(ScenePropType.SNOWMAN, lx = -4f, lz = 16f, baseScale = 1.0f, cosYaw = cosYaw, sinYaw = sinYaw),
                    )
                }.sortedBy { it.sortRz }

                val elapsedSec = snowfallState.elapsedSeconds
                for (prop in props) {
                    when (prop.type) {
                        ScenePropType.VILLAGE_HILL -> {
                            val summitY = prop.valleyY - prop.elevation * prop.persp
                            drawVillageSnowHill3D(
                                hx = prop.screenX,
                                valleyY = prop.valleyY,
                                summitY = summitY,
                                hillScale = prop.scale,
                                sinYaw = sinYaw,
                                warmLight = light,
                            )
                        }
                        ScenePropType.TREE -> drawChristmasTree(
                            tx = prop.screenX,
                            ty = if (sceneId == GlobeSceneId.WINTER_VILLAGE) {
                                prop.valleyY - prop.elevation * prop.persp - 28f * prop.scale
                            } else {
                                prop.screenY + 12f * prop.scale
                            },
                            treeScale = prop.scale,
                            yaw = yaw,
                        )
                        ScenePropType.BACK_TREE_WITH_LANTERN -> drawBackTreeAndLantern(
                            tx = prop.screenX,
                            ty = prop.screenY + 10f * prop.scale,
                            treeScale = prop.scale,
                            yaw = yaw,
                        )
                        ScenePropType.GIFT_RED -> drawGiftBox3D(
                            gx = prop.screenX,
                            gy = prop.screenY + 48f * prop.scale,
                            w = 46f,
                            h = 36f,
                            boxColor = Color(0xFFB83A2D),
                            ribbonColor = Color(0xFFF0BD81),
                            giftScale = prop.scale,
                            yaw = yaw,
                        )
                        ScenePropType.GIFT_NAVY -> drawGiftBox3D(
                            gx = prop.screenX,
                            gy = prop.screenY + 48f * prop.scale,
                            w = 34f,
                            h = 28f,
                            boxColor = Color(0xFF1B4965),
                            ribbonColor = Color(0xFFC9E6FF),
                            giftScale = prop.scale,
                            yaw = yaw,
                        )
                        ScenePropType.GIFT_GOLD -> drawGiftBox3D(
                            gx = prop.screenX,
                            gy = prop.screenY + 48f * prop.scale,
                            w = 40f,
                            h = 32f,
                            boxColor = Color(0xFFD2A269),
                            ribbonColor = Color(0xFFB83A2D),
                            giftScale = prop.scale,
                            yaw = yaw,
                        )
                        ScenePropType.BUNNY -> drawBunny3D(
                            bx = prop.screenX,
                            by = prop.screenY + 26f * prop.scale,
                            bunnyScale = prop.scale,
                            yaw = yaw,
                        )
                        ScenePropType.CHALET_HERO -> drawDecoratedChalet3D(
                            hx = prop.screenX,
                            hy = if (sceneId == GlobeSceneId.WINTER_VILLAGE) {
                                prop.valleyY - 22f * prop.scale
                            } else {
                                prop.screenY + 8f * prop.scale
                            },
                            chaletScale = prop.scale,
                            yaw = yaw,
                            elapsedSec = elapsedSec,
                            warmLight = light,
                            wallTone = if (sceneId == GlobeSceneId.WINTER_VILLAGE) Color(0xFFB89E87) else Color(0xFFC9B59E),
                            timberTone = if (sceneId == GlobeSceneId.WINTER_VILLAGE) Color(0xFF4B3224) else Color(0xFF473022),
                            isHeroDetail = sceneId != GlobeSceneId.WINTER_VILLAGE,
                        )
                        ScenePropType.CHALET_UPPER_LEFT -> drawDecoratedChalet3D(
                            hx = prop.screenX,
                            hy = prop.valleyY - prop.elevation * prop.persp - 22f * prop.scale,
                            chaletScale = prop.scale,
                            yaw = yaw,
                            elapsedSec = elapsedSec,
                            warmLight = light,
                            wallTone = Color(0xFFA9927E),
                            timberTone = Color(0xFF4E3629),
                            isHeroDetail = false,
                        )
                        ScenePropType.CHALET_UPPER_RIGHT -> drawDecoratedChalet3D(
                            hx = prop.screenX,
                            hy = prop.valleyY - prop.elevation * prop.persp - 22f * prop.scale,
                            chaletScale = prop.scale,
                            yaw = yaw,
                            elapsedSec = elapsedSec,
                            warmLight = light,
                            wallTone = Color(0xFF8E7A6C),
                            timberTone = Color(0xFF422D22),
                            isHeroDetail = false,
                        )
                        ScenePropType.STREET_LANTERN -> drawStreetLantern3D(
                            lx = prop.screenX,
                            ly = if (sceneId == GlobeSceneId.WINTER_VILLAGE) {
                                prop.valleyY - 6f * prop.scale
                            } else {
                                prop.screenY + 26f * prop.scale
                            },
                            lanternScale = prop.scale,
                            warmLight = light,
                        )
                        ScenePropType.SLEIGH -> drawSleighAndReindeer3D(
                            sx = prop.screenX,
                            sy = prop.screenY + 22f * prop.scale,
                            sleighScale = prop.scale,
                            yaw = yaw,
                            warmLight = light,
                        )
                        ScenePropType.SNOWMAN -> drawSnowman(
                            sx = prop.screenX,
                            sy = prop.screenY,
                            snowmanScale = prop.scale,
                            yaw = yaw,
                        )
                    }
                }

                if (light > 0.01f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFFFFE0AA).copy(alpha = 0.20f * light),
                                1.0f to Color.Transparent,
                            ),
                            center = Offset(CX, CY + 125f),
                            radius = 195f,
                        ),
                        radius = DOME_RADIUS,
                        center = Offset(CX, CY),
                    )
                }

                drawSnowParticles(
                    particles = snowfallState.particles,
                    intensity = snowfallState.burstIntensity.value,
                    warmLight = light,
                )
            }

            drawGlassDomeOverlay(shimmerAlpha = snowfallState.glassShimmer.value, warmLight = light)
            drawPedestal(cosYaw = cosYaw, sinYaw = sinYaw, warmLight = light)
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
    elevation: Float = 0f,
    sortBias: Float = 0f,
): ProjectedProp {
    val rx = lx * cosYaw + lz * sinYaw
    val rz = -lx * sinYaw + lz * cosYaw
    val persp = (1f + rz / 680f).coerceIn(0.78f, 1.20f)
    val groundY = CY + 88f + (rz / 135f) * 14f
    val valleyY = groundY + 26f * persp
    return ProjectedProp(
        type = type,
        screenX = CX + rx,
        screenY = groundY - elevation * persp,
        valleyY = valleyY,
        rz = rz,
        sortRz = rz + sortBias,
        scale = baseScale * persp,
        persp = persp,
        elevation = elevation,
    )
}

private fun DrawScope.drawOuterGlow(warmLight: Float) {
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

    if (warmLight > 0.01f) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFD692).copy(alpha = 0.34f * warmLight),
                    0.48f to Color(0xFFF0AD5E).copy(alpha = 0.18f * warmLight),
                    1.0f to Color.Transparent,
                ),
                center = Offset(CX, CY + 46f),
                radius = DOME_RADIUS + 96f,
            ),
            radius = DOME_RADIUS + 96f,
            center = Offset(CX, CY + 46f),
        )
    }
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

private fun DrawScope.drawDomeInteriorBackground(sinYaw: Float, warmLight: Float) {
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

    if (warmLight > 0.01f) {
        drawCircle(
            color = Color(0xFF04060C).copy(alpha = 0.58f * warmLight),
            radius = DOME_RADIUS,
            center = Offset(CX, CY),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFDEA2).copy(alpha = 0.44f * warmLight),
                    0.45f to Color(0xFFE89442).copy(alpha = 0.21f * warmLight),
                    1.0f to Color.Transparent,
                ),
                center = Offset(CX, CY + 135f),
                radius = DOME_RADIUS * 1.15f,
            ),
            radius = DOME_RADIUS,
            center = Offset(CX, CY),
        )
    }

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

private fun DrawScope.drawSnowGround(sinYaw: Float, warmLight: Float) {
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

    if (warmLight > 0.01f) {
        drawPath(
            path = backHill,
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFE4AE).copy(alpha = 0.62f * warmLight),
                    0.45f to Color(0xFFF5BA6C).copy(alpha = 0.32f * warmLight),
                    1.0f to Color.Transparent,
                ),
                center = Offset(CX, CY + 188f),
                radius = 235f,
            ),
        )
    }

    val sparkles = listOf(
        Offset(CX - 145f - parallax * 0.5f, CY + 146f) to 2.2f,
        Offset(CX - 78f - parallax * 0.5f, CY + 132f) to 1.8f,
        Offset(CX + 62f - parallax * 0.5f, CY + 142f) to 2.4f,
        Offset(CX + 138f - parallax * 0.5f, CY + 156f) to 1.9f,
        Offset(CX - 30f - parallax * 0.5f, CY + 166f) to 2.0f,
        Offset(CX + 105f - parallax * 0.5f, CY + 174f) to 1.7f,
    )
    val sparkleColor = Color(
        red = 1f,
        green = 1f - 0.08f * warmLight,
        blue = 1f - 0.25f * warmLight,
        alpha = 0.85f,
    )
    for ((pos, r) in sparkles) {
        drawCircle(color = sparkleColor, radius = r, center = pos)
    }
}

private fun DrawScope.drawChristmasTree(
    tx: Float,
    ty: Float,
    treeScale: Float,
    yaw: Float,
) {
    val sinYaw = sin(yaw)
    val cosYaw = cos(yaw)

    withTransform({
        translate(left = tx, top = ty)
        scale(scaleX = treeScale, scaleY = treeScale, pivot = Offset.Zero)
    }) {
        // Тень на снегу под ёлкой
        drawOval(
            color = Color(0x5582A8C9),
            topLeft = Offset(-62f, 18f),
            size = Size(124f, 22f),
        )

        // Объёмный ствол с цилиндрическим бликом
        val trunkHighlightX = (0.42f + sinYaw * 0.14f).coerceIn(0.22f, 0.72f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF332115),
                    trunkHighlightX to Color(0xFF6A4831),
                    1.0f to Color(0xFF2B1B10),
                ),
                startX = -10f,
                endX = 10f,
            ),
            topLeft = Offset(-10f, 0f),
            size = Size(20f, 28f),
            cornerRadius = CornerRadius(3f, 3f),
        )

        val tiers = listOf(
            Triple(-12f, 72f, 68f) to Triple(Color(0xFF0E251F), Color(0xFF15322B), Color(0xFF214A3E)),
            Triple(-52f, 58f, 60f) to Triple(Color(0xFF133129), Color(0xFF1B4338), Color(0xFF2A6151)),
            Triple(-88f, 42f, 52f) to Triple(Color(0xFF183E33), Color(0xFF225445), Color(0xFF337560)),
        )

        for (tierIndex in tiers.indices) {
            val (geom, palette) = tiers[tierIndex]
            val (y, w, h) = geom
            val (darkCol, midCol, lightCol) = palette

            // Тёмное основание конуса яруса для объёма
            drawOval(
                color = Color(0xFF091A15),
                topLeft = Offset(-w, y - 5f),
                size = Size(w * 2f, 16f),
            )

            // Конус яруса с цилиндрическим градиентом
            val tierPath = Path().apply {
                moveTo(0f, y - h)
                lineTo(-w, y)
                quadraticTo(0f, y + 11f, w, y)
                close()
            }
            drawPath(
                path = tierPath,
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to lightCol,
                        0.38f to midCol,
                        1.0f to darkCol,
                    ),
                    startX = -w,
                    endX = w,
                ),
            )

            // Вращающиеся фактурные ветви по окружности конуса
            val ridgeCount = 4
            for (rIdx in 0 until ridgeCount) {
                val angle = yaw + tierIndex * 0.7f + rIdx * (PI.toFloat() * 2f / ridgeCount)
                val rz = cos(angle)
                if (rz > -0.1f) {
                    val rx = sin(angle)
                    val ridgeEndX = rx * w * 0.78f
                    val ridgeEndY = y + rz * 4.5f
                    drawLine(
                        color = Color(0xFF0C231D).copy(alpha = 0.25f + 0.25f * rz),
                        start = Offset(rx * 3f, y - h * 0.85f),
                        end = Offset(ridgeEndX, ridgeEndY),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Заснеженная макушка яруса со сдвигом при повороте
            val snowShift = sinYaw * w * 0.08f
            val snowCap = Path().apply {
                moveTo(0f, y - h)
                lineTo(-w * 0.42f + snowShift, y - h + h * 0.42f)
                quadraticTo(snowShift * 0.5f, y - h + h * 0.51f, w * 0.42f + snowShift, y - h + h * 0.42f)
                close()
            }
            drawPath(path = snowCap, color = Color(0xEBF2FAFF))
        }

        // Спиральная золотая гирлянда вокруг кроны
        val garlandBeads = 14
        for (i in 0 until garlandBeads) {
            val frac = i.toFloat() / (garlandBeads - 1).toFloat()
            val angle = frac * 6.5f + yaw
            val gz = cos(angle)
            if (gz > -0.15f) {
                val radiusAtY = 64f * (1f - frac * 0.72f)
                val gx = radiusAtY * sin(angle)
                val gy = -14f - frac * 112f + gz * 5.5f
                val visAlpha = (0.55f + 0.45f * gz).coerceIn(0.35f, 1f)
                drawCircle(
                    color = Color(0xFFF0BD81).copy(alpha = visAlpha * 0.35f),
                    radius = 4.2f,
                    center = Offset(gx, gy),
                )
                drawCircle(
                    color = Color(0xFFFFE1B0).copy(alpha = visAlpha),
                    radius = 2.1f,
                    center = Offset(gx, gy),
                )
            }
        }

        // Объёмные ёлочные шары, вращающиеся вокруг конуса
        val ornamentSpecs = listOf(
            Triple(-22f, 44f, 0.2f) to Color(0xFFF0BD81),
            Triple(-26f, 44f, 2.2f) to Color(0xFFE87A24),
            Triple(-20f, 46f, 4.3f) to Color(0xFFD94B38),
            Triple(-58f, 34f, 1.0f) to Color(0xFFE87A24),
            Triple(-62f, 34f, 3.1f) to Color(0xFFF0BD81),
            Triple(-55f, 35f, 5.1f) to Color(0xFF7EC8E3),
            Triple(-92f, 22f, 0.5f) to Color(0xFFF0BD81),
            Triple(-94f, 22f, 2.7f) to Color(0xFFD94B38),
            Triple(-90f, 23f, 4.7f) to Color(0xFFE87A24),
        )
        for ((spec, color) in ornamentSpecs) {
            val (baseY, orbitR, angleOffset) = spec
            val theta = angleOffset + yaw
            val oz = cos(theta)
            if (oz > -0.22f) {
                val ox = orbitR * sin(theta)
                val oy = baseY + oz * 5.5f
                val r = 4.0f * (0.82f + oz * 0.20f)
                drawCircle(color = color, radius = r, center = Offset(ox, oy))
                if (oz > 0.05f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f * oz),
                        radius = r * 0.34f,
                        center = Offset(ox - r * 0.32f, oy - r * 0.32f),
                    )
                }
            }
        }

        // Объёмная пятиконечная звезда с перспективным поворотом
        val starCenter = Offset(0f, -145f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0x88FFE1A8),
                    0.5f to Color(0x33F0BD81),
                    1.0f to Color.Transparent,
                ),
                center = starCenter,
                radius = 18f,
            ),
            radius = 18f,
            center = starCenter,
        )
        val starWidthScale = max(0.26f, abs(cosYaw))
        val starPath = Path().apply {
            val outerR = 9.5f
            val innerR = 4.2f
            for (k in 0 until 10) {
                val a = -PI.toFloat() / 2f + k * PI.toFloat() / 5f
                val rad = if (k % 2 == 0) outerR else innerR
                val px = starCenter.x + cos(a) * rad * starWidthScale
                val py = starCenter.y + sin(a) * rad
                if (k == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(path = starPath, color = Color(0xFFF6CB88))
    }
}

private fun DrawScope.drawBackTreeAndLantern(
    tx: Float,
    ty: Float,
    treeScale: Float,
    yaw: Float,
) {
    val cosYaw = cos(yaw)
    val sinYaw = sin(yaw)

    // Локальные координаты дерева и фонарика вращаются вокруг центра композиции
    val treeLx = -26f
    val treeLz = -8f
    val treeRx = treeLx * cosYaw + treeLz * sinYaw
    val treeRz = -treeLx * sinYaw + treeLz * cosYaw

    val lanternLx = 34f
    val lanternLz = 12f
    val lanternRx = lanternLx * cosYaw + lanternLz * sinYaw
    val lanternRz = -lanternLx * sinYaw + lanternLz * cosYaw

    fun drawLanternOnly() {
        withTransform({
            translate(
                left = tx + lanternRx * treeScale,
                top = ty + (8f + lanternRz * 0.14f) * treeScale,
            )
            scale(scaleX = treeScale, scaleY = treeScale, pivot = Offset.Zero)
        }) {
            // Тёплое свечение фонаря
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0x99F0BD81),
                        0.5f to Color(0x38E87A24),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(0f, -38f),
                    radius = 52f,
                ),
                radius = 52f,
                center = Offset(0f, -38f),
            )
            // Столбик
            drawRoundRect(
                color = Color(0xFF2E2218),
                topLeft = Offset(-3.5f, -50f),
                size = Size(7f, 64f),
                cornerRadius = CornerRadius(2f, 2f),
            )
            // Вращающийся кронштейн и подвес плафона
            val armEndX = 9f * cosYaw - 6f * sinYaw
            drawLine(
                color = Color(0xFF2E2218),
                start = Offset(0f, -49f),
                end = Offset(armEndX, -49f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
            )
            val lanternShiftX = armEndX * 0.45f
            // Плафон фонаря
            drawRoundRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFFFF1C9),
                        0.65f to Color(0xFFF0BD81),
                        1.0f to Color(0xFFD68938),
                    ),
                    center = Offset(lanternShiftX, -39f),
                    radius = 12f,
                ),
                topLeft = Offset(lanternShiftX - 9f, -47f),
                size = Size(18f, 18f),
                cornerRadius = CornerRadius(4f, 4f),
            )
            // Крышка фонаря и шапочка снега
            drawRoundRect(
                color = Color(0xFF1E242B),
                topLeft = Offset(lanternShiftX - 12f, -52f),
                size = Size(24f, 6f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawOval(
                color = Color(0xF0F2FAFF),
                topLeft = Offset(lanternShiftX - 10f, -54f),
                size = Size(20f, 5f),
            )
        }
    }

    fun drawTreeOnly() {
        drawChristmasTree(
            tx = tx + treeRx * treeScale,
            ty = ty + (treeRz * 0.14f) * treeScale,
            treeScale = treeScale,
            yaw = yaw + 1.1f,
        )
    }

    if (treeRz < lanternRz) {
        drawTreeOnly()
        drawLanternOnly()
    } else {
        drawLanternOnly()
        drawTreeOnly()
    }
}

private fun DrawScope.drawSnowman(
    sx: Float,
    sy: Float,
    snowmanScale: Float,
    yaw: Float,
) {
    val facingCos = cos(yaw)
    val facingSin = sin(yaw)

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

        // Проекция рук-веточек (передние/задние относительно тела)
        fun projectArm(side: Float, tipY: Float, twigEndY: Float): StickArm {
            val baseLx = side * 31f
            val baseLz = 5f
            val tipLx = side * 68f
            val tipLz = 16f
            val twigStartLx = side * 54f
            val twigStartLz = 12f
            val twigEndLx = side * 63f
            val twigEndLz = 19f

            val bx = baseLx * facingCos + baseLz * facingSin
            val tx = tipLx * facingCos + tipLz * facingSin
            val tsx = twigStartLx * facingCos + twigStartLz * facingSin
            val tex = twigEndLx * facingCos + twigEndLz * facingSin
            val tz = -tipLx * facingSin + tipLz * facingCos

            return StickArm(
                baseX = bx,
                baseY = -52f,
                tipX = tx,
                tipY = tipY + tz * 0.08f,
                twigStartX = tsx,
                twigStartY = -66f + tz * 0.05f,
                twigEndX = tex,
                twigEndY = twigEndY + tz * 0.08f,
                z = tz,
            )
        }

        fun drawArm(arm: StickArm) {
            val stickColor = if (arm.z < 0f) Color(0xFF47301E) else Color(0xFF5B3E28)
            drawLine(stickColor, Offset(arm.baseX, arm.baseY), Offset(arm.tipX, arm.tipY), strokeWidth = 4.5f, cap = StrokeCap.Round)
            drawLine(stickColor, Offset(arm.twigStartX, arm.twigStartY), Offset(arm.twigEndX, arm.twigEndY), strokeWidth = 4.0f, cap = StrokeCap.Round)
        }

        val leftArm = projectArm(side = -1f, tipY = -76f, twigEndY = -82f)
        val rightArm = projectArm(side = 1f, tipY = -72f, twigEndY = -78f)

        // Хвостик шарфа на спине/груди
        val scarfColor = Color(0xFFB83A2D)
        val scarfTailAngle = yaw + 0.42f
        val scarfTailZ = cos(scarfTailAngle)
        val scarfTailCenterX = 18f * sin(scarfTailAngle)
        val scarfTailW = 13f * (0.65f + 0.35f * abs(scarfTailZ))

        fun drawScarfTail() {
            drawRoundRect(
                color = if (scarfTailZ < 0f) Color(0xFF8F291F) else scarfColor,
                topLeft = Offset(scarfTailCenterX - scarfTailW / 2f, -74f),
                size = Size(scarfTailW, 30f),
                cornerRadius = CornerRadius(5f, 5f),
            )
        }

        // Задние руки рисуются до туловища
        if (leftArm.z < 0f) drawArm(leftArm)
        if (rightArm.z < 0f) drawArm(rightArm)

        // Нижний шар
        drawSnowSphere(0f, 14f, 48f)

        // Задний хвостик шарфа прячется за туловищем при виде со спины
        if (scarfTailZ < 0f) {
            drawScarfTail()
        }

        // Средний шар (туловище)
        drawSnowSphere(0f, -48f, 36f)

        // Передние руки рисуются поверх туловища
        if (leftArm.z >= 0f) drawArm(leftArm)
        if (rightArm.z >= 0f) drawArm(rightArm)

        // Пуговицы на сфере туловища
        if (facingCos > -0.15f) {
            val buttonColor = Color(0xFF1E252B)
            val buttonRadiusX = 3.6f * max(0.35f, facingCos)
            val buttonX = 34.5f * facingSin
            for (by in listOf(-44f, -26f, -8f)) {
                drawOval(
                    color = buttonColor,
                    topLeft = Offset(buttonX - buttonRadiusX, by - 3.6f),
                    size = Size(buttonRadiusX * 2f, 7.2f),
                )
            }
        }

        // Морковка, выглядывающая из-за силуэта головы на повороте 3/4 со спины
        val noseBaseX = 25f * facingSin
        val noseTipX = 6f * facingCos + 48f * facingSin
        if (facingCos <= -0.08f && abs(noseTipX) > 25.5f) {
            val backCarrot = Path().apply {
                moveTo(noseBaseX, -101f)
                lineTo(noseTipX, -96f)
                lineTo(noseBaseX, -93f)
                close()
            }
            drawPath(path = backCarrot, color = Color(0xFFD46917))
        }

        // Голова
        drawSnowSphere(0f, -100f, 26f)

        // Воротник шарфа с цилиндрической светотенью
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF8C271D),
                    0.45f to Color(0xFFCC4436),
                    1.0f to Color(0xFF822219),
                ),
                startX = -25f,
                endX = 25f,
            ),
            topLeft = Offset(-25f, -79f),
            size = Size(50f, 13f),
            cornerRadius = CornerRadius(6.5f, 6.5f),
        )
        if (scarfTailZ >= 0f) {
            drawScarfTail()
        }

        // Глаза и улыбка оборачиваются вокруг сферической головы
        val eyeColor = Color(0xFF1A2026)
        for (eyeOffsetAngle in listOf(-0.36f, 0.36f)) {
            val eyeTheta = yaw + eyeOffsetAngle
            val ez = cos(eyeTheta)
            if (ez > 0.08f) {
                val ex = 25.2f * sin(eyeTheta)
                val rx = 3.1f * ez
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(ex - rx, -106f - 3.1f),
                    size = Size(rx * 2f, 6.2f),
                )
                if (ez > 0.42f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = 0.9f,
                        center = Offset(ex - rx * 0.3f, -107.2f),
                    )
                }
            }
        }

        val smileSpecs = listOf(
            -0.34f to -92.0f,
            -0.14f to -89.2f,
            0.14f to -89.2f,
            0.34f to -92.0f,
        )
        for ((angleOffset, syPos) in smileSpecs) {
            val theta = yaw + angleOffset
            val sz = cos(theta)
            if (sz > 0.12f) {
                val mx = 25.0f * sin(theta)
                val mr = 1.8f * sz
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(mx - mr, syPos - 1.8f),
                    size = Size(mr * 2f, 3.6f),
                )
            }
        }

        // Передний/профильный 3D-нос морковкой
        if (facingCos > -0.08f) {
            val carrotPath = Path().apply {
                moveTo(noseBaseX, -101f)
                lineTo(noseTipX, -96f)
                lineTo(noseBaseX, -93f)
                close()
            }
            drawPath(path = carrotPath, color = Color(0xFFE87A24))
            val baseRx = max(1.8f, 3.6f * abs(facingCos))
            drawOval(
                color = Color(0xFFF58D38),
                topLeft = Offset(noseBaseX - baseRx, -101f),
                size = Size(baseRx * 2f, 8f),
            )
        }

        // Цилиндр с овальными полями и сдвигающимся бликом
        drawOval(
            color = Color(0xFF181D23),
            topLeft = Offset(-27f, -126f),
            size = Size(54f, 11f),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF181D23),
                    (0.45f + facingSin * 0.12f).coerceIn(0.2f, 0.8f) to Color(0xFF313B46),
                    1.0f to Color(0xFF14181E),
                ),
                startX = -17f,
                endX = 17f,
            ),
            topLeft = Offset(-17f, -153f),
            size = Size(34f, 30f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawOval(
            color = Color(0xFF2B343E),
            topLeft = Offset(-17f, -156f),
            size = Size(34f, 7f),
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFB58851),
                    0.5f to Color(0xFFF0BD81),
                    1.0f to Color(0xFF9E703B),
                ),
                startX = -17f,
                endX = 17f,
            ),
            topLeft = Offset(-17f, -131f),
            size = Size(34f, 5.5f),
        )
    }
}

private fun DrawScope.drawSnowParticles(
    particles: List<SnowParticle>,
    intensity: Float,
    warmLight: Float,
) {
    for (i in particles.indices) {
        val p = particles[i]
        val depthScale = 0.85f + (p.z + 1f) * 0.16f
        val r = p.radius * depthScale
        val alpha = min(1f, (p.alpha + intensity * 0.15f) * (0.75f + (p.z + 1f) * 0.16f))
        val warmthZone = ((p.y - (CY - 70f)) / 240f).coerceIn(0f, 1f) * warmLight

        if (warmthZone > 0.06f) {
            drawCircle(
                color = Color(0xFFFFDA98).copy(alpha = alpha * 0.34f * warmthZone),
                radius = r * 1.9f,
                center = Offset(p.x, p.y),
            )
        } else if (p.depth >= 0.72f || p.z > 0.45f) {
            drawCircle(
                color = Color(0xFFF4FAFF).copy(alpha = alpha * 0.22f),
                radius = r * 1.75f,
                center = Offset(p.x, p.y),
            )
        }
        val flakeColor = Color(
            red = (244f + 11f * warmthZone) / 255f,
            green = (250f - 6f * warmthZone) / 255f,
            blue = (255f - 32f * warmthZone) / 255f,
            alpha = alpha,
        )
        drawCircle(
            color = flakeColor,
            radius = r,
            center = Offset(p.x, p.y),
        )
    }
}

private fun DrawScope.drawGlassDomeOverlay(
    shimmerAlpha: Float,
    warmLight: Float,
) {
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

    if (warmLight > 0.01f) {
        val warmArcRadius = DOME_RADIUS - 10f
        drawArc(
            color = Color(0xFFFFD692).copy(alpha = 0.36f * warmLight),
            startAngle = 28.8f,
            sweepAngle = 122.4f,
            useCenter = false,
            topLeft = Offset(CX - warmArcRadius, CY - warmArcRadius),
            size = Size(warmArcRadius * 2f, warmArcRadius * 2f),
            style = Stroke(width = 8f, cap = StrokeCap.Round),
        )
    }

    val rimColor = if (warmLight > 0.05f) {
        Color(
            red = (201f + 48f * warmLight) / 255f,
            green = (230f - 16f * warmLight) / 255f,
            blue = (255f - 88f * warmLight) / 255f,
            alpha = 0.55f + shimmerAlpha * 0.35f,
        )
    } else {
        Color(0xFFC9E6FF).copy(alpha = 0.55f + shimmerAlpha * 0.35f)
    }
    drawCircle(
        color = rimColor,
        radius = DOME_RADIUS,
        center = Offset(CX, CY),
        style = Stroke(width = 3f),
    )
}

private fun DrawScope.drawPedestal(
    cosYaw: Float,
    sinYaw: Float,
    warmLight: Float,
) {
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

    if (warmLight > 0.01f) {
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.25f to Color(0xFFFFE0A8).copy(alpha = 0.45f * warmLight),
                    0.50f to Color(0xFFFFF4D4).copy(alpha = 0.78f * warmLight),
                    0.75f to Color(0xFFFFE0A8).copy(alpha = 0.45f * warmLight),
                    1.0f to Color.Transparent,
                ),
                startX = CX - 170f,
                endX = CX + 170f,
            ),
            topLeft = Offset(CX - 170f, topY + 1f),
            size = Size(340f, 8f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }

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
