package com.nadinee.snowglobe

import kotlin.math.PI
import kotlin.random.Random

/**
 * Модель одной снежинки внутри стеклянного купола.
 * Координаты [x], [y] и [baseX] выражены в логическом пространстве 720×880.
 */
data class SnowParticle(
    var x: Float,
    var y: Float,
    var baseX: Float,
    val radius: Float,
    val speedY: Float,
    val driftAmp: Float,
    val driftFreq: Float,
    val phase: Float,
    val alpha: Float,
    val depth: Float,
) {
    companion object {
        const val LOGICAL_WIDTH = 720f
        const val LOGICAL_HEIGHT = 880f
        const val DOME_CENTER_X = LOGICAL_WIDTH / 2f
        const val DOME_CENTER_Y = 356f
        const val DOME_RADIUS = 280f

        fun create(randomY: Boolean, random: Random = Random): SnowParticle {
            val depth = random.nextFloat() // 0 = далеко/мелкая, 1 = близко/крупная
            val radius = 1.4f + depth * 3.4f
            val speedY = 26f + depth * 48f
            val driftAmp = 6f + (1f - depth) * 12f
            val driftFreq = 0.8f + random.nextFloat() * 1.1f
            val phase = random.nextFloat() * (2f * PI.toFloat())
            val alpha = 0.42f + depth * 0.55f

            val x = DOME_CENTER_X + (random.nextFloat() * 2f - 1f) * (DOME_RADIUS - 10f)
            val y = if (randomY) {
                (DOME_CENTER_Y - DOME_RADIUS) + random.nextFloat() * (DOME_RADIUS * 1.92f)
            } else {
                (DOME_CENTER_Y - DOME_RADIUS - 10f) - random.nextFloat() * 40f
            }

            return SnowParticle(
                x = x,
                y = y,
                baseX = x,
                radius = radius,
                speedY = speedY,
                driftAmp = driftAmp,
                driftFreq = driftFreq,
                phase = phase,
                alpha = alpha,
                depth = depth,
            )
        }
    }
}
