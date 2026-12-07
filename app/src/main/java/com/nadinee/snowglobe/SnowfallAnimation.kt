package com.nadinee.snowglobe

import android.content.Context
import android.content.ContextWrapper
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Управляет 2D-физикой снежинок в жидкости внутри купола,
 * реакцией на нажатие и реалистичным перемешиванием при тряске телефона.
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

    // Горизонтальный наклон телефона (-0.45..0.45) для естественного сноса снежинок
    var tiltX by mutableFloatStateOf(0f)
        internal set

    private var swirlDirection = 1f

    fun triggerBurst() {
        swirlDirection = if (Random.nextBoolean()) 1f else -1f
        applySwirlImpulse(
            accelX = (Random.nextFloat() - 0.5f) * 260f,
            accelY = -420f,
            swirlStrength = 340f,
        )
        burstVersion += 1L
        isBurstActive = true
    }

    /**
     * Передаёт частицам реальный импульс от ускорения телефона + вихревое закручивание
     * внутри сферического купола.
     */
    internal fun applyShakeImpulse(
        linearAccelX: Float,
        linearAccelY: Float,
        linearAccelZ: Float,
    ) {
        val magnitude = hypot(hypot(linearAccelX, linearAccelY), linearAccelZ)
        if (magnitude < SHAKE_THRESHOLD) return

        val normalized = ((magnitude - SHAKE_THRESHOLD) / 14f).coerceIn(0.15f, 1.8f)

        // В экранных координатах: наклон/толчок вправо даёт положительный X, вверх — отрицательный Y
        val impulseX = (-linearAccelX * 34f).coerceIn(-520f, 520f)
        val impulseY = (linearAccelY * 34f - normalized * 140f).coerceIn(-580f, 380f)

        if (linearAccelX > 1.5f) swirlDirection = -1f
        else if (linearAccelX < -1.5f) swirlDirection = 1f

        applySwirlImpulse(
            accelX = impulseX,
            accelY = impulseY,
            swirlStrength = normalized * 240f,
        )

        burstVersion += 1L
        isBurstActive = true
    }

    private fun applySwirlImpulse(
        accelX: Float,
        accelY: Float,
        swirlStrength: Float,
    ) {
        val cx = SnowParticle.DOME_CENTER_X
        val cy = SnowParticle.DOME_CENTER_Y

        for (i in particles.indices) {
            val p = particles[i]
            val dx = p.x - cx
            val dy = p.y - cy
            val dist = hypot(dx, dy).coerceAtLeast(12f)

            // Тангенциальный вектор завихрения внутри шара
            val tx = (-dy / dist) * swirlDirection
            val ty = (dx / dist) * swirlDirection

            val inertiaFactor = 0.65f + p.depth * 0.7f
            val jitterX = (Random.nextFloat() - 0.5f) * swirlStrength * 0.45f
            val jitterY = (Random.nextFloat() - 0.5f) * swirlStrength * 0.45f

            p.vx = (p.vx + (accelX + tx * swirlStrength) * inertiaFactor + jitterX)
                .coerceIn(-MAX_VELOCITY, MAX_VELOCITY)
            p.vy = (p.vy + (accelY + ty * swirlStrength) * inertiaFactor + jitterY)
                .coerceIn(-MAX_VELOCITY, MAX_VELOCITY)
        }
    }

    internal fun advanceParticles(dtSeconds: Float, elapsedSeconds: Float) {
        val intensity = burstIntensity.value
        val cx = SnowParticle.DOME_CENTER_X
        val cy = SnowParticle.DOME_CENTER_Y
        val domeR = SnowParticle.DOME_RADIUS

        for (i in particles.indices) {
            val p = particles[i]

            val targetVy = p.baseSpeedY * (1f + intensity * 1.15f)
            val flutter = sin(elapsedSeconds * p.driftFreq + p.phase) *
                    p.driftAmp * (1f + intensity * 0.75f)
            val targetVx = flutter + tiltX * (70f + p.depth * 55f)

            // Вязкое сопротивление жидкости плавно гасит импульс встряхивания
            val dampX = min(1f, LIQUID_DRAG * dtSeconds)
            val dampY = min(1f, LIQUID_DRAG * 0.85f * dtSeconds)
            p.vx += (targetVx - p.vx) * dampX
            p.vy += (targetVy - p.vy) * dampY

            p.x += p.vx * dtSeconds
            p.y += p.vy * dtSeconds

            // Плавный перенос снежинок, опустившихся ниже основания купола
            if (p.vy > 0f && p.y > cy + domeR + 12f) {
                p.y = cy - domeR - 10f - Random.nextFloat() * 18f
                p.x = cx + (Random.nextFloat() * 2f - 1f) * (domeR - 18f)
                p.vx *= 0.35f
                continue
            }

            // Мягкое отражение от внутренних стенок стеклянного купола при сильной тряске
            val dx = p.x - cx
            val dy = p.y - cy
            val dist = hypot(dx, dy)
            val maxR = domeR - p.radius - 4f
            if (dist > maxR && dist > 0.001f) {
                val nx = dx / dist
                val ny = dy / dist
                p.x = cx + nx * maxR
                p.y = cy + ny * maxR

                val outwardDot = p.vx * nx + p.vy * ny
                if (outwardDot > 0f) {
                    p.vx -= 1.45f * outwardDot * nx
                    p.vy -= 1.45f * outwardDot * ny
                }
            }
        }
        frameTick += 1L
    }

    companion object {
        const val PARTICLE_COUNT = 135
        const val BURST_RAMP_MS = 220
        const val BURST_HOLD_MS = 1800L
        const val BURST_DECAY_MS = 2800
        private const val SHAKE_THRESHOLD = 2.4f
        private const val LIQUID_DRAG = 2.15f
        private const val MAX_VELOCITY = 760f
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

    // Непрерывный цикл обновления 2D-физики частиц по кадрам дисплея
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

    // Отслеживание тряски и наклона телефона через акселерометр с учётом жизненного цикла
    ShakeSensorEffect(snowfallState = state)

    // Плавное затухание усиленного режима после нажатия или встряхивания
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

@Composable
private fun ShakeSensorEffect(snowfallState: SnowfallState) {
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }

    DisposableEffect(context, lifecycleOwner, snowfallState) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose {}
        }

        val gravity = FloatArray(3)
        var initialized = false
        var lastImpulseMs = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]

                if (!initialized) {
                    gravity[0] = ax
                    gravity[1] = ay
                    gravity[2] = az
                    initialized = true
                    return
                }

                // Фильтр нижних частот для выделения гравитации и линейного ускорения тряски
                val alpha = 0.8f
                gravity[0] = alpha * gravity[0] + (1f - alpha) * ax
                gravity[1] = alpha * gravity[1] + (1f - alpha) * ay
                gravity[2] = alpha * gravity[2] + (1f - alpha) * az

                val linearX = ax - gravity[0]
                val linearY = ay - gravity[1]
                val linearZ = az - gravity[2]

                snowfallState.tiltX = (-gravity[0] / SensorManager.GRAVITY_EARTH)
                    .coerceIn(-0.45f, 0.45f)

                val nowMs = System.currentTimeMillis()
                if (nowMs - lastImpulseMs >= 75L) {
                    val mag = hypot(hypot(linearX, linearY), linearZ)
                    if (mag >= 2.4f) {
                        lastImpulseMs = nowMs
                        snowfallState.applyShakeImpulse(
                            linearAccelX = linearX,
                            linearAccelY = linearY,
                            linearAccelZ = linearZ,
                        )
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        }

        fun unregister() {
            sensorManager.unregisterListener(listener)
            initialized = false
        }

        if (lifecycleOwner != null) {
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                register()
            }
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> register()
                    Lifecycle.Event.ON_PAUSE -> unregister()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                unregister()
            }
        } else {
            register()
            onDispose {
                unregister()
            }
        }
    }
}

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}
