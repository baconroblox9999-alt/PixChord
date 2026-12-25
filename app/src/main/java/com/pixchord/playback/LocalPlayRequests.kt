package com.pixchord.playback

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * One-shot hand-off for files opened from outside the app (file managers,
 * VIEW intents): MainActivity resolves the URI to a [Song] via
 * LocalMediaRepository and drops it here; the shell plays it on the same
 * MediaController queue as streamed tracks and clears the slot.
 */
object LocalPlayRequests {
    val latest = MutableStateFlow<Song?>(null)
}
