package com.nadinee.snowglobe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

/**
 * Управляет состоянием частиц снега, интенсивностью усиленного снегопада при нажатии
 * и плавным возвращением к обычному режиму без сбоев при повторных нажатиях.
 */
@Stable
class SnowfallState(
    val particles: List<SnowParticle>,
) {
    val burstIntensity = Animatable(0f)
    val glassShimmer = Animatable(0f)

    var burstVersion by mutableLongStateOf(0L)
        private set

    var isBurstActive by mutableStateOf(false)
        internal set

    var frameTick by mutableLongStateOf(0L)
        private set

    fun triggerBurst() {
        burstVersion += 1L
        isBurstActive = true
    }

    internal fun advanceParticles(dtSeconds: Float, elapsedSeconds: Float) {
        val intensity = burstIntensity.value
        val speedMult = BASE_SPEED_MULT + intensity * (BURST_SPEED_MULT - BASE_SPEED_MULT)

        for (i in particles.indices) {
            val p = particles[i]
            p.y += p.speedY * speedMult * dtSeconds
            val sway = sin(elapsedSeconds * p.driftFreq + p.phase) *
                    p.driftAmp * (1f + intensity * 0.65f)
            p.x = p.baseX + sway

            if (p.y > SnowParticle.DOME_CENTER_Y + SnowParticle.DOME_RADIUS + 12f) {
                p.y = SnowParticle.DOME_CENTER_Y - SnowParticle.DOME_RADIUS - 12f -
                        Random.nextFloat() * 18f
                p.baseX = SnowParticle.DOME_CENTER_X +
                        (Random.nextFloat() * 2f - 1f) * (SnowParticle.DOME_RADIUS - 12f)
                p.x = p.baseX
            }
        }
        frameTick += 1L
    }

    companion object {
        const val PARTICLE_COUNT = 135
        const val BASE_SPEED_MULT = 1.0f
        const val BURST_SPEED_MULT = 3.6f
        const val BURST_RAMP_MS = 220
        const val BURST_HOLD_MS = 1800L
        const val BURST_DECAY_MS = 2800
    }
}

@Composable
fun rememberSnowfallAnimation(): SnowfallState {
    val state = remember {
        val list = List(SnowfallState.PARTICLE_COUNT) {
            SnowParticle.create(randomY = true)
        }
        SnowfallState(list)
    }

    // Непрерывный цикл обновления частиц по кадрам дисплея
    LaunchedEffect(state) {
        var lastNanos = withFrameNanos { it }
        val startNanos = lastNanos
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = frameNanos
                val elapsedSec = (frameNanos - startNanos) / 1_000_000_000f
                state.advanceParticles(dtSeconds = dt, elapsedSeconds = elapsedSec)
            }
        }
    }

    // Реакция на нажатие: повторное нажатие перезапускает эффект плавно с текущего значения
    LaunchedEffect(state.burstVersion) {
        if (state.burstVersion == 0L) return@LaunchedEffect

        state.glassShimmer.snapTo(0.45f)
        state.burstIntensity.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = SnowfallState.BURST_RAMP_MS,
                easing = FastOutSlowInEasing,
            ),
        )
        state.glassShimmer.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 550, easing = LinearEasing),
        )
        delay(SnowfallState.BURST_HOLD_MS)
        state.isBurstActive = false
        state.burstIntensity.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = SnowfallState.BURST_DECAY_MS,
                easing = FastOutSlowInEasing,
            ),
        )
    }

    return state
}
