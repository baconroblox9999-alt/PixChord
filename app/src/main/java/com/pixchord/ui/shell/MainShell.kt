package com.pixchord.ui.shell

/*
 * PixChord main shell — PixelPlayerOSS structure
 * (PixelPlayerOSS/app/src/main/java/com/lostf1sh/pixelplayeross/
 * presentation/navigation/AppNavigation.kt): three root tabs
 * (Home / Search / Library) on a tonal navigation bar, with the player
 * as an overlay sheet in later passes.
 *
 * Step B skeleton: tab chrome is final; tab bodies are placeholders that
 * Step C replaces screen by screen with BitChord's data wired in.
 */

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.Song
import com.pixchord.R
import com.pixchord.playback.playSongs
import com.pixchord.playback.rememberMediaController
import com.pixchord.ui.browse.PlaylistScreen
import com.pixchord.ui.home.HomeScreen
import com.pixchord.ui.library.LibraryScreen
import com.pixchord.ui.settings.SettingsScreen
import com.pixchord.ui.player.FullPlayer
import com.pixchord.ui.player.MiniPlayer
import com.pixchord.ui.search.SearchScreen
import kotlinx.coroutines.launch

@Composable
fun MainShell() {
    var tab by remember { mutableIntStateOf(0) }
    var playerOpen by remember { mutableStateOf(false) }
    var browseRequest by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var settingsPage by remember { mutableStateOf<String?>(null) }
    var showAccount by remember { mutableStateOf(false) }
    var searchPresetQuery by remember { mutableStateOf("") }
    val onOpenBrowse: (String, String?) -> Unit = { browseId, title ->
        browseRequest = browseId to title
    }
    // Player pass (Step C2): one MediaController for the shell, created by
    // the ported engine binding. Taps in Home/Search hand it a queue.
    val controller = rememberMediaController()
    val playScope = rememberCoroutineScope()
    val onPlay: (List<Song>, Int) -> Unit = { songs, startIndex ->
        controller?.let { c -> playScope.launch { runCatching { c.playSongs(songs, startIndex) } } }
    }
    // Files opened from outside (VIEW intents) join the same queue/engine.
    val pendingLocalSong by com.pixchord.playback.LocalPlayRequests.latest.collectAsState()
    LaunchedEffect(pendingLocalSong, controller) {
        val localSong = pendingLocalSong ?: return@LaunchedEffect
        val c = controller ?: return@LaunchedEffect
        com.pixchord.playback.LocalPlayRequests.latest.value = null
        playScope.launch { runCatching { c.playSongs(listOf(localSong), 0) } }
        playerOpen = true
    }
    // PixChord navigation style, ported from PixelPlayerOSS
    // (data/preferences/NavBarStyle.kt: DEFAULT/FULL_WIDTH;
    // UserPreferencesRepository.navBarCornerRadiusFlow +
    // sanitizeNavBarCornerRadius, range 0..60, default 32).
    // Compact (default) = floating pill above the gesture inset;
    // full-width = edge-to-edge bar. Toggles land in Settings (next pass).
    // Whole-app artwork tint (Metrolist-style): while a track plays, the
    // shell's containers lean toward its cover palette.
    val shellPlayerState = com.pixchord.playback.rememberPlayerState(controller)
    val shellTint = com.pixchord.ui.player.rememberArtworkTint(shellPlayerState.song?.thumbnailUrl)
    val baseScheme = MaterialTheme.colorScheme
    val shellScheme = if (shellTint != null) {
        baseScheme.copy(
            primary = androidx.compose.ui.graphics.lerp(shellTint, androidx.compose.ui.graphics.Color.White, 0.35f),
            primaryContainer = androidx.compose.ui.graphics.lerp(baseScheme.primaryContainer, shellTint, 0.45f),
            secondaryContainer = androidx.compose.ui.graphics.lerp(baseScheme.secondaryContainer, shellTint, 0.35f),
            surfaceContainer = androidx.compose.ui.graphics.lerp(baseScheme.surfaceContainer, shellTint, 0.22f),
            surfaceContainerLow = androidx.compose.ui.graphics.lerp(baseScheme.surfaceContainerLow, shellTint, 0.22f),
            surfaceContainerHigh = androidx.compose.ui.graphics.lerp(baseScheme.surfaceContainerHigh, shellTint, 0.22f),
            surfaceContainerHighest = androidx.compose.ui.graphics.lerp(baseScheme.surfaceContainerHighest, shellTint, 0.22f),
        )
    } else {
        baseScheme
    }
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var navStyle by remember {
        mutableStateOf(prefs.getString(KEY_NAV_STYLE, NAV_COMPACT) ?: NAV_COMPACT)
    }
    var navRadius by remember { mutableIntStateOf(prefs.getInt(KEY_NAV_RADIUS, 32).coerceIn(0, 60)) }
    val navItems: @Composable RowScope.() -> Unit = {
        NavigationBarItem(
            selected = tab == 0,
            onClick = { tab = 0 },
            icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_home)) },
        )
        NavigationBarItem(
            selected = tab == 1,
            onClick = { tab = 1 },
            icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_search)) },
        )
        NavigationBarItem(
            selected = tab == 2,
            onClick = { tab = 2 },
            icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_library)) },
        )
    }
    Box(Modifier.fillMaxSize()) {
    MaterialTheme(colorScheme = shellScheme) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                // Mini player sits above the nav bar (Step C2 first slice);
                // tapping it opens the full player overlay.
                MiniPlayer(controller, onClick = { playerOpen = true })
            if (navStyle == NAV_FULL) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    content = navItems,
                )
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(navRadius.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            content = navItems,
                        )
                    }
                }
            }
            }
        },
    ) { padding: PaddingValues ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (tab) {
                0 -> HomeScreen(
                    onPlay = onPlay,
                    onOpenBrowse = onOpenBrowse,
                    onOpenHistory = { tab = 1 },
                    onOpenListenTogether = {
                        settingsPage = "listen-together"
                        showSettings = true
                    },
                    onOpenAccount = { showAccount = true },
                )
                1 -> SearchScreen(
                    onPlay = onPlay,
                    onOpenBrowse = onOpenBrowse,
                    initialQuery = searchPresetQuery,
                )
                else -> LibraryScreen(
                    onPlay = onPlay,
                    onOpenBrowse = onOpenBrowse,
                    onOpenSettings = {
                        settingsPage = null
                        showSettings = true
                    },
                )
            }
        }
    }
    }
    if (showSettings) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            SettingsScreen(
                initialPage = settingsPage,
                navStyle = navStyle,
                navRadius = navRadius,
                onNavStyleChange = { value ->
                    navStyle = value
                    prefs.edit().putString(KEY_NAV_STYLE, value).apply()
                },
                onNavRadiusChange = { value ->
                    navRadius = value
                    prefs.edit().putInt(KEY_NAV_RADIUS, value).apply()
                },
                onBack = { showSettings = false },
            )
        }
    }

    if (showAccount) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            com.pixchord.ui.account.AccountScreen(
                onBack = { showAccount = false },
                onOpenSettings = {
                    showAccount = false
                    settingsPage = null
                    showSettings = true
                },
                onOpenHistory = {
                    showAccount = false
                    tab = 1
                },
                onPlay = onPlay,
                onOpenBrowse = onOpenBrowse,
                onSearchQuery = { preset ->
                    showAccount = false
                    tab = 1
                    searchPresetQuery = preset
                },
            )
        }
    }

    // Browsed playlist/album/artist page, above the tabs.
    browseRequest?.let { (browseId, browseTitle) ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            PlaylistScreen(
                browseId = browseId,
                fallbackTitle = browseTitle,
                fallbackThumb = null,
                onBack = { browseRequest = null },
                onPlay = onPlay,
            )
        }
    }

    // Full player overlay: PixelPlay-style sheet animation — the player
    // rises from the mini bar (observed on device) and sinks back into it.
    AnimatedVisibility(
        visible = playerOpen,
        enter = androidx.compose.animation.slideInVertically(
            animationSpec = androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            initialOffsetY = { it / 3 },
        ) + androidx.compose.animation.fadeIn(
            animationSpec = androidx.compose.animation.core.tween(220),
        ),
        exit = androidx.compose.animation.slideOutVertically(
            animationSpec = androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            targetOffsetY = { it / 3 },
        ) + androidx.compose.animation.fadeOut(
            animationSpec = androidx.compose.animation.core.tween(180),
        ),
    ) {
        FullPlayer(controller = controller, onClose = { playerOpen = false })
    }
    }
}

