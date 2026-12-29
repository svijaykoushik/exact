package com.even.calculator.haptics

import androidx.compose.runtime.Composable

/** A click handler that vibrates with [pulse] and then does [onClick], for controls that are not calculator keys. */
@Composable
internal fun pulsing(pulse: Pulse = Pulse.Tap, onClick: () -> Unit): () -> Unit {
    val haptics = LocalHaptics.current
    return {
        haptics.play(pulse)
        onClick()
    }
}
