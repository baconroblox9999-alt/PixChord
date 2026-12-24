package com.pixchord.ui.home

/*
 * PixChord Home — ported layout from Metrolist (MetrolistGroup/Metrolist:
 * androidApp/src/main/kotlin/com/metrolist/android/ui/screens/
 * HomeScreen.kt and HomeScreenItems.kt): search pill on top, mood chips
 * row, then shelves (rows for LIST shelves, cards otherwise), pull-free
 * load with a retry state. Data comes from BitChord's :shared
 * YtMusicRepository.home() — same InnerTube feed the old app used.
 * Player pass (Step C2): tapping a track queues its shelf through
 * [onPlay]; playlist/album cards (browseId, no videoId) stay inert until
 * the browse pass loads them.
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.HomeFeed
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.ShelfLayout
import com.music.bitchord.data.model.Song

@Composable
fun HomeScreen(onPlay: (List<Song>, Int) -> Unit = { _, _ -> }) {
    var feed by remember { mutableStateOf<HomeFeed?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var selectedChipParams by remember { mutableStateOf<String?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedChipParams, reloadTick) {
        loading = true
        error = null
        val result = YtMusicRepository.home(selectedChipParams)
        result.onSuccess { feed = it }
            .onFailure { error = it.message ?: "Failed to load home" }
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        // Metrolist-style top row: search pill that jumps to the Search tab.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // PixChord: no search pill on Home — search lives only in its
            // own tab (PixelPlayer layout).
            EqualizerMark()
        }

        val current = feed
        when {
            loading && current == null -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            error != null && current == null -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { reloadTick++ }) { Text("Retry") }
                }
            }
            current != null -> {
                if (current.chips.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(current.chips, key = { it.params }) { chip ->
                            val selected = selectedChipParams == chip.params
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                    )
                                    .clickable { selectedChipParams = chip.params }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = chip.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(current.shelves.withIndex().toList(), key = { (index, _) -> "shelf-$index" }) { (_, shelf) ->
                        HomeShelfSection(shelf, onPlay)
                    }
                }
            }
        }
    }
}

/** The shelf's playable tracks, in shelf order. Cards without a videoId (playlists/albums) are skipped. */
private fun playableSongs(shelf: HomeShelf): List<Song> = shelf.items.mapNotNull { item ->
    item.videoId?.let { id ->
        Song(
            videoId = id,
            title = item.title,
            artist = item.subtitle,
            thumbnailUrl = item.thumbnailUrl,
            isVideo = item.isVideo,
        )
    }
}

/** Index of shelf item [itemIndex] within [playableSongs], or null when it is not playable. */
private fun playableIndexOf(shelf: HomeShelf, itemIndex: Int): Int? {
    var playable = 0
    for (i in shelf.items.indices) {
        if (shelf.items[i].videoId != null) {
            if (i == itemIndex) return playable
            playable++
        }
    }
    return null
}

@Composable
private fun HomeShelfSection(shelf: HomeShelf, onPlay: (List<Song>, Int) -> Unit) {
    Column(Modifier.padding(top = 18.dp)) {
        Text(
            text = shelf.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        if (shelf.subtitle.isNotBlank()) {
            Text(
                text = shelf.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        when (shelf.layout) {
            ShelfLayout.LIST -> {
                Column(
                    Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    shelf.items.forEachIndexed { index, item ->
                        TrackListRow(item) {
                            playableIndexOf(shelf, index)?.let { start -> onPlay(playableSongs(shelf), start) }
                        }
                    }
                }
            }
            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(shelf.items.withIndex().toList(), key = { (index, _) -> "card-$index" }) { (index, item) ->
                        ShelfCard(item) {
                            playableIndexOf(shelf, index)?.let { start -> onPlay(playableSongs(shelf), start) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfCard(item: ShelfItem, onClick: () -> Unit = {}) {
    val isVideo = item.isVideo
    Column(
        Modifier
            .width(if (isVideo) 260.dp else 160.dp)
            .clickable(enabled = item.videoId != null) { onClick() },
    ) {
        AsyncImage(
            model = item.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isVideo) 16f / 9f else 1f)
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

@Composable
private fun TrackListRow(item: ShelfItem, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.videoId != null) { onClick() }
            .padding(vertical = 6.dp),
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
