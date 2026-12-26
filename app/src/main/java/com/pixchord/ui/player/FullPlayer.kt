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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import kotlin.math.roundToInt

/**
 * One-line text that scrolls horizontally when it overflows its bounds
 * (long titles/artists in mini and full player); short text stands still.
 */
@Composable
internal fun MarqueeText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(modifier.clipToBounds()) {
        val maxWPx = constraints.maxWidth
        // Intrinsic width with unbounded constraints (a laid-out Text
        // reports the constrained width, hiding the overflow).
        val textWPx = remember(text, style, measurer) {
            measurer.measure(
                androidx.compose.ui.text.AnnotatedString(text),
                style = style,
                maxLines = 1,
                softWrap = false,
                constraints = androidx.compose.ui.unit.Constraints(maxWidth = Int.MAX_VALUE),
            ).size.width
        }
        val overflowPx = (textWPx - maxWPx).coerceAtLeast(0)
        if (overflowPx <= 0) {
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
            )
        } else {
            val anim = remember(text, overflowPx) { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(text, overflowPx) {
                while (true) {
                    anim.snapTo(0f)
                    kotlinx.coroutines.delay(1800)
                    anim.animateTo(
                        -overflowPx.toFloat(),
                        androidx.compose.animation.core.tween(
                            (overflowPx * 14).coerceIn(1200, 10000),
                            easing = androidx.compose.animation.core.LinearEasing,
                        ),
                    )
                    kotlinx.coroutines.delay(600)
                }
            }
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer { translationX = anim.value },
            )
        }
    }
}

