package com.pixchord.ui

import androidx.compose.runtime.Composable
import com.music.bitchord.data.settings.LibrarySort
import com.pixchord.data.settings.AppSettings
import kotlinx.coroutines.flow.StateFlow

/**
 * PixChord's [AppUiHost] implementation for the new app module: delegates
 * straight to the ported [AppSettings] flows. Downloaded-id marks arrive
 * with the Library port (Step C); until then the set is empty.
 */
object AndroidAppUiHost : AppUiHost {
    override val swipeToPlayNext: StateFlow<Boolean> = AppSettings.swipeToPlayNext
    override val pinnedPlaylists: StateFlow<List<String>> = AppSettings.pinnedPlaylists
    override val librarySort: StateFlow<LibrarySort> = AppSettings.librarySort

    @Composable
    override fun downloadedIds(): Set<String> = emptySet()
}
