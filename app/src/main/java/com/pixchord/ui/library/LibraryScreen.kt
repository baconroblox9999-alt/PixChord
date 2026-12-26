package com.pixchord.ui.library

/*
 * PixChord Library — Metrolist structure (tabs with Playlists first),
 * wired to BitChord's :shared account library (YtMusicRepository.library)
 * plus the device's local music (LocalMediaRepository) as its own group.
 * Signed-out shows a clear sign-in state; sign-in runs the in-app browser
 * capture (WebSession cookies -> AuthStore session).
 */

import android.webkit.CookieManager
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.LibraryPage
import com.music.bitchord.data.innertube.Innertube
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.pixchord.auth.AuthStore
import com.pixchord.auth.GoogleAccountSession
import com.pixchord.auth.SignedIn
import com.pixchord.data.LocalMediaRepository
import java.security.MessageDigest

private val LIBRARY_TABS = listOf("Playlists", "Songs", "Albums", "Artists")

@Composable
fun LibraryScreen(
    onPlay: (List<Song>, Int) -> Unit,
    onOpenBrowse: (String, String?) -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    val context = LocalContext.current
    val signedIn by SignedIn.state(context).collectAsState()
    var tab by remember { mutableStateOf(0) }
    var page by remember { mutableStateOf<LibraryPage?>(null) }
    var failed by remember { mutableStateOf(false) }
    var showSignIn by remember { mutableStateOf(false) }

    var localSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var hasLocalPermission by remember { mutableStateOf(false) }
    val localEnabled = remember {
        context.getSharedPreferences("pixchord_setup", android.content.Context.MODE_PRIVATE)
            .getBoolean("local_music_enabled", true)
    }
    LaunchedEffect(Unit) {
        hasLocalPermission = LocalMediaRepository.hasStoragePermission(context)
        if (hasLocalPermission) {
            localSongs = runCatching { LocalMediaRepository.getLocalMusic(context) }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(signedIn) {
        if (signedIn) {
            failed = false
            YtMusicRepository.library()
                .onSuccess { page = it }
                .onFailure { failed = true }
        } else {
            page = null
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            items(LIBRARY_TABS.indices.toList(), key = { it }) { index ->
                val selected = tab == index
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                        )
                        .clickable { tab = index }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = LIBRARY_TABS[index],
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        when {
            !signedIn && tab != 1 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Your library is waiting",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Sign in to see your playlists, albums and artists.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = { showSignIn = true }) { Text("Sign in") }
                    if (localSongs.isNotEmpty()) {
                        Spacer(Modifier.height(24.dp))
                        Text(
                            text = "On this device: ${localSongs.size} songs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            !signedIn -> {
                // Songs tab while signed out: device music only.
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
                ) {
                    item(key = "local-header-signout") {
                        SectionHeader("Local")
                    }
                    if (!localEnabled) {
                        item(key = "local-off-signout") {
                            EmptyNote("Local music is off in Settings → Music Sources.")
                        }
                    } else if (!hasLocalPermission) {
                        item(key = "local-noperm-signout") {
                            EmptyNote("Local music needs the music permission granted during setup.")
                        }
                    } else if (localSongs.isEmpty()) {
                        item(key = "local-empty-signout") {
                            EmptyNote("No songs found on this device.")
                        }
                    } else {
                        items(localSongs, key = { "local-so-${it.localUri}" }) { song ->
                            SongRow(song) {
                                onPlay(localSongs, localSongs.indexOf(song))
                            }
                        }
                    }
                }
            }
            page == null && !failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Couldn't load your library. Check your connection and try again.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
            else -> {
                val libraryPage = page!!
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    when (tab) {
                        0 -> {
                            item(key = "liked-card") {
                                BrowseRowCard(
                                    title = "Liked songs",
                                    subtitle = "${libraryPage.likedSongs.size} songs",
                                    thumb = libraryPage.likedSongs.firstOrNull()?.thumbnailUrl,
                                    onClick = { onOpenBrowse(YtMusicRepository.LIKED_MUSIC, "Liked songs") },
                                )
                            }
                            shelfItems(libraryPage, YtMusicRepository.PLAYLISTS_SHELF).forEachIndexed { i, item ->
                                item(key = "playlist-$i") {
                                    BrowseRowCard(
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        thumb = item.thumbnailUrl,
                                        onClick = {
                                            item.browseId?.let { onOpenBrowse(it, item.title) }
                                        },
                                    )
                                }
                            }
                            if (libraryPage.likedSongs.isEmpty() && shelfItems(libraryPage, YtMusicRepository.PLAYLISTS_SHELF).isEmpty()) {
                                item(key = "playlists-empty") {
                                    EmptyNote("No playlists yet. Playlists you save on YouTube Music will show up here.")
                                }
                            }
                        }
                        1 -> {
                            if (localEnabled) {
                                item(key = "local-header") {
                                    SectionHeader("Local")
                                }
                            }
                            if (!localEnabled) {
                                // Local section switched off in Settings → Music Sources.
                            } else if (!hasLocalPermission) {
                                item(key = "local-noperm") {
                                    EmptyNote("Local music needs the music permission granted during setup.")
                                }
                            } else if (localSongs.isEmpty()) {
                                item(key = "local-empty") {
                                    EmptyNote("No songs found on this device.")
                                }
                            } else {
                                items(localSongs, key = { "local-${it.localUri}" }) { song ->
                                    SongRow(song) {
                                        onPlay(localSongs, localSongs.indexOf(song))
                                    }
                                }
                            }
                            item(key = "liked-header") { SectionHeader("Liked songs") }
                            if (libraryPage.likedSongs.isEmpty()) {
                                item(key = "liked-empty") { EmptyNote("Songs you like will live here.") }
                            } else {
                                items(libraryPage.likedSongs, key = { "liked-${it.videoId}" }) { song ->
                                    SongRow(song) {
                                        onPlay(libraryPage.likedSongs, libraryPage.likedSongs.indexOf(song))
                                    }
                                }
                            }
                            if (libraryPage.librarySongs.isNotEmpty()) {
                                item(key = "library-header") { SectionHeader("Your uploads & saves") }
                                items(libraryPage.librarySongs, key = { "lib-${it.videoId}" }) { song ->
                                    SongRow(song) {
                                        onPlay(libraryPage.librarySongs, libraryPage.librarySongs.indexOf(song))
                                    }
                                }
                            }
                        }
                        2 -> shelfItems(libraryPage, "Albums").forEachIndexed { i, item ->
                            item(key = "album-$i") {
                                BrowseRowCard(
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    thumb = item.thumbnailUrl,
                                    onClick = { item.browseId?.let { onOpenBrowse(it, item.title) } },
                                )
                            }
                        }
                        else -> shelfItems(libraryPage, "Artists").forEachIndexed { i, item ->
                            item(key = "artist-$i") {
                                BrowseRowCard(
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    thumb = item.thumbnailUrl,
                                    onClick = { item.browseId?.let { onOpenBrowse(it, item.title) } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSignIn) {
        SignInDialog(
            onDismiss = { showSignIn = false },
            onSignedIn = {
                showSignIn = false
            },
        )
    }
}

private fun shelfItems(page: LibraryPage, title: String): List<ShelfItem> =
    page.shelves.firstOrNull { it.title == title }?.items.orEmpty()

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun EmptyNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 10.dp),
    )
}

@Composable
private fun SongRow(song: Song, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = song.thumbnailUrl,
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
                text = song.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = listOfNotNull(song.artist.ifBlank { null }, song.durationText).joinToString(" · ")
            if (sub.isNotBlank()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BrowseRowCard(title: String, subtitle: String, thumb: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = thumb,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Minimal Google sign-in: load YouTube Music in a WebView, let the listener
 * sign in, then lift the cookie jar into an AuthStore session.
 */
@Composable
internal fun SignInDialog(onDismiss: () -> Unit, onSignedIn: () -> Unit) {
    val context = LocalContext.current
    var saveError by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
                Text(
                    text = "Sign in to YouTube Music",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = {
                        val cookie = CookieManager.getInstance().getCookie("https://music.youtube.com")
                        if (cookie != null && cookie.contains("SAPISID")) {
                            val accountId = "web-" + MessageDigest.getInstance("SHA-256")
                                .digest(cookie.toByteArray())
                                .joinToString("") { "%02x".format(it) }
                                .take(16)
                            val store = AuthStore(context.applicationContext)
                            store.upsertSession(
                                GoogleAccountSession(accountId = accountId, cookie = cookie),
                                activate = true,
                            )
                            Innertube.cookie = cookie
                            SignedIn.state(context).value = true
                            onSignedIn()
                        } else {
                            saveError = "Sign-in not detected yet — finish signing in, then tap again."
                        }
                    },
                ) { Text("Save session") }
            }
            saveError?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        loadUrl("https://music.youtube.com")
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
