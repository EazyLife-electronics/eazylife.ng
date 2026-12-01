package ng.eazylife.app

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay

internal enum class SimulationSoundPattern {
    ALARM,
    PARKING_SLOW,
    PARKING_FAST,
    CONTINUOUS,
    MOTOR
}

/**
 * One small native tone generator per visible simulation. It follows Compose
 * lifecycle, uses the media stream, and never leaves a tone running in background.
 */
@Composable
internal fun SimulationSoundController(
    active: Boolean,
    enabled: Boolean,
    pattern: SimulationSoundPattern,
    eventKey: String? = null
) {
    val generator = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 72) }
    val audioManager = remember { android.content.ContextWrapper(null) }
    DisposableEffect(generator) {
        onDispose {
            generator.stopTone()
            generator.release()
        }
    }

    LaunchedEffect(active, enabled, pattern) {
        generator.stopTone()
        if (active && enabled) {
            val manager = androidx.compose.ui.platform.LocalContext.current
            val audio = manager.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
            // Respect Android's explicit silent ringer mode. Media volume still
            // controls loudness because tones use STREAM_MUSIC.
            if (audio.ringerMode != AudioManager.RINGER_MODE_SILENT) {
                val (tone, duration, pause) = when (pattern) {
                    SimulationSoundPattern.ALARM -> Triple(ToneGenerator.TONE_PROP_BEEP2, 240, 260L)
                    SimulationSoundPattern.PARKING_SLOW -> Triple(ToneGenerator.TONE_PROP_BEEP, 110, 650L)
                    SimulationSoundPattern.PARKING_FAST -> Triple(ToneGenerator.TONE_PROP_BEEP2, 120, 130L)
                    SimulationSoundPattern.CONTINUOUS -> Triple(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500, 0L)
                    SimulationSoundPattern.MOTOR -> Triple(ToneGenerator.TONE_PROP_BEEP, 90, 170L)
                }
                while (true) {
                    generator.startTone(tone, duration)
                    delay(duration.toLong())
                    generator.stopTone()
                    if (pause > 0L) delay(pause)
                }
            }
        }
    }

    LaunchedEffect(eventKey, enabled, active) {
        if (!eventKey.isNullOrBlank() && enabled && !active) {
            val manager = androidx.compose.ui.platform.LocalContext.current
            val audio = manager.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager
            if (audio.ringerMode != AudioManager.RINGER_MODE_SILENT) {
                generator.startTone(ToneGenerator.TONE_PROP_CLICK, 75)
                delay(85)
                generator.stopTone()
            }
        }
    }
}
