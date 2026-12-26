package com.pixchord.ui.search

/*
 * PixChord Search — layout ported from Metrolist (MetrolistGroup/Metrolist:
 * androidApp/src/main/kotlin/com/metrolist/android/ui/screens/
 * SearchScreen.kt + viewmodels/SearchViewModel.kt), wired to BitChord's
 * :shared YtMusicRepository (searchPage / moodAndGenres / moodGenreShelves).
 *
 * Explore lives here (per the approved mapping): with an empty query the
 * mood/genre sections from moodAndGenres() are shown; tapping one loads
 * its shelves inline. Player pass (Step C2): tapping a track result
 * queues all track results through [onPlay]; browse rows stay inert.
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.MoodGenre
import com.music.bitchord.data.model.MoodGenreSection
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.toSong
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    onPlay: (List<Song>, Int) -> Unit = { _, _ -> },
    onOpenBrowse: (String, String?) -> Unit = { _, _ -> },
    initialQuery: String = "",
) {
    var query by remember { mutableStateOf(initialQuery) }
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) query = initialQuery
    }
    var filter by remember { mutableStateOf(SearchFilter.ALL) }
    var results by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var moods by remember { mutableStateOf<List<MoodGenreSection>>(emptyList()) }
    var moodShelves by remember { mutableStateOf<List<HomeShelf>>(emptyList()) }
    var moodTitle by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val signedIn = remember {
        com.pixchord.auth.AuthStore(context.applicationContext).isSignedIn
    }
    val recentHistory by com.pixchord.data.settings.SearchHistory.recent.collectAsState()

    LaunchedEffect(Unit) {
        moods = YtMusicRepository.moodAndGenres().getOrNull().orEmpty()
    }

    LaunchedEffect(query, filter) {
        val q = query.trim()
        if (q.isEmpty()) {
            results = emptyList()
            error = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        delay(400)
        // Signed-in searches go through the account (better ranking);
        // anonymous otherwise.
        val result = YtMusicRepository.searchPage(q, filter, anonymous = !signedIn)
        result.onSuccess { page ->
            com.pixchord.data.settings.SearchHistory.record(
                com.music.bitchord.data.model.SearchHistoryEntity(
                    id = "q:$q",
                    title = q,
                    subtitle = "Search",
                    artworkUrl = null,
                    entityType = com.music.bitchord.data.model.EntityType.TRACK,
                ),
            )
            // Exact-phrase title matches first, then titles starting with
            // the query; server order breaks the remaining ties.
            val needle = q.lowercase()
            fun rowTitle(row: SearchResult): String = when (row) {
                is SearchResult.TopTrack -> row.song.title
                is SearchResult.Track -> row.song.title
                is SearchResult.Browse -> row.item.title
            }
            results = page.rows.sortedWith(
                compareBy<SearchResult> { rowTitle(it).lowercase().contains(needle).not() }
                    .thenBy { rowTitle(it).lowercase().startsWith(needle).not() },
            )
        }
            .onFailure { error = it.message ?: "Search failed" }
        loading = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            placeholder = { Text("Search PixChord") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SearchFilter.entries.filter { it != SearchFilter.LIBRARY }) { item ->
                val selected = filter == item
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                        )
                        .clickable { filter = item }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Text(
                text = if ((error ?: "").contains("403")) {
                    "Search is unavailable right now. Sign in from Library and try again."
                } else {
                    (error ?: "").lineSequence().firstOrNull()?.take(160) ?: "Search failed"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            query.isBlank() -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    if (moodTitle == null && recentHistory.isNotEmpty()) {
                        item(key = "search-history") {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Recent",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable {
                                            com.pixchord.data.settings.SearchHistory.clear()
                                        },
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                recentHistory.forEach { entity ->
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val played = entity.toSong()
                                                when {
                                                    played != null -> onPlay(listOf(played), 0)
                                                    entity.id.startsWith("q:") -> query = entity.title
                                                    else -> onOpenBrowse(entity.id, entity.title)
                                                }
                                            }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (entity.artworkUrl != null) {
                                            AsyncImage(
                                                model = entity.artworkUrl,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                            )
                                        } else {
                                            Box(
                                                Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Search,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(14.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = entity.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (entity.subtitle.isNotBlank()) {
                                                Text(
                                                    text = entity.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    if (moodTitle != null) {
                        item(key = "mood-selected") {
                            Text(
                                text = moodTitle ?: "",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        items(moodShelves.withIndex().toList(), key = { (index, _) -> "moodshelf-$index" }) { (_, shelf) ->
                            MoodShelfShelf(shelf, onPlay, onOpenBrowse)
                        }
                    }
                    items(moods.withIndex().toList(), key = { (index, _) -> "mood-$index" }) { (_, section) ->
                        Column {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(section.items.withIndex().toList(), key = { (index, _) -> "moodgenre-$index" }) { (_, mood) ->
                                    MoodCard(
                                        mood = mood,
                                        onClick = {
                                            moodTitle = mood.title
                                            moodShelves = emptyList()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                // Selecting a mood above loads its shelves via the effect below.
                LaunchedMoodLoader(moodTitle, moods) { shelves ->
                    moodShelves = shelves
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(results, key = { resultKey(it) }) { result ->
                    SearchResultRow(
                        result = result,
                        onSongClick = { song ->
                            com.pixchord.data.settings.SearchHistory.record(
                                com.music.bitchord.data.model.SearchHistoryEntity(
                                    id = song.videoId,
                                    title = song.title,
                                    subtitle = song.artist,
                                    artworkUrl = song.thumbnailUrl,
                                    entityType = com.music.bitchord.data.model.EntityType.TRACK,
                                ),
                            )
                            val songs = results.mapNotNull { row ->
                                when (row) {
                                    is SearchResult.TopTrack -> row.song
                                    is SearchResult.Track -> row.song
                                    is SearchResult.Browse -> null
                                }
                            }
                            val index = songs.indexOfFirst { it.videoId == song.videoId }
                            if (index >= 0) onPlay(songs, index)
                        },
                        onBrowseClick = { item ->
                            com.pixchord.data.settings.SearchHistory.record(
                                com.music.bitchord.data.model.SearchHistoryEntity(
                                    id = item.browseId ?: return@SearchResultRow,
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    artworkUrl = item.thumbnailUrl,
                                    entityType = com.music.bitchord.data.model.EntityType.OTHER,
                                ),
                            )
                            item.browseId?.let { onOpenBrowse(it, item.title) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LaunchedMoodLoader(
    moodTitle: String?,
    moods: List<MoodGenreSection>,
    onLoaded: (List<HomeShelf>) -> Unit,
) {
    LaunchedEffect(moodTitle) {
        val mood = moodTitle ?: return@LaunchedEffect
        val item = moods.flatMap { it.items }.firstOrNull { it.title == mood } ?: return@LaunchedEffect
        val shelves = YtMusicRepository.moodGenreShelves(item.browseId, item.params).getOrNull().orEmpty()
        onLoaded(shelves)
    }
}

private fun resultKey(result: SearchResult): String = when (result) {
    is SearchResult.TopTrack -> "top:" + result.song.videoId
    is SearchResult.Track -> "track:" + result.song.videoId
    is SearchResult.Browse -> "browse:" + result.item.browseId + result.item.title
}

@Composable
private fun SearchResultRow(
    result: SearchResult,
    onSongClick: (Song) -> Unit = {},
    onBrowseClick: (com.music.bitchord.data.model.BrowseItem) -> Unit = {},
) {
    val rowSong: Song? = when (result) {
        is SearchResult.TopTrack -> result.song
        is SearchResult.Track -> result.song
        is SearchResult.Browse -> null
    }
    val browseItem: com.music.bitchord.data.model.BrowseItem? = (result as? SearchResult.Browse)?.item
    val (thumb, title, subtitle) = when (result) {
        is SearchResult.TopTrack -> Triple(
            result.song.thumbnailUrl,
            result.song.title,
            result.song.artist,
        )
        is SearchResult.Track -> Triple(
            result.song.thumbnailUrl,
            result.song.title,
            result.song.artist,
        )
        is SearchResult.Browse -> Triple(
            result.item.thumbnailUrl,
            result.item.title,
            result.item.subtitle,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = rowSong != null || browseItem?.browseId != null) {
                if (rowSong != null) onSongClick(rowSong) else browseItem?.let(onBrowseClick)
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = thumb,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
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
 * Metrolist's GenreCard verbatim in spirit (Metrolist shared
 * ui/components/HomeComponents.kt GenreCard): a flat secondaryContainer
 * surface with the title only — no artwork, no per-item colour. BitChord's
 * MoodGenre carries an optional thumbnail/stripe colour, but Metrolist's
 * mood cards are text-only by design, so PixChord matches that.
 */
