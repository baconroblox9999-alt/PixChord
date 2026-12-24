package com.pixchord.ui.player

import android.content.Context

/**
 * No-op stand-ins for sharedUi's AutoMix artwork effects
 * (ui/player/ArtworkMeshBackdrop.kt prefetchAutoMixArtwork and
 * ui/player/AutoMixAmbient.kt discardBlockedAutoMixAmbient, BitChord
 * GPL-3.0). The mesh/ambient artwork machinery returns with the Player
 * pass; the playback service only calls these to warm and fence covers,
 * so doing nothing here changes no audio behaviour.
 */
suspend fun prefetchAutoMixArtwork(
    context: Context,
    imageUrl: String,
    generation: Long,
    prepareCover: (Long) -> Boolean,
    prepareMiniCover: (Long) -> Boolean,
    isStillArmed: (Long) -> Boolean,
) = Unit

fun discardBlockedAutoMixAmbient(allows: (Long) -> Boolean) = Unit
