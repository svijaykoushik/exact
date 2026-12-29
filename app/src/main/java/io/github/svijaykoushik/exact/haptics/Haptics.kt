package io.github.svijaykoushik.exact.haptics

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.compose.runtime.staticCompositionLocalOf

/** The two vibrations of the app: a short tick for ordinary actions, a long buzz for those that destroy something. */
internal enum class Pulse(val timings: LongArray) {
    // off, on in milliseconds
    Tap(longArrayOf(0, 80)),
    Destructive(longArrayOf(0, 120)),
}

internal fun interface Haptics {
    fun play(pulse: Pulse)
}

/** Silent unless the activity (or a test) provides an implementation. */
internal val LocalHaptics = staticCompositionLocalOf { Haptics {} }

/** How a pulse reaches the motor. */
internal enum class Delivery { None, TouchUsage, Sonification }

/**
 * From API 33 the system applies the touch-feedback setting to a vibration marked as touch; before that the app
 * has to check the setting itself ([touchFeedbackOn] is only asked then).
 */
internal fun delivery(sdk: Int, hasVibrator: Boolean, touchFeedbackOn: () -> Boolean): Delivery = when {
    !hasVibrator -> Delivery.None
    sdk >= Build.VERSION_CODES.TIRAMISU -> Delivery.TouchUsage
    touchFeedbackOn() -> Delivery.Sonification
    else -> Delivery.None
}

internal class DeviceHaptics(private val context: Context) : Haptics {
    private val vibrator: Vibrator? = context.getSystemService(Vibrator::class.java)

    override fun play(pulse: Pulse) {
        val motor = vibrator ?: return
        val how = delivery(Build.VERSION.SDK_INT, motor.hasVibrator(), ::touchFeedbackOn)
        if (how == Delivery.None) return
        val effect = VibrationEffect.createWaveform(pulse.timings, -1)
        if (how == Delivery.TouchUsage && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            motor.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else {
            @Suppress("DEPRECATION")
            motor.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
        }
    }

    @Suppress("DEPRECATION")
    private fun touchFeedbackOn(): Boolean =
        Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
}