/** Equaliser-bars wordmark used in headers (replaces the old wave logo). */
@Composable
private fun EqualizerMark() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(12.dp, 22.dp, 16.dp, 26.dp, 14.dp).forEach { barHeight ->
            Box(
                Modifier
                    .width(6.dp)
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun HomePlaceholder() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        EqualizerMark()
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.pixchord_home_your_mix),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.pixchord_home_todays_mix),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        ToneChips(listOf("All", "Energize", "Relax", "Feel good", "Workout"))
        Spacer(Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EqualizerMark()
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.pixchord_home_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SearchPlaceholder() {
    var query by remember { mutableStateOf("") }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.tab_search),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            placeholder = { Text(stringResource(R.string.pixchord_search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        ToneChips(listOf("Songs", "Albums", "Artists", "Playlists"))
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.pixchord_search_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LibraryPlaceholder() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.tab_library),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(16.dp))
        ToneChips(listOf("Songs", "Albums", "Artists", "Playlists"))
        Spacer(Modifier.height(16.dp))
        repeat(3) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .width(140.dp)
                                .height(12.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier
                                .width(90.dp)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.pixchord_library_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ToneChips(labels: List<String>) {
    var selected by remember { mutableStateOf(labels.first()) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(labels) { label ->
            val isSelected = label == selected
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
                    )
                    .clickable { selected = label }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// PixChord nav prefs — written by Settings > Appearance in a later pass.
private const val PREFS_NAME = "pixchord_setup"
private const val KEY_NAV_STYLE = "nav_style"
private const val KEY_NAV_RADIUS = "nav_corner_radius"
private const val NAV_COMPACT = "compact"
private const val NAV_FULL = "full_width"
