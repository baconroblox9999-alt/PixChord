package com.pixchord.ui.player

/*
 * PixChord full player (Step C2) — structure from PixelPlayerOSS
 * (lostf1sh/PixelPlayerOSS: app/src/main/java/com/lostf1sh/
 * pixelplayeross/presentation/components/player/FullPlayerContent.kt,
 * presentation/components/subcomps/PlayerSeekBar.kt): artwork stage,
 * title row, seek bar, transport row, overlaying the shell.
 * Artwork-driven tinting follows Metrolist (MetrolistGroup/Metrolist:
 * androidApp/src/main/kotlin/com/metrolist/android/ui/theme/
 * PlayerColorExtractor.kt) — the stage background is lerped toward the
 * artwork's average colour instead of a fixed palette.
 * Lyrics word sweep follows Metrolist's synced-lyrics presentation
 * (androidApp/src/main/kotlin/com/metrolist/android/ui/components/
 * LyricsScreen.kt pattern) over BitChord's LyricLine/LyricWord timings.
 */

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.LyricsRepository
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import com.pixchord.playback.beginRadioQueue
import com.pixchord.playback.commitRadioQueue
import com.pixchord.playback.playSongs
import com.pixchord.playback.rememberPlayerState
import com.pixchord.playback.toggleShuffle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FullPlayer(controller: MediaController?, onClose: () -> Unit) {
    BackHandler { onClose() }
    val state = rememberPlayerState(controller)
    val song = state.song
    val scope = rememberCoroutineScope()
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var radioBusy by remember { mutableStateOf(false) }

    if (song == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    val posMs = state.position.positionMs
    val durationMs = state.durationMs
    val tint = rememberArtworkTint(song.thumbnailUrl)
    val stageBg = if (tint != null) {
        lerp(MaterialTheme.colorScheme.background, tint, 0.38f)
    } else {
        MaterialTheme.colorScheme.background
    }

    val startRadio: (Song) -> Unit = { seedSong ->
        val c = controller
        if (c != null && !radioBusy) {
            radioBusy = true
            scope.launch {
                try {
                    val related = YtMusicRepository.radio(seedSong.videoId).getOrNull().orEmpty()
                    if (related.isNotEmpty()) {
                        val seed = seedSong.copy(
                            radioName = seedSong.title,
                            playbackSource = seedSong.title,
                            playbackSourceType = PlaybackSourceType.SHARED_LINK,
                            playbackSourceId = seedSong.videoId,
                        )
                        val queue = listOf(seed) + related.filter { it.videoId != seedSong.videoId }
                        c.beginRadioQueue()
                        c.playSongs(queue, 0)
                        runCatching { c.commitRadioQueue() }
                    }
                } finally {
                    radioBusy = false
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(stageBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close player")
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = song.albumName ?: "",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(2f),
            )
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Player menu")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (radioBusy) "Loading radio…" else "Start radio") },
                        enabled = !radioBusy,
                        onClick = {
                            menuOpen = false
                            startRadio(song)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Queue") },
                        onClick = {
                            menuOpen = false
                            showQueue = true
                        },
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (showLyrics) {
                PlayerLyrics(song = song, positionMs = posMs, durationMs = durationMs, isPlaying = state.isPlaying)
            } else {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                )
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (song.artist.isNotBlank()) {
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = { showLyrics = !showLyrics }) {
                Icon(
                    Icons.Rounded.Lyrics,
                    contentDescription = "Lyrics",
                    tint = if (showLyrics) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { showQueue = true }) {
                Icon(
                    Icons.Rounded.QueueMusic,
                    contentDescription = "Queue",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        PlayerScrubber(
            positionMs = posMs,
            durationMs = durationMs,
            onSeek = { controller?.seekTo(it) },
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val shuffled = controller?.shuffleModeEnabled == true
            IconButton(onClick = { controller?.toggleShuffle() }) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (shuffled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { controller?.seekToPreviousMediaItem() }, enabled = state.hasPrevious) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(34.dp))
            }
            BouncyPlayPause(isPlaying = state.isPlaying, onClick = {
                controller?.let { if (state.isPlaying) it.pause() else it.play() }
            })
            IconButton(onClick = { controller?.seekToNextMediaItem() }, enabled = state.hasNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = {
                controller?.let {
                    it.repeatMode = when (it.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                }
            }) {
                Icon(
                    if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
    }

    if (showQueue) {
        QueueSheet(
            queue = state.queue,
            currentIndex = state.queueIndex,
            onDismiss = { showQueue = false },
            onSelect = { index ->
                controller?.let {
                    it.seekTo(index, 0L)
                    it.play()
                }
                showQueue = false
                showLyrics = false
            },
        )
    }
}

@Composable
private fun BouncyPlayPause(isPlaying: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, label = "playScale")
    Box(
        Modifier
            .size(74.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            modifier = Modifier.size(38.dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun PlayerScrubber(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableStateOf(0L) }
    // Right after a restore the position can arrive before the duration;
    // clamp so the thumb does not pin to the far end over a 0:00 total.
    val shownRaw = if (scrubbing) scrubValue else positionMs
    val shown = if (durationMs > 0) shownRaw.coerceIn(0L, durationMs) else 0L
    Column {
        Slider(
            value = shown.toFloat(),
            onValueChange = {
                scrubbing = true
                scrubValue = it.toLong()
            },
            onValueChangeFinished = {
                onSeek(scrubValue)
                scrubbing = false
            },
            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
            enabled = durationMs > 0,
        )
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = formatMs(shown),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = formatMs(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000).toInt()
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}

/** Average colour of the artwork, sampled down to 8x8; null when unavailable. */
@Composable
private fun rememberArtworkTint(url: String?): Color? {
    var tint by remember(url) { mutableStateOf<Color?>(null) }
    LaunchedEffect(url) {
        tint = null
        if (url.isNullOrBlank()) return@LaunchedEffect
        tint = withContext(Dispatchers.IO) {
            runCatching {
                // Software bitmap straight off the wire: Coil may hand back a
                // hardware bitmap, whose pixels cannot be sampled.
                val bmp = java.net.URL(url).openStream().use { input ->
                    android.graphics.BitmapFactory.decodeStream(input)
                } ?: return@runCatching null
                val small = Bitmap.createScaledBitmap(bmp, 8, 8, true)
                var r = 0L; var g = 0L; var b = 0L; var n = 0
                for (x in 0 until small.width) {
                    for (y in 0 until small.height) {
                        val px = small.getPixel(x, y)
                        if (android.graphics.Color.alpha(px) < 128) continue
                        r += android.graphics.Color.red(px); g += android.graphics.Color.green(px); b += android.graphics.Color.blue(px); n++
                    }
                }
                if (n == 0) null else Color(
                    (r / n).toInt() / 255f,
                    (g / n).toInt() / 255f,
                    (b / n).toInt() / 255f,
                )
            }.getOrNull()
        }
    }
    return tint
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSheet(
    queue: List<Song>,
    currentIndex: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "Queue",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${queue.size} songs",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
        }
        if (queue.isEmpty()) {
            Text(
                text = "Nothing queued yet.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            )
        } else {
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                itemsIndexed(queue) { index, item ->
                    val isCurrent = index == currentIndex
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(index) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.artist.isNotBlank()) {
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isCurrent) {
                            Text(
                                text = "Playing",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerLyrics(song: Song, positionMs: Long, durationMs: Long, isPlaying: Boolean) {
    var lines by remember(song.videoId) { mutableStateOf<List<LyricLine>?>(null) }
    var failed by remember(song.videoId) { mutableStateOf(false) }
    LaunchedEffect(song.videoId, durationMs > 0) {
        failed = false
        val result = runCatching {
            LyricsRepository.lyrics(
                videoId = song.videoId,
                title = song.title,
                artist = song.artist,
                durationMs = durationMs.coerceAtLeast(0L),
                // Keep searching past a merely line-synced answer for one
                // with word timings (the sweep needs them).
                prioritizeSyllableSync = true,
            )
        }.getOrNull()
        if (result == null) {
            failed = true
            lines = emptyList()
        } else {
            lines = result.lines
        }
    }

    val current = lines
    when {
        current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        failed || current.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No lyrics found for this song.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        else -> {
            val activeIndex = current.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
            val listState = rememberLazyListState()
            // BitChord behaviour (verified on device): the sung line is pinned
            // at the top slot and the list JUMPS straight to it when the line
            // changes — no animated glide.
            LaunchedEffect(activeIndex) {
                runCatching { listState.scrollToItem(activeIndex, -12) }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 24.dp),
            ) {
                itemsIndexed(current) { index, line ->
                    if (!line.isGap) {
                        LyricsLineText(
                            line = line,
                            nextTimeMs = current.getOrNull(index + 1)?.timeMs,
                            distance = index - activeIndex,
                            isActive = index == activeIndex,
                            isPast = index < activeIndex,
                            positionMs = positionMs,
                            isPlaying = isPlaying,
                        )
                    } else {
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }
}


/**
 * How far through [line] the singing has got, as a fractional character index.
 * Word-timed lines use the model's own [LyricLine.revealedChars] (the same
 * pacing BitChord's player sweep reads); line-only lines are swept across
 * their slot so the highlight still drags instead of popping whole.
 */
private fun revealedCharsFor(line: LyricLine, nextTimeMs: Long?, positionMs: Long): Float {
    if (line.words.isNotEmpty()) return line.revealedChars(positionMs)
    if (positionMs < line.timeMs) return 0f
    val end = line.sungUntilMs ?: nextTimeMs ?: (positionMs + 3000L)
    val span = (end - line.timeMs).coerceAtLeast(1L)
    val frac = ((positionMs - line.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    return frac * line.text.length
}

/**
 * X of fractional character [chars] on [visualLine], laid across its timed
 * piece (syllable/word span) at a steady rate — the same constant-rate wipe
 * as sharedUi PlayerLyrics.horizontalAt, simplified to the line's own spans.
 */
private fun horizontalAtLite(
    layout: androidx.compose.ui.text.TextLayoutResult,
    chars: Float,
    visualLine: Int,
    spans: List<IntRange>,
    lineStart: Int,
    lineEndAll: Int,
): Float {
    val word = spans.firstOrNull { chars >= it.first && chars < it.last + 1 }
    if (word != null && word.first >= lineStart && word.last + 1 <= lineEndAll) {
        val from = layout.getHorizontalPosition(word.first, usePrimaryDirection = false)
        val to = layout.getHorizontalPosition(word.last + 1, usePrimaryDirection = false)
        return from + (to - from) * (chars - word.first) / (word.last + 1 - word.first)
    }
    val index = chars.toInt().coerceIn(lineStart, lineEndAll)
    val here = layout.getHorizontalPosition(index, usePrimaryDirection = false)
    val next = if (index + 1 <= lineEndAll) layout.getHorizontalPosition(index + 1, usePrimaryDirection = false)
    else layout.getLineRight(visualLine)
    return here + (next - here) * (chars - index)
}

/**
 * One lyric line, swept like BitChord's: a dim copy underneath and a lit copy
 * clipped to the sung prefix, the cut moving continuously across each timed
 * piece (sharedUi ui/player/PlayerLyrics.kt sweepTo). The displayed position
 * is tweened between the player's ~2Hz ticks so the edge glides instead of
 * stepping.
 */
@Composable
private fun LyricsLineText(
    line: LyricLine,
    nextTimeMs: Long?,
    distance: Int,
    isActive: Boolean,
    isPast: Boolean,
    positionMs: Long,
    isPlaying: Boolean,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val variant = MaterialTheme.colorScheme.onSurfaceVariant
    val fullText = remember(line) {
        line.background?.let { "${line.text}  (${it.text})" } ?: line.text
    }
    // One fixed size for every line: growing the sung line would change item
    // heights and make the autoscroll judder at each line change.
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
    )
    val modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 7.dp)

    if (!isActive) {
        // BitChord fades and blurs lines away with distance from the sung
        // one (verified on device): the past scrolls off the top, the
        // future dissolves downward.
        val off = kotlin.math.abs(distance)
        val alpha = if (isPast) {
            (0.55f - off * 0.16f).coerceAtLeast(0.05f)
        } else {
            (0.48f - (off - 1) * 0.11f).coerceAtLeast(0.07f)
        }
        val blurRadius = if (distance in 2..3) ((distance - 1) * 3).dp else 0.dp
        Text(
            text = fullText,
            style = textStyle,
            color = (if (isPast) onSurface else variant).copy(alpha = alpha),
            textAlign = if (line.alignment == com.music.bitchord.data.lyrics.LyricAlignment.End) {
                androidx.compose.ui.text.style.TextAlign.End
            } else {
                androidx.compose.ui.text.style.TextAlign.Start
            },
            modifier = modifier.blur(blurRadius, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded),
        )
        return
    }

    var layout by remember(line.timeMs, fullText) { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    // The sweep edge runs on a per-frame clock anchored at the last player
    // tick: tweening between the ~2Hz position reports made the edge speed
    // pulse at every tick (visible judder). Extrapolating from the tick at
    // display rate keeps the wipe at one constant speed.
    var tickPosMs by remember(line.timeMs, fullText) { mutableFloatStateOf(positionMs.toFloat()) }
    var tickNanos by remember(line.timeMs, fullText) { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(positionMs) {
        tickPosMs = positionMs.toFloat()
        tickNanos = System.nanoTime()
    }
    var frameNanos by remember(line.timeMs, fullText) { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(line.timeMs, fullText) {
        while (true) {
            withFrameNanos { frameNanos = it }
        }
    }
    val displayMs = if (isPlaying) {
        tickPosMs + ((frameNanos - tickNanos) / 1_000_000f).coerceAtLeast(0f)
    } else {
        tickPosMs
    }
    val sweepModifier = Modifier.drawWithContent {
        val l = layout
        if (l == null) {
            drawContent()
            return@drawWithContent
        }
        val revealed = revealedCharsFor(line, nextTimeMs, displayMs.toLong().coerceAtMost(nextTimeMs ?: Long.MAX_VALUE))
        if (revealed <= 0f) return@drawWithContent
        val len = l.layoutInput.text.length
        if (revealed >= len.toFloat()) {
            drawContent()
            return@drawWithContent
        }
        for (visual in 0 until l.lineCount) {
            val start = l.getLineStart(visual)
            val endAll = l.getLineEnd(visual, false)
            if (revealed <= start) break
            val left = l.getLineLeft(visual)
            val right = l.getLineRight(visual)
            val x = if (revealed >= endAll) {
                right
            } else {
                horizontalAtLite(l, revealed, visual, line.sweepSpans, start, endAll)
            }
            val safeX = x.coerceIn(left, right)
            if (safeX <= left) continue
            val draw: () -> Unit = { drawContent() }
            clipRect(left, l.getLineTop(visual), safeX, l.getLineBottom(visual)) {
                draw()
            }
        }
    }
    Box(modifier) {
        Text(
            text = fullText,
            style = textStyle,
            color = variant.copy(alpha = 0.45f),
            textAlign = if (line.alignment == com.music.bitchord.data.lyrics.LyricAlignment.End) {
                androidx.compose.ui.text.style.TextAlign.End
            } else {
                androidx.compose.ui.text.style.TextAlign.Start
            },
            onTextLayout = { layout = it },
        )
        Text(
            text = fullText,
            style = textStyle,
            color = onSurface,
            textAlign = if (line.alignment == com.music.bitchord.data.lyrics.LyricAlignment.End) {
                androidx.compose.ui.text.style.TextAlign.End
            } else {
                androidx.compose.ui.text.style.TextAlign.Start
            },
            modifier = sweepModifier,
        )
    }
}
