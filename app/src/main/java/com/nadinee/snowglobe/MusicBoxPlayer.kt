package com.nadinee.snowglobe

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

enum class MusicTrackId {
    JINGLE_BELLS,
    CHRISTMAS_TREE_RU,
    SILENT_NIGHT,
    SUGAR_PLUM,
    WE_WISH_YOU,
}

private data class MusicNote(
    val melodyHz: Double,
    val bassHz: Double,
    val durationSec: Double,
)

/**
 * Встроенная полифоническая музыкальная шкатулка без внешних MP3-файлов.
 * Поддерживает переключение мелодии для каждого снежного шара.
 */
@Stable
class MusicBoxPlayer {
    var isPlaying by mutableStateOf(false)
        private set

    var currentTrack by mutableStateOf(MusicTrackId.JINGLE_BELLS)
        private set

    private var userEnabled = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    fun setTrack(trackId: MusicTrackId) {
        if (currentTrack == trackId) return
        currentTrack = trackId
        if (userEnabled) {
            stopPlayback()
            startPlayback()
        }
    }

    fun toggle() {
        userEnabled = !userEnabled
        if (userEnabled) {
            startPlayback()
        } else {
            stopPlayback()
        }
    }

    internal fun onResume() {
        if (userEnabled && playJob == null) {
            startPlayback()
        }
    }

    internal fun onPause() {
        stopPlayback()
    }

    internal fun release() {
        userEnabled = false
        stopPlayback()
        scope.cancel()
    }

