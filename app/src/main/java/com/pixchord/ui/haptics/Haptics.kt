package com.pixchord.ui.haptics

import android.content.Context

/**
 * What a touch *meant*, not what it should feel like. Copied from sharedUi
 * ui/haptics/Haptics.kt (BitChord, GPL-3.0). The buzz itself is a no-op in
 * this pass: the [Haptics] handle returns with the Player pass, which also
 * restores [HapticsSettings] sync from the new Settings UI.
 */
enum class Haptic {
    Tick,
    Tap,
    Select,
    ToggleOn,
    ToggleOff,
    SkipNext,
    SkipPrevious,
    Resume,
    Pause,
    Expand,
    Slam,
    TrackChange,
}

/** The app-level haptic switch, kept in step with PixChord's own setting. */
object HapticsSettings {
    @Volatile var enabled: Boolean = true
}

/** A handle on the device's motor. No-op until the Player pass wires the real one. */
class Haptics {
    fun play(haptic: Haptic) = Unit

    /** Plays a haptic for a playback state change. No-op until the Player pass. */
    fun playPlayback(haptic: Haptic) = Unit
}

fun hapticsFor(context: Context): Haptics = Haptics()
