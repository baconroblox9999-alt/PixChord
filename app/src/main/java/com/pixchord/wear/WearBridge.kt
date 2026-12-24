package com.pixchord.wear

import android.content.Context
import androidx.media3.common.Player
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import com.pixchord.playback.cast.NoSpeaker
import com.pixchord.playback.cast.RemoteSpeaker
import com.pixchord.widget.MediaWidgetSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * PixChord stub for the Wear OS bridge: the wear module is not built in
 * 1.3.3 (phone-only), so watch output is always inactive. LanConnect only
 * reads [watchOutput] and calls [leaveWatchOutput]; both are no-ops here.
 * The real bridge returns with the Wear pass.
 */
object WearBridge {

    data class WatchOutput(val active: Boolean = false)

    private val _watchOutput = MutableStateFlow(WatchOutput())
    val watchOutput: StateFlow<WatchOutput> = _watchOutput

    fun leaveWatchOutput() {
        _watchOutput.value = WatchOutput()
    }

    /** No-op stub: the real bridge hands the stream factory to the watch. */
    fun attachStreams(factory: DataSource.Factory?) = Unit

    /** No-op stub: the real bridge releases the phone speaker for the watch. */
    fun releaseSpeaker() = Unit

    /** Whether a watch session is up. Always false until the Wear pass. */
    val watchSession: StateFlow<Boolean> = MutableStateFlow(false)

    /** The watch as the speaker: [NoSpeaker] until the Wear pass. */
    fun createSpeaker(
        context: Context,
        scope: CoroutineScope,
        localPlayer: () -> ExoPlayer?,
        onChanged: () -> Unit,
    ): RemoteSpeaker = NoSpeaker

    /** No-op stub: the real bridge forwards the snapshot to the watch. */
    internal fun publish(context: Context, snapshot: MediaWidgetSnapshot, player: Player, playing: Boolean?) = Unit

    /** No-op stub: the real bridge re-sends the player's state to the watch. */
    fun republish(context: Context, player: Player) = Unit
}
