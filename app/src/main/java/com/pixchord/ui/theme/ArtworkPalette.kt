package com.pixchord.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * PixChord stub: colours that came with the artwork rather than from
 * decoding it (Apple Music publishes a background and a text/accent colour
 * for every artist photograph). Copied from sharedUi's
 * ui/theme/ArtworkPalette.kt (BitChord, GPL-3.0); the full palette
 * extraction machinery arrives with the Player/Library passes.
 */
@Immutable
data class ArtworkKeyColors(val background: Color, val accent: Color)
