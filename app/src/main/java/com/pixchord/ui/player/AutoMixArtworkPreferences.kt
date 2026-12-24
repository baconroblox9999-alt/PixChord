package com.pixchord.ui.player

/**
 * Saved choices plus in-memory fences for mixes interrupted by a preference change.
 * Copied from sharedUi ui/player/AutoMixArtworkPreferences.kt (BitChord,
 * GPL-3.0); the composable gate reader arrives with the Player pass.
 */
data class AutoMixArtworkPreferences(
    // Both off until the listener turns them on: AutoMix audio does not depend on them.
    val artTransition: Boolean = false,
    val miniPlayerTransition: Boolean = false,
    val skipArtworkThrough: Long = 0L,
    val skipMiniThrough: Long = 0L,
) {
    internal fun gate(automix: Boolean, mini: Boolean = false) = AutoMixArtworkGate(
        enabled = automix && (if (mini) miniPlayerTransition else artTransition),
        skipThrough = if (mini) skipMiniThrough else skipArtworkThrough,
    )

    fun allows(automix: Boolean, generation: Long, mini: Boolean = false): Boolean =
        gate(automix, mini).allows(generation)
}

internal data class AutoMixArtworkGate(val enabled: Boolean = true, val skipThrough: Long = 0L) {
    fun allows(generation: Long) = enabled && generation > skipThrough
}