@Composable
fun FullPlayer(controller: MediaController?, onClose: () -> Unit) {
    BackHandler { onClose() }
    val state = rememberPlayerState(controller)
    val song = state.song
    val scope = rememberCoroutineScope()
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showCast by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var radioBusy by remember { mutableStateOf(false) }

    if (song == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    val posMs = state.position.positionMs
    val durationMs = state.durationMs
    val tint = rememberArtworkTint(song.thumbnailUrl)
    // Metrolist stage colours (observed on device): near-black base mixed
    // toward the artwork average, chips lifted from it, accent lightened
    // from it for the big pill controls.
    val stageBg = if (tint != null) {
        lerp(Color(0xFF101010), tint, 0.42f)
    } else {
        MaterialTheme.colorScheme.background
    }
    val chipBg = lerp(stageBg, Color.White, 0.13f)
    val accent = if (tint != null) lerp(tint, Color.White, 0.45f) else MaterialTheme.colorScheme.primary
    val onAccent = if (tint != null) lerp(tint, Color(0xFF101010), 0.62f) else MaterialTheme.colorScheme.onPrimary
    // Real stream format for this track (decoder-measured, via NerdStats);
    // guarded by mediaId so a stale snapshot never labels the wrong song.
    val nerd by com.music.bitchord.data.NerdStats.current.collectAsState()
    val nerdForSong = nerd?.takeIf { it.mediaId == song.videoId }
    val chipContext = androidx.compose.ui.platform.LocalContext.current
    val showFormatChip = remember {
        chipContext
            .getSharedPreferences("pixchord_setup", android.content.Context.MODE_PRIVATE)
            .getBoolean("show_format_chip", true)
    }
    val chipText = remember(nerdForSong, showFormatChip) {
        if (showFormatChip) formatChipText(nerdForSong) else null
    }

    // Favorite (PixelPlayerOSS BottomToggleRow third segment): online
    // tracks rate on the YouTube account; local files like into the local
    // Liked playlist (OfflinePlaylists).
    val isLocalSong = song.localUri != null
    // Local likes live in OfflinePlaylists; observe its set directly so the
    // heart settles correctly once the stored list has loaded.
    val localLikedUris by com.pixchord.data.OfflinePlaylists.liked.collectAsState()
    var liked by remember(song.videoId, song.localUri) { mutableStateOf(false) }
    LaunchedEffect(song.localUri, localLikedUris) {
        if (isLocalSong) liked = song.localUri in localLikedUris
    }
    LaunchedEffect(song.videoId) {
        if (!isLocalSong) {
            val menu = withContext(Dispatchers.IO) {
                runCatching { YtMusicRepository.songMenu(song.videoId).getOrThrow() }.getOrNull()
            }
            liked = menu?.likeStatus == com.music.bitchord.data.model.LikeStatus.LIKE
        }
    }
    val toggleLike: () -> Unit = {
        if (isLocalSong) {
            liked = com.pixchord.data.OfflinePlaylists.toggleLike(song)
        } else {
            val next = if (liked) {
                com.music.bitchord.data.model.LikeStatus.INDIFFERENT
            } else {
                com.music.bitchord.data.model.LikeStatus.LIKE
            }
            liked = !liked
            scope.launch(Dispatchers.IO) {
                runCatching { YtMusicRepository.rate(song.videoId, next) }
            }
        }
    }
    val context = LocalContext.current
    // Artwork tap action (Settings → Behavior writes this in the Settings
    // pass): "lyrics" (default), "info", or "none".
    val artworkTap = remember {
        context.getSharedPreferences("pixchord_setup", android.content.Context.MODE_PRIVATE)
            .getString("player_artwork_tap", "lyrics") ?: "lyrics"
    }
    var showProvider by remember { mutableStateOf(false) }
    var providerPref by remember {
        mutableStateOf(
            context.getSharedPreferences("pixchord_setup", android.content.Context.MODE_PRIVATE)
                .getString("lyrics_provider", "AUTO") ?: "AUTO",
        )
    }
    val selectProvider: (String) -> Unit = { name ->
        providerPref = name
        context.getSharedPreferences("pixchord_setup", android.content.Context.MODE_PRIVATE)
            .edit().putString("lyrics_provider", name).apply()
    }
    val shareSong = {
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=${song.videoId}")
        }
        context.startActivity(android.content.Intent.createChooser(intent, null))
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
        // Metrolist top row: close in a filled circle at the start. (Their
        // centred audio/video segment and cast button have no engine
        // behind them in this slice yet, so the row stays clean.)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerChipButton(
                bg = chipBg,
                onClick = onClose,
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Close player",
                    tint = Color.White,
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = stringResource(com.pixchord.R.string.now_playing),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Spacer(Modifier.weight(1f))
            PlayerChipButton(bg = chipBg, onClick = { showCast = true }) {
                Icon(Icons.Rounded.Cast, contentDescription = "Cast", tint = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            PlayerChipButton(bg = chipBg, onClick = { showQueue = true }) {
                Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            Box {
                PlayerChipButton(
                    bg = chipBg,
                    onClick = { menuOpen = true },
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Player menu", tint = Color.White)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(com.pixchord.R.string.start_radio)) },
                        enabled = !radioBusy,
                        onClick = {
                            menuOpen = false
                            startRadio(song)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(com.pixchord.R.string.queue)) },
                        onClick = {
                            menuOpen = false
                            showQueue = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(com.pixchord.R.string.share)) },
                        onClick = {
                            menuOpen = false
                            shareSong()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Lyrics provider: " + if (providerPref == "AUTO") "Auto" else providerPref,
                            )
                        },
                        onClick = {
                            menuOpen = false
                            showProvider = true
                        },
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp)
                // Swipe down on the stage (not while the lyrics list owns
                // the gesture) collapses the player back to the mini bar.
                .pointerInput(showLyrics, showInfo, onClose) {
                    if (!showLyrics && !showInfo) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                total += dragAmount
                                if (total > 180f) {
                                    change.consume()
                                    onClose()
                                }
                            },
                            onDragEnd = { total = 0f },
                            onDragCancel = { total = 0f },
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (showInfo) {
                TrackInfoPanel(song = song, nerd = nerdForSong, durationMs = durationMs, onClose = { showInfo = false })
            } else {
                // Opening lyrics blurs the artwork gradually behind them
                // (smooth fade, no hard swap).
                val blurDp by animateDpAsState(
                    if (showLyrics) 18.dp else 0.dp,
                    androidx.compose.animation.core.tween(450),
                    label = "artBlur",
                )
                val scrimAlpha by animateFloatAsState(
                    if (showLyrics) 0.45f else 0f,
                    androidx.compose.animation.core.tween(450),
                    label = "lyricsScrim",
                )
                var lyricsComposed by remember { mutableStateOf(false) }
                LaunchedEffect(showLyrics) {
                    if (showLyrics) {
                        lyricsComposed = true
                    } else {
                        kotlinx.coroutines.delay(450)
                        lyricsComposed = false
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = song.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(chipBg)
                            .blur(blurDp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
                            .clickable(enabled = !showLyrics) {
                                when (artworkTap) {
                                    "info" -> showInfo = true
                                    "none" -> Unit
                                    else -> showLyrics = true
                                }
                            },
                    )
                    if (scrimAlpha > 0.01f) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = scrimAlpha)),
                        )
                    }
                    if (lyricsComposed) {
                        PlayerLyrics(
                            song = song,
                            positionMs = posMs,
                            durationMs = durationMs,
                            isPlaying = state.isPlaying,
                            providerName = providerPref,
                            onSeek = { controller?.seekTo(it); controller?.play() },
                        )
                    }
                }
            }
        }

        // Metrolist title row: big title + muted artist, pill actions at the
        // end. In lyrics mode the row compacts to thumb + titles (as on
        // device), and the lyrics pill flips back to the artwork.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showLyrics) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(chipBg),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                MarqueeText(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                )
                if (song.artist.isNotBlank()) {
                    MarqueeText(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }
            PlayerChipButton(
                bg = if (showLyrics) accent else chipBg,
                onClick = { showLyrics = !showLyrics },
            ) {
                Icon(
                    Icons.Rounded.Lyrics,
                    contentDescription = "Lyrics",
                    tint = if (showLyrics) onAccent else Color.White,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        PlayerScrubber(
            positionMs = posMs,
            durationMs = durationMs,
            accent = accent,
            chipBg = chipBg,
            isPlaying = state.isPlaying,
            chipText = chipText,
            onSeek = { controller?.seekTo(it) },
        )

        // PixelPlayerOSS transport (FullPlayerContent.kt
        // FullPlayerControlsSection + components/player/
        // AnimatedPlaybackControls.kt): an 80dp row whose pressed button
        // expands while the others compress, skip buttons in a muted
        // container, and a play/pause button whose corners morph between
        // pill (playing) and squircle (paused).
        ExpressiveTransport(
            isPlaying = state.isPlaying,
            hasPrevious = state.hasPrevious,
            hasNext = state.hasNext,
            accent = accent,
            onAccent = onAccent,
            skipBg = lerp(accent, Color.White, 0.22f),
            onPrevious = { controller?.seekToPreviousMediaItem() },
            onNext = { controller?.seekToNextMediaItem() },
            onPlayPause = { controller?.let { if (state.isPlaying) it.pause() else it.play() } },
        )

        // PixelPlayerOSS BottomToggleRow: three equal pill segments inside
        // one translucent rounded container (shuffle / repeat / favorite;
        // lyrics stays reachable from the title-row pill).
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .clip(RoundedCornerShape(50))
                .background(lerp(stageBg, Color.Black, 0.35f))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val shuffled = controller?.shuffleModeEnabled == true
            ToggleButton(
                checked = shuffled,
                onCheckedChange = { controller?.toggleShuffle() },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                colors = ToggleButtonDefaults.colors(
                    containerColor = Color.White.copy(alpha = 0.07f),
                    contentColor = Color.White,
                    checkedContainerColor = accent,
                    checkedContentColor = onAccent,
                ),
                elevation = null,
            ) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                )
            }
            val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
            ToggleButton(
                checked = repeatActive,
                onCheckedChange = {
                    controller?.let {
                        val nextMode = when (it.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        it.repeatMode = nextMode
                        // The service restores repeat from AppSettings on
                        // prepare; persist here or the toggle unsticks itself.
                        com.pixchord.data.settings.AppSettings.setRepeatMode(nextMode)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                colors = ToggleButtonDefaults.colors(
                    containerColor = Color.White.copy(alpha = 0.07f),
                    contentColor = Color.White,
                    checkedContainerColor = lerp(accent, stageBg, 0.35f),
                    checkedContentColor = Color.White,
                ),
                elevation = null,
            ) {
                Icon(
                    if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                )
            }
            ToggleButton(
                checked = liked,
                onCheckedChange = { toggleLike() },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                colors = ToggleButtonDefaults.colors(
                    containerColor = Color.White.copy(alpha = 0.07f),
                    contentColor = Color.White,
                    checkedContainerColor = lerp(accent, Color.White, 0.18f),
                    checkedContentColor = onAccent,
                ),
                elevation = null,
            ) {
                Icon(
                    if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                )
            }
        }
        Spacer(Modifier.height(14.dp))
    }

    if (showCast) {
        CastDialog(onDismiss = { showCast = false })
    }

    if (showProvider) {
        LyricsProviderDialog(
            selected = providerPref,
            onSelect = { name ->
                selectProvider(name)
                showProvider = false
            },
            onDismiss = { showProvider = false },
        )
    }

    if (showQueue) {
        QueueSheet(
            queue = state.queue,
            currentIndex = state.queueIndex,
            stageBg = stageBg,
            accent = accent,
            chipBg = chipBg,
            shuffled = controller?.shuffleModeEnabled == true,
            repeatMode = state.repeatMode,
            onToggleShuffle = { controller?.toggleShuffle() },
            onCycleRepeat = {
                controller?.let {
                    val nextMode = when (it.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    it.repeatMode = nextMode
                    com.pixchord.data.settings.AppSettings.setRepeatMode(nextMode)
                }
            },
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

/** Filled circle/rounded chip button used across the Metrolist-style chrome. */
@Composable
private fun PlayerChipButton(
    bg: Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(content = { content() })
    }
}

/**
 * Transport row following PixelPlayerOSS AnimatedPlaybackControls: the
 * tapped pill expands (weight 1.12) while its neighbours compress (0.72)
 * for ~220ms. The play pill is taller (full 84dp row height) and filled
 * with the artwork accent; skips are shorter muted pills. (The official
 * ButtonGroup's stable API shapes/overflow behaviour differ from the
 * separate-pill layout here, so this row stays custom per PixelPlayerOSS.)
 */
@Composable
private fun ExpressiveTransport(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    accent: Color,
    onAccent: Color,
    skipBg: Color,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPlayPause: () -> Unit,
) {
    var tapped by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(tapped) {
        if (tapped != null) {
            kotlinx.coroutines.delay(220)
            tapped = null
        }
    }
    val weightSpec = androidx.compose.animation.core.tween<Float>(
        240,
        easing = androidx.compose.animation.core.FastOutSlowInEasing,
    )
    fun targetFor(type: Int): Float = when (tapped) {
        type -> 1.12f
        null -> 1f
        else -> 0.72f
    }
    val prevW by animateFloatAsState(targetFor(0), weightSpec, label = "prevW")
    val playW by animateFloatAsState(targetFor(1), weightSpec, label = "playW")
    val nextW by animateFloatAsState(targetFor(2), weightSpec, label = "nextW")
    Row(
        Modifier
            .fillMaxWidth()
            .height(84.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Button(
            onClick = {
                tapped = 0
                onPrevious()
            },
            enabled = hasPrevious,
            modifier = Modifier
                .weight(prevW)
                .height(64.dp),
            shape = RoundedCornerShape(36.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = skipBg,
                contentColor = onAccent,
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                modifier = Modifier.size(32.dp),
            )
        }
        androidx.compose.material3.Button(
            onClick = {
                tapped = 1
                onPlayPause()
            },
            modifier = Modifier
                .weight(playW)
                .fillMaxHeight(),
            shape = RoundedCornerShape(36.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = onAccent,
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        ) {
            Icon(
                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                modifier = Modifier.size(36.dp),
            )
        }
        androidx.compose.material3.Button(
            onClick = {
                tapped = 2
                onNext()
            },
            enabled = hasNext,
            modifier = Modifier
                .weight(nextW)
                .height(64.dp),
            shape = RoundedCornerShape(36.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = skipBg,
                contentColor = onAccent,
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        ) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = "Next",
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerScrubber(positionMs: Long, durationMs: Long, accent: Color, chipBg: Color, isPlaying: Boolean, chipText: String?, onSeek: (Long) -> Unit) {
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableStateOf(0L) }
    // Right after a restore the position can arrive before the duration;
    // clamp so the thumb does not pin to the far end over a 0:00 total.
    val shownRaw = if (scrubbing) scrubValue else positionMs
    val shown = if (durationMs > 0) shownRaw.coerceIn(0L, durationMs) else 0L
    Column {
        // PixelPlay-style thin scrubber: 4dp track, white fill, round thumb;
        // tap or drag to seek.
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { off ->
                        if (durationMs > 0 && size.width > 0) {
                            onSeek((off.x / size.width * durationMs).toLong())
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { off ->
                            if (durationMs > 0 && size.width > 0) {
                                scrubbing = true
                                scrubValue = (off.x / size.width * durationMs).toLong()
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (durationMs > 0 && size.width > 0) {
                                scrubValue = (change.position.x / size.width * durationMs)
                                    .toLong().coerceIn(0L, durationMs)
                            }
                        },
                        onDragEnd = {
                            onSeek(scrubValue)
                            scrubbing = false
                        },
                        onDragCancel = { scrubbing = false },
                    )
                },
        ) {
            val frac = if (durationMs > 0) (shown.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            // Official M3 Expressive wavy indicator — the same component
            // PixelPlayerOSS wraps in WavySliderExpressive. The wave flows
            // while playing and flattens when paused or scrubbing.
            val density = androidx.compose.ui.platform.LocalDensity.current
            val strokePx = with(density) { 4.dp.toPx() }
            val gapPx = with(density) { 14.dp.toPx() }
            val ampPx = with(density) { 4.dp.toPx() }
            LinearWavyProgressIndicator(
                progress = { frac },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(),
                color = accent,
                trackColor = Color.White.copy(alpha = 0.18f),
                stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                    strokePx,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                ),
                trackStroke = androidx.compose.ui.graphics.drawscope.Stroke(
                    strokePx,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                ),
                gapSize = 14.dp,
                stopSize = 3.dp,
                amplitude = { if (isPlaying && !scrubbing) ampPx else 0f },
                wavelength = 36.dp,
                waveSpeed = 18.dp,
            )
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            ((constraints.maxWidth - 14.dp.roundToPx()) * frac).roundToInt(),
                            0,
                        )
                    }
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatMs(shown),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f),
            )
            Spacer(Modifier.weight(1f))
            if (!chipText.isNullOrBlank()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(chipBg.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = chipText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            Text(
                text = formatMs(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
    }
}

/** Short codec name for the audio chip / info panel, from the measured mime. */
private fun codecLabel(mimeType: String?): String? {
    val mime = mimeType?.lowercase() ?: return null
    return when {
        mime.contains("flac") -> "FLAC"
        mime.contains("opus") -> "Opus"
        mime.contains("eac3") || mime.contains("ec-3") -> "E-AC-3"
        mime.contains("aac") || mime.contains("mp4") -> "AAC"
        mime.contains("vorbis") -> "Vorbis"
        mime.contains("wav") || mime.contains("raw") -> "PCM"
        mime.contains("mpeg") -> "MP3"
        else -> mime.substringAfter("/", mime).uppercase().take(8)
            .takeIf { it.isNotBlank() }
    }
}

/** "96.0 kHz • 2344 kbps • FLAC" from measured figures only; null when unknown. */
private fun formatChipText(snapshot: com.music.bitchord.data.NerdStats.Snapshot?): String? {
    snapshot ?: return null
    val parts = listOfNotNull(
        snapshot.sampleRateHz?.takeIf { it > 0 }
            ?.let { "%.1f kHz".format(java.util.Locale.ROOT, it / 1000.0) },
        snapshot.bitrateKbps?.takeIf { it > 0 }?.let { "$it kbps" },
        codecLabel(snapshot.mimeType),
    )
    return parts.joinToString(" • ").ifBlank { null }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000).toInt()
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}

/** Average colour of the artwork, sampled down to 8x8; null when unavailable. */
@Composable
internal fun rememberArtworkTint(url: String?): Color? {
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

/** Cast device picker backed by the engine's CastController. */
@Composable
private fun CastDialog(onDismiss: () -> Unit) {
    val castState by com.pixchord.playback.cast.CastController.state.collectAsState()
    // Discovery is opt-in in the engine: scanning runs only while the
    // picker is open.
    DisposableEffect(Unit) {
        val stop = com.pixchord.playback.cast.CastController.discover(active = true)
        onDispose { stop() }
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cast to") },
        text = {
            Column {
                if (castState.casting) {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            com.pixchord.playback.cast.CastController.disconnect(true)
                        },
                    ) {
                        Text("Disconnect from ${castState.connectedName}")
                    }
                }
                if (!castState.supported) {
                    Text(
                        "Cast is not available on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (castState.devices.isEmpty()) {
                    Text(
                        "No devices found. Make sure your TV or speaker is on the same Wi-Fi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    castState.devices.forEach { device ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (device.connected) {
                                        com.pixchord.playback.cast.CastController.disconnect(true)
                                    } else {
                                        com.pixchord.playback.cast.CastController.connect(device.id)
                                    }
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (device.connected) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(device.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    when {
                                        device.connected -> "Connected"
                                        device.connecting -> "Connecting…"
                                        else -> "Tap to connect"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

/** Track details shown when artwork tap is set to "info"; missing fields are hidden. */
@Composable
private fun TrackInfoPanel(
    song: Song,
    nerd: com.music.bitchord.data.NerdStats.Snapshot?,
    durationMs: Long,
    onClose: () -> Unit,
) {
    val isLocal = song.localUri != null
    val rows = listOfNotNull(
        "Title" to song.title,
        song.artist.ifBlank { null }?.let { "Artist" to it },
        song.albumName?.let { "Album" to it },
        "Source" to (song.radioName ?: song.playbackSource ?: if (isLocal) "Local file" else "YouTube Music"),
        codecLabel(nerd?.mimeType)?.let { "Codec" to it },
        nerd?.bitrateKbps?.takeIf { it > 0 }?.let { "Bitrate" to "$it kbps" },
        nerd?.sampleRateHz?.takeIf { it > 0 }?.let {
            "Sample rate" to "%.1f kHz".format(java.util.Locale.ROOT, it / 1000.0)
        },
        if (durationMs > 0) "Duration" to formatMs(durationMs) else null,
        (song.localPath ?: song.localUri)?.takeIf { isLocal }?.let { "Path" to it },
    )
    Column(
        Modifier
            .fillMaxSize()
            .clickable { onClose() }
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { (label, value) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.5f),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Lyrics provider picker, following BitChord's chooser: Auto asks every
 * offered source; a green dot marks sources that can return word-level
 * timings (LyricsSource.wordSynced) as well as line timings.
 */
@Composable
private fun LyricsProviderDialog(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lyrics provider") },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                val options: List<Triple<String, String, Boolean>> = listOf(
                    Triple("AUTO", "Auto", true),
                ) + com.music.bitchord.data.lyrics.LyricsSource.offered.map { src ->
                    Triple(src.name, src.label, src.wordSynced)
                }
                options.forEach { (name, label, wordSynced) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(name) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (wordSynced) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF5DBB4A)),
                            )
                            Spacer(Modifier.width(12.dp))
                        } else {
                            Spacer(Modifier.width(22.dp))
                        }
                        Column(
                            Modifier.weight(1f),
                        ) {
                            Text(label, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (name == "AUTO") "Every provider, finest timing first"
                                else com.music.bitchord.data.lyrics.LyricsSource.valueOf(name).detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selected == name) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSheet(
    queue: List<Song>,
    currentIndex: Int,
    stageBg: Color,
    accent: Color,
    chipBg: Color,
    shuffled: Boolean,
    repeatMode: Int,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val heading = queue.firstOrNull()?.radioName ?: "Queue"
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = stageBg,
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${queue.size} songs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.6f),
                    )
                }
                // PixelPlayer queue toolbar toggles (shuffle/repeat), kept
                // wired to the same engine actions as the player row.
                PlayerChipButton(
                    bg = if (shuffled) accent else chipBg,
                    size = 44.dp,
                    onClick = onToggleShuffle,
                ) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffled) Color(0xFF101010) else Color.White,
                    )
                }
                Spacer(Modifier.width(10.dp))
                PlayerChipButton(
                    bg = if (repeatMode != Player.REPEAT_MODE_OFF) accent else chipBg,
                    size = 44.dp,
                    onClick = onCycleRepeat,
                ) {
                    Icon(
                        if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != Player.REPEAT_MODE_OFF) Color(0xFF101010) else Color.White,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (queue.isEmpty()) {
            Text(
                text = "Nothing queued yet.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.6f),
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
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isCurrent) lerp(stageBg, accent, 0.45f) else chipBg)
                            .clickable { onSelect(index) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(chipBg),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = listOfNotNull(
                                item.artist.ifBlank { null },
                                item.durationText,
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerLyrics(
    song: Song,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    providerName: String = "AUTO",
    onSeek: (Long) -> Unit = {},
) {
    var lines by remember(song.videoId) { mutableStateOf<List<LyricLine>?>(null) }
    var failed by remember(song.videoId) { mutableStateOf(false) }
    var sourceLabel by remember(song.videoId) { mutableStateOf<String?>(null) }
    LaunchedEffect(song.videoId, durationMs > 0, providerName) {
        failed = false
        val picked = if (providerName == "AUTO") null
        else runCatching { com.music.bitchord.data.lyrics.LyricsSource.valueOf(providerName) }.getOrNull()
        val result = runCatching {
            LyricsRepository.lyrics(
                videoId = song.videoId,
                title = song.title,
                artist = song.artist,
                durationMs = durationMs.coerceAtLeast(0L),
                sources = picked?.let { setOf(it) }
                    ?: com.pixchord.data.settings.AppSettings.lyricsSources.value,
                order = picked?.let { listOf(it) }
                    ?: com.pixchord.data.settings.AppSettings.lyricsSourceOrder.value,
                // Auto keeps searching past a merely line-synced answer for
                // one with word timings (the sweep needs them).
                prioritizeSyllableSync = picked == null,
            )
        }.getOrNull()
        if (result == null) {
            failed = true
            lines = emptyList()
        } else {
            lines = result.lines
            sourceLabel = result.source.label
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
                // Metrolist keeps the sung line in the upper-middle of the
                // lyrics viewport; the jump is instant, the sweep carries
                // the motion. (Negative offset = item sits that far below
                // the viewport start; positive hid it above the top.)
                runCatching { listState.scrollToItem(activeIndex, -260) }
            }
            Box(Modifier.fillMaxSize()) {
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
                                onSeek = onSeek,
                            )
                        } else {
                            Spacer(Modifier.height(18.dp))
                        }
                    }
                }
                sourceLabel?.let { label ->
                    Text(
                        text = "Lyrics by $label",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp),
                    )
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
    // Cursor rects are in absolute layout coordinates (unlike the
    // line-relative horizontal positions), which the centred lyrics need:
    // with centre alignment the clip must include the line's indent.
    fun xAt(offset: Int): Float = layout.getCursorRect(offset).left
    val word = spans.firstOrNull { chars >= it.first && chars < it.last + 1 }
    if (word != null && word.first >= lineStart && word.last + 1 <= lineEndAll) {
        val from = xAt(word.first)
        val to = xAt(word.last + 1)
        return from + (to - from) * (chars - word.first) / (word.last + 1 - word.first)
    }
    val index = chars.toInt().coerceIn(lineStart, lineEndAll)
    val here = xAt(index)
    val next = if (index + 1 <= lineEndAll) xAt(index + 1)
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
    onSeek: (Long) -> Unit = {},
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val variant = MaterialTheme.colorScheme.onSurfaceVariant
    val fullText = remember(line) {
        line.background?.let { "${line.text}  (${it.text})" } ?: line.text
    }
    // Metrolist lyrics presentation (observed on device): one large fixed
    // size for every line, centred, unsung lines fading by distance. Fixed
    // heights keep the autoscroll from juddering at line changes.
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
    )
    val modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 7.dp)

    if (!isActive) {
        // Metrolist: unsung lines simply fade with distance from the sung
        // one — past lines dissolve upward, future lines downward.
        val off = kotlin.math.abs(distance)
        val alpha = if (isPast) {
            (0.55f - off * 0.14f).coerceAtLeast(0.06f)
        } else {
            (0.60f - (off - 1) * 0.14f).coerceAtLeast(0.08f)
        }
        Text(
            text = fullText,
            style = textStyle,
            color = Color.White.copy(alpha = alpha),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = modifier.clickable { onSeek(line.timeMs) },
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
    Box(
        modifier.pointerInput(line, layout) {
            // Tap anywhere on the sung line: seek to the tapped word
            // (or the line start off-word).
            detectTapGestures { off ->
                val l = layout
                if (l == null) {
                    onSeek(line.timeMs)
                } else {
                    // Char index under the tap, via cursor rects (absolute
                    // layout coordinates, alignment-safe).
                    var idx = line.text.length
                    for (i in 0..line.text.length) {
                        val rect = l.getCursorRect(i)
                        val lineTop = l.getLineTop(l.getLineForOffset(i))
                        val lineBottom = l.getLineBottom(l.getLineForOffset(i))
                        if (off.y in lineTop..lineBottom && off.x <= rect.right) {
                            idx = i
                            break
                        }
                    }
                    val wi = line.words.indices.firstOrNull { w ->
                        idx in (line.wordSpans.getOrNull(w) ?: IntRange.EMPTY)
                    } ?: -1
                    onSeek(line.words.getOrNull(wi)?.startMs ?: line.timeMs)
                }
            }
        },
    ) {
        Text(
            text = fullText,
            style = textStyle,
            color = Color.White.copy(alpha = 0.38f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            onTextLayout = { layout = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = fullText,
            style = textStyle,
            color = Color.White,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = sweepModifier.fillMaxWidth(),
        )
    }
}
