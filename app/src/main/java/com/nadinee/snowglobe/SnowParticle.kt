package com.nadinee.snowglobe

import kotlin.math.PI
import kotlin.random.Random

/**
 * Модель снежинки с двумерной скоростью [vx], [vy] и глубиной [z] (-1..1)
 * для объёмного вращения, инерции и завихрений внутри шара.
 */
data class SnowParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val baseSpeedY: Float,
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
            val radius = 1.2f + depth * 4.2f
            val baseSpeedY = 24f + depth * 52f
            val driftAmp = 10f + (1f - depth) * 15f
            val driftFreq = 0.8f + random.nextFloat() * 1.15f
            val phase = random.nextFloat() * (2f * PI.toFloat())
            val alpha = 0.38f + depth * 0.58f
            val z = (depth - 0.5f) * 2f

            val x = DOME_CENTER_X + (random.nextFloat() * 2f - 1f) * (DOME_RADIUS - 14f)
            val y = if (randomY) {
                (DOME_CENTER_Y - DOME_RADIUS) + random.nextFloat() * (DOME_RADIUS * 1.92f)
            } else {
                (DOME_CENTER_Y - DOME_RADIUS - 10f) - random.nextFloat() * 40f
            }

            return SnowParticle(
                x = x,
                y = y,
                z = z,
                vx = 0f,
                vy = baseSpeedY,
                radius = radius,
                baseSpeedY = baseSpeedY,
                driftAmp = driftAmp,
                driftFreq = driftFreq,
                phase = phase,
                alpha = alpha,
                depth = depth,
            )
        }
    }
}
