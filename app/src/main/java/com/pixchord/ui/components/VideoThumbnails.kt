package com.pixchord.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The "Square video thumbnails" setting, as every surface that sizes a music
 * video reads it. Copied from sharedUi ui/components/Common.kt (BitChord,
 * GPL-3.0); AppSettings syncs it in the Settings pass.
 */
object VideoThumbnails {
    var square by mutableStateOf(false)
}