@Composable
private fun MoodCard(mood: MoodGenre, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .width(185.dp)
            .height(52.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = mood.title,
                modifier = Modifier.padding(horizontal = 13.dp),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MoodShelfShelf(
    shelf: HomeShelf,
    onPlay: (List<Song>, Int) -> Unit = { _, _ -> },
    onOpenBrowse: (String, String?) -> Unit = { _, _ -> },
) {
    Column {
        Text(
            text = shelf.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (shelf.subtitle.isNotBlank()) {
            Text(
                text = shelf.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(shelf.items.withIndex().toList(), key = { (index, _) -> "mood-item-$index" }) { (index, item) ->
                Column(
                    Modifier
                        .width(160.dp)
                        .clickable(enabled = item.videoId != null || item.browseId != null) {
                            val playable = shelf.items.mapNotNull { entry ->
                                entry.videoId?.let { id ->
                                    Song(
                                        videoId = id,
                                        title = entry.title,
                                        artist = entry.subtitle,
                                        thumbnailUrl = entry.thumbnailUrl,
                                        isVideo = entry.isVideo,
                                    )
                                }
                            }
                            val startIndex = playable.indexOfFirst { it.videoId == item.videoId }
                            val moodBrowseId = item.browseId
                            if (item.videoId != null && startIndex >= 0) {
                                onPlay(playable, startIndex)
                            } else if (moodBrowseId != null) {
                                onOpenBrowse(moodBrowseId, item.title)
                            }
                        },
                ) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