    private fun startPlayback() {
        if (playJob != null) return
        val trackToPlay = currentTrack
        isPlaying = true
        playJob = scope.launch {
            val sampleRate = 44100
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val bufferSize = maxOf(minBuf, sampleRate / 2)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                isPlaying = false
                playJob = null
                return@launch
            }

            try {
                track.play()
                val sequence = buildSequence(trackToPlay)
                var index = 0
                while (isActive) {
                    val note = sequence[index]
                    val pcm = renderNotePcm(note, sampleRate)
                    var written = 0
                    while (written < pcm.size && isActive) {
                        val chunk = min(2048, pcm.size - written)
                        val res = track.write(pcm, written, chunk)
                        if (res <= 0) break
                        written += res
                    }
                    index = (index + 1) % sequence.size
                }
            } catch (_: Throwable) {
                // Игнорируем прерывание при остановке или смене трека
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.stop()
                } catch (_: Throwable) {
                }
                track.release()
            }
        }
    }

    private fun stopPlayback() {
        isPlaying = false
        playJob?.cancel()
        playJob = null
    }

    private fun renderNotePcm(note: MusicNote, sampleRate: Int): ShortArray {
        val totalSamples = (note.durationSec * sampleRate).toInt().coerceAtLeast(1)
        val out = ShortArray(totalSamples)
        val twoPi = 2.0 * PI

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val attack = min(1.0, t / 0.008)

            var sample = 0.0
            if (note.melodyHz > 0.0) {
                val env = attack * exp(-3.6 * t)
                val f = note.melodyHz
                sample += env * (
                        0.68 * sin(twoPi * f * t) +
                                0.22 * sin(twoPi * 2.0 * f * t) * exp(-4.8 * t) +
                                0.08 * sin(twoPi * 3.0 * f * t) * exp(-7.5 * t)
                        )
            }
            if (note.bassHz > 0.0) {
                val bassEnv = attack * exp(-2.4 * t)
                val bf = note.bassHz
                sample += bassEnv * (
                        0.34 * sin(twoPi * bf * t) +
                                0.08 * sin(twoPi * 2.0 * bf * t) * exp(-4.0 * t)
                        )
            }

            val tailSamples = totalSamples - i
            val tailFade = if (tailSamples < 220) tailSamples / 220.0 else 1.0
            val clamped = (sample * tailFade * 0.42).coerceIn(-0.98, 0.98)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun buildSequence(trackId: MusicTrackId): List<MusicNote> = when (trackId) {
        MusicTrackId.JINGLE_BELLS -> buildJingleBells()
        MusicTrackId.CHRISTMAS_TREE_RU -> buildChristmasTreeRu()
        MusicTrackId.SILENT_NIGHT -> buildSilentNight()
        MusicTrackId.SUGAR_PLUM -> buildSugarPlumFairy()
        MusicTrackId.WE_WISH_YOU -> buildWeWishYou()
    }

    private fun buildJingleBells(): List<MusicNote> {
        val c4 = 261.63
        val f3 = 174.61
        val g3 = 196.00
        val e5 = 659.25
        val d5 = 587.33
        val c5 = 523.25
        val g5 = 783.99
        val f5 = 698.46
        val q = 0.34
        val h = 0.68
        val w = 1.02

        return listOf(
            MusicNote(e5, c4, q),
            MusicNote(e5, 0.0, q),
            MusicNote(e5, c4, h),
            MusicNote(e5, g3, q),
            MusicNote(e5, 0.0, q),
            MusicNote(e5, c4, h),
            MusicNote(e5, c4, q),
            MusicNote(g5, 0.0, q),
            MusicNote(c5, c4, q * 1.35),
            MusicNote(d5, g3, q * 0.65),
            MusicNote(e5, c4, w),
            MusicNote(0.0, 0.0, q * 0.4),

            MusicNote(f5, f3, q),
            MusicNote(f5, 0.0, q),
            MusicNote(f5, f3, q * 1.35),
            MusicNote(f5, 0.0, q * 0.65),
            MusicNote(f5, c4, q),
            MusicNote(e5, 0.0, q),
            MusicNote(e5, c4, q),
            MusicNote(e5, 0.0, q * 0.5),
            MusicNote(e5, 0.0, q * 0.5),
            MusicNote(e5, g3, q),
            MusicNote(d5, 0.0, q),
            MusicNote(d5, g3, q),
            MusicNote(e5, 0.0, q),
            MusicNote(d5, g3, h),
            MusicNote(g5, g3, h),

            MusicNote(e5, c4, q),
            MusicNote(e5, 0.0, q),
            MusicNote(e5, c4, h),
            MusicNote(e5, g3, q),
            MusicNote(e5, 0.0, q),
            MusicNote(e5, c4, h),
            MusicNote(e5, c4, q),
            MusicNote(g5, 0.0, q),
            MusicNote(c5, c4, q * 1.35),
            MusicNote(d5, g3, q * 0.65),
            MusicNote(e5, c4, w),
            MusicNote(0.0, 0.0, q * 0.4),

            MusicNote(f5, f3, q),
            MusicNote(f5, 0.0, q),
            MusicNote(f5, f3, q * 1.35),
            MusicNote(f5, 0.0, q * 0.65),
            MusicNote(f5, c4, q),
            MusicNote(e5, 0.0, q),
            MusicNote(e5, c4, q),
            MusicNote(e5, 0.0, q * 0.5),
            MusicNote(e5, 0.0, q * 0.5),
            MusicNote(g5, g3, q),
            MusicNote(g5, 0.0, q),
            MusicNote(f5, g3, q),
            MusicNote(d5, 0.0, q),
            MusicNote(c5, c4, w),
            MusicNote(0.0, 0.0, q * 0.6),
        )
    }

    private fun buildSilentNight(): List<MusicNote> {
        val c4 = 261.63
        val f3 = 174.61
        val g3 = 196.00
        val d5 = 587.33
        val e5 = 659.25
        val f5 = 698.46
        val g5 = 783.99
        val a5 = 880.00
        val b5 = 987.77
        val c6 = 1046.50
        val d6 = 1174.66
        val e6 = 1318.51
        val f6 = 1396.91
        val c5 = 523.25
        val q = 0.44

        return listOf(
            MusicNote(g5, c4, q * 1.5),
            MusicNote(a5, 0.0, q * 0.5),
            MusicNote(g5, g3, q),
            MusicNote(e5, c4, q * 3.0),

            MusicNote(g5, c4, q * 1.5),
            MusicNote(a5, 0.0, q * 0.5),
            MusicNote(g5, g3, q),
            MusicNote(e5, c4, q * 3.0),

            MusicNote(d6, g3, q * 2.0),
            MusicNote(d6, 0.0, q),
            MusicNote(b5, g3, q * 3.0),

            MusicNote(c6, c4, q * 2.0),
            MusicNote(c6, 0.0, q),
            MusicNote(g5, c4, q * 3.0),

            MusicNote(a5, f3, q * 2.0),
            MusicNote(a5, 0.0, q),
            MusicNote(c6, f3, q * 1.5),
            MusicNote(b5, 0.0, q * 0.5),
            MusicNote(a5, f3, q),
            MusicNote(g5, c4, q * 1.5),
            MusicNote(a5, 0.0, q * 0.5),
            MusicNote(g5, g3, q),
            MusicNote(e5, c4, q * 3.0),

            MusicNote(a5, f3, q * 2.0),
            MusicNote(a5, 0.0, q),
            MusicNote(c6, f3, q * 1.5),
            MusicNote(b5, 0.0, q * 0.5),
            MusicNote(a5, f3, q),
            MusicNote(g5, c4, q * 1.5),
            MusicNote(a5, 0.0, q * 0.5),
            MusicNote(g5, g3, q),
            MusicNote(e5, c4, q * 3.0),

            MusicNote(d6, g3, q * 2.0),
            MusicNote(d6, 0.0, q),
            MusicNote(f6, g3, q * 1.5),
            MusicNote(d6, 0.0, q * 0.5),
            MusicNote(b5, g3, q),
            MusicNote(c6, c4, q * 3.0),
            MusicNote(e6, c4, q * 3.0),

            MusicNote(c6, c4, q),
            MusicNote(g5, g3, q),
            MusicNote(e5, c4, q),
            MusicNote(g5, g3, q * 1.5),
            MusicNote(f5, 0.0, q * 0.5),
            MusicNote(d5, g3, q),
            MusicNote(c5, c4, q * 3.5),
            MusicNote(0.0, 0.0, q * 0.8),
        )
    }

    private fun buildSugarPlumFairy(): List<MusicNote> {
        val g3 = 196.00
        val a3 = 220.00
        val b3 = 246.94
        val c4 = 261.63
        val d4 = 293.66
        val e4 = 329.63

        val b4 = 493.88
        val c5 = 523.25
        val cs5 = 554.37
        val d5 = 587.33
        val ds5 = 622.25
        val e5 = 659.25
        val fs5 = 739.99
        val g5 = 783.99
        val a5 = 880.00
        val b5 = 987.77
        val e = 0.24

        return listOf(
            MusicNote(g5, e4, e),
            MusicNote(e5, 0.0, e),
            MusicNote(g5, b3, e * 2.0),
            MusicNote(fs5, e4, e * 2.0),
            MusicNote(ds5, b3, e * 2.0),

            MusicNote(e5, e4, e * 2.0),
            MusicNote(d5, 0.0, e),
            MusicNote(d5, 0.0, e),
            MusicNote(d5, g3, e * 2.0),

            MusicNote(cs5, 0.0, e),
            MusicNote(cs5, 0.0, e),
            MusicNote(cs5, a3, e * 2.0),

            MusicNote(c5, 0.0, e),
            MusicNote(c5, 0.0, e),
            MusicNote(c5, c4, e * 2.0),

            MusicNote(b4, b3, e),
            MusicNote(e5, 0.0, e),
            MusicNote(c5, c4, e),
            MusicNote(e5, 0.0, e),
            MusicNote(b4, b3, e * 3.0),
            MusicNote(0.0, 0.0, e),

            MusicNote(g5, e4, e),
            MusicNote(e5, 0.0, e),
            MusicNote(g5, b3, e * 2.0),
            MusicNote(fs5, d4, e * 2.0),
            MusicNote(b5, b3, e * 2.0),

            MusicNote(g5, e4, e * 2.0),
            MusicNote(e5, 0.0, e),
            MusicNote(fs5, 0.0, e),
            MusicNote(g5, c4, e * 2.0),

            MusicNote(fs5, 0.0, e),
            MusicNote(g5, 0.0, e),
            MusicNote(a5, a3, e * 2.0),

            MusicNote(g5, b3, e),
            MusicNote(fs5, 0.0, e),
            MusicNote(e5, e4, e * 2.0),

            MusicNote(ds5, b3, e),
            MusicNote(e5, 0.0, e),
            MusicNote(fs5, 0.0, e),
            MusicNote(ds5, b3, e),
            MusicNote(e5, e4, e * 3.5),
            MusicNote(0.0, 0.0, e),
        )
    }

    private fun buildChristmasTreeRu(): List<MusicNote> {
        val f3 = 174.61
        val g3 = 196.00
        val c4 = 261.63
        val d4 = 293.66
        val g4 = 392.00
        val a4 = 440.00
        val b4 = 493.88
        val c5 = 523.25
        val d5 = 587.33
        val e5 = 659.25
        val f5 = 698.46
        val a5 = 880.00
        val yl = 0.36

        return listOf(
            MusicNote(g4, c4, yl),
            MusicNote(e5, c4, yl),
            MusicNote(e5, g3, yl),
            MusicNote(d5, g3, yl),
            MusicNote(e5, c4, yl),
            MusicNote(c5, c4, yl),
            MusicNote(g4, g3, yl),
            MusicNote(g4, 0.0, yl),

            MusicNote(g4, c4, yl),
            MusicNote(e5, c4, yl),
            MusicNote(e5, f3, yl),
            MusicNote(f5, f3, yl),
            MusicNote(d5, g3, yl),
            MusicNote(a5, d4, yl * 2.0),
            MusicNote(0.0, 0.0, yl * 0.5),

            MusicNote(a5, f3, yl),
            MusicNote(f5, f3, yl),
            MusicNote(f5, g3, yl),
            MusicNote(d5, g3, yl),
            MusicNote(c5, c4, yl),
            MusicNote(b4, g3, yl),
            MusicNote(a4, f3, yl),
            MusicNote(g4, g3, yl),

            MusicNote(a4, f3, yl),
            MusicNote(f5, f3, yl),
            MusicNote(e5, c4, yl),
            MusicNote(d5, g3, yl),
            MusicNote(c5, c4, yl * 2.5),
            MusicNote(0.0, 0.0, yl * 0.8),
        )
    }

    private fun buildWeWishYou(): List<MusicNote> {
        val f3 = 174.61
        val g3 = 196.00
        val a3 = 220.00
        val c4 = 261.63
        val d4 = 293.66
        val g4 = 392.00
        val a4 = 440.00
        val b4 = 493.88
        val c5 = 523.25
        val d5 = 587.33
        val e5 = 659.25
        val f5 = 698.46
        val ww = 0.34

        return listOf(
            MusicNote(g4, c4, ww),
            MusicNote(c5, c4, ww),
            MusicNote(c5, 0.0, ww * 0.5),
            MusicNote(d5, 0.0, ww * 0.5),
            MusicNote(c5, g3, ww * 0.5),
            MusicNote(b4, 0.0, ww * 0.5),
            MusicNote(a4, f3, ww),
            MusicNote(a4, 0.0, ww),

            MusicNote(a4, f3, ww),
            MusicNote(d5, d4, ww),
            MusicNote(d5, 0.0, ww * 0.5),
            MusicNote(e5, 0.0, ww * 0.5),
            MusicNote(d5, g3, ww * 0.5),
            MusicNote(c5, 0.0, ww * 0.5),
            MusicNote(b4, g3, ww),
            MusicNote(g4, 0.0, ww),

            MusicNote(g4, g3, ww),
            MusicNote(e5, c4, ww),
            MusicNote(e5, 0.0, ww * 0.5),
            MusicNote(f5, 0.0, ww * 0.5),
            MusicNote(e5, a3, ww * 0.5),
            MusicNote(d5, 0.0, ww * 0.5),
            MusicNote(c5, a3, ww),
            MusicNote(a4, f3, ww),

            MusicNote(g4, g3, ww * 0.5),
            MusicNote(g4, 0.0, ww * 0.5),
            MusicNote(a4, f3, ww),
            MusicNote(d5, g3, ww),
            MusicNote(b4, g3, ww),
            MusicNote(c5, c4, ww * 2.2),
            MusicNote(0.0, 0.0, ww * 0.8),
        )
    }
}

@Composable
fun rememberMusicBoxPlayer(): MusicBoxPlayer {
    val player = remember { MusicBoxPlayer() }
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }

    DisposableEffect(player, lifecycleOwner) {
        if (lifecycleOwner != null) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> player.onResume()
                    Lifecycle.Event.ON_PAUSE -> player.onPause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                player.release()
            }
        } else {
            onDispose {
                player.release()
            }
        }
    }

    return player
}
