package com.pixchord.ui.settings

/*
 * PixChord Settings — merged tree: PixelPlayerOSS structure first
 * (presentation/screens/SettingsMainList.kt: flat section cards, big
 * rounded cards, tinted circular row icons), Metrolist-only items added
 * where PixChord has the feature, BitChord-only features (Listen
 * Together, Connect to PC, Drive backup) appended in the same card style.
 * Addon/Module/WebDAV/SMB settings are deliberately absent: Music Sources
 * keeps YouTube Music, JioSaavn and local files only.
 */

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.playback.EqualizerPreset
import com.pixchord.BuildConfig
import com.pixchord.connect.LanConnect
import com.pixchord.data.backup.BackupFrequency
import com.pixchord.data.backup.DriveBackup
import com.pixchord.data.listentogether.ListenTogether
import com.pixchord.data.settings.AppSettings
import com.pixchord.data.sources.SourceKind
import com.pixchord.data.sources.SourceRegistry
import com.pixchord.playback.SleepTimer
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    navStyle: String,
    navRadius: Int,
    onNavStyleChange: (String) -> Unit,
    onNavRadiusChange: (Int) -> Unit,
    onBack: () -> Unit,
    initialPage: String? = null,
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("pixchord_setup", Context.MODE_PRIVATE)
    }
    var page by remember(initialPage) { mutableStateOf(initialPage) }
    var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM") }
    var dynamicColor by remember { mutableStateOf(prefs.getBoolean("dynamic_color", true)) }
    var artworkTap by remember { mutableStateOf(prefs.getString("player_artwork_tap", "lyrics") ?: "lyrics") }
    var showFormatChip by remember { mutableStateOf(prefs.getBoolean("show_format_chip", true)) }
    var localMusicEnabled by remember { mutableStateOf(prefs.getBoolean("local_music_enabled", true)) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { if (page != null) page = null else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = SETTINGS_GROUPS.firstOrNull { it.key == page }?.title ?: "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        androidx.compose.animation.AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState != null
                (androidx.compose.animation.slideInHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(280),
                    initialOffsetX = { if (forward) it / 3 else -it / 3 },
                ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220))) togetherWith
                    (androidx.compose.animation.slideOutHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(280),
                        targetOffsetX = { if (forward) -it / 3 else it / 3 },
                    ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)))
            },
            label = "settingsPage",
        ) { shownPage ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
        ) {
            if (shownPage == null) {
                items(SETTINGS_GROUPS, key = { it.key }) { group ->
                    SettingsGroupRow(group) { page = group.key }
                }
            }
            if (shownPage == "appearance") item(key = "appearance") {
                SectionCard(Icons.Rounded.Layers, "Appearance") {
                    Text(
                        text = "Bottom bar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Compact", navStyle != "full_width") {
                            onNavStyleChange("compact")
                        }
                        ChoiceChip("Full width", navStyle == "full_width") {
                            onNavStyleChange("full_width")
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Corner radius: $navRadius",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Slider(
                        value = navRadius.toFloat(),
                        onValueChange = { onNavRadiusChange(it.toInt().coerceIn(0, 60)) },
                        valueRange = 0f..60f,
                        steps = 59,
                    )
                    SwitchRow(
                        title = "Theme",
                        subtitle = themeMode.lowercase().replaceFirstChar { it.uppercase() },
                        checked = false,
                        onCheckedChange = {},
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("SYSTEM", "LIGHT", "DARK").forEach { mode ->
                                    ChoiceChip(mode.lowercase().replaceFirstChar { it.uppercase() }, themeMode == mode) {
                                        themeMode = mode
                                        prefs.edit().putString("theme_mode", mode).apply()
                                        (context as? Activity)?.recreate()
                                    }
                                }
                            }
                        },
                    )
                    SwitchRow(
                        title = "Dynamic colour",
                        subtitle = "Wallpaper colours, with artwork tint in the player",
                        checked = dynamicColor,
                        onCheckedChange = {
                            dynamicColor = it
                            prefs.edit().putBoolean("dynamic_color", it).apply()
                            (context as? Activity)?.recreate()
                        },
                    )
                }
            }
            if (shownPage == "behavior") item(key = "behavior") {
                SectionCard(Icons.Rounded.Tune, "Behavior") {
                    Text(
                        text = "Tap artwork in the player",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Lyrics", artworkTap == "lyrics") {
                            artworkTap = "lyrics"
                            prefs.edit().putString("player_artwork_tap", "lyrics").apply()
                        }
                        ChoiceChip("Track info", artworkTap == "info") {
                            artworkTap = "info"
                            prefs.edit().putString("player_artwork_tap", "info").apply()
                        }
                        ChoiceChip("Nothing", artworkTap == "none") {
                            artworkTap = "none"
                            prefs.edit().putString("player_artwork_tap", "none").apply()
                        }
                    }
                }
            }
            if (shownPage == "playback") item(key = "playback") {
                val crossfade by AppSettings.crossfadeSeconds.collectAsState()
                val smartFade by AppSettings.smartFadeEnabled.collectAsState()
                val skipSilence by AppSettings.skipSilence.collectAsState()
                val sleepMinutes by SleepTimer.minutes.collectAsState()
                val sleepAfterTrack by SleepTimer.afterTrack.collectAsState()
                SectionCard(Icons.Rounded.PlayArrow, "Playback") {
                    Text(
                        text = "Crossfade: ${crossfade}s",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Slider(
                        value = crossfade.toFloat(),
                        onValueChange = { AppSettings.setCrossfadeSeconds(it.toInt().coerceIn(0, 12)) },
                        valueRange = 0f..12f,
                        steps = 11,
                    )
                    SwitchRow(
                        title = "Smart fade",
                        subtitle = "Fade through quiet intros and outros",
                        checked = smartFade,
                        onCheckedChange = { AppSettings.setSmartFadeEnabled(it) },
                    )
                    SwitchRow(
                        title = "Skip silence",
                        subtitle = "Trim silent gaps between tracks",
                        checked = skipSilence,
                        onCheckedChange = { AppSettings.setSkipSilence(it) },
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Sleep timer",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "sleep-off") {
                            ChoiceChip("Off", sleepMinutes == null && !sleepAfterTrack) { SleepTimer.cancel() }
                        }
                        items(SleepTimer.PRESETS, key = { "sleep-$it" }) { minutes ->
                            ChoiceChip("${minutes}m", sleepMinutes == minutes) { SleepTimer.start(minutes) }
                        }
                        item(key = "sleep-after") {
                            ChoiceChip("End of track", sleepAfterTrack) { SleepTimer.startAfterTrack() }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SwitchRow(
                        title = "Format badge",
                        subtitle = "Show bitrate / sample rate / codec while playing",
                        checked = showFormatChip,
                        onCheckedChange = {
                            showFormatChip = it
                            prefs.edit().putBoolean("show_format_chip", it).apply()
                        },
                    )
                }
            }
            if (shownPage == "sources") item(key = "sources") {
                SourcesCard()
            }
            if (shownPage == "listen-together") item(key = "listen-together") {
                ListenTogetherCard()
            }
            if (shownPage == "connect") item(key = "connect") {
                ConnectCard()
            }
            if (shownPage == "backup") item(key = "backup") {
                BackupCard()
            }
            if (shownPage == "equalizer") item(key = "equalizer") {
                EqualizerCard()
            }
            if (shownPage == "developer") item(key = "developer") {
                SectionCard(Icons.Rounded.Shield, "Developer") {
                    InfoRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    InfoRow("Android", "${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})")
                    InfoRow("Package", BuildConfig.APPLICATION_ID)
                }
            }
            if (shownPage == "about") item(key = "about") {
                AboutCard(context)
            }
        }
        }
    }
}

private data class SettingsGroup(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val color: androidx.compose.ui.graphics.Color,
    val onColor: androidx.compose.ui.graphics.Color,
)

/** Main-list entries: each feature group is its own item, its own colour (PixelPlayerOSS style). */
private val SETTINGS_GROUPS = listOf(
    SettingsGroup("appearance", Icons.Rounded.Layers, "Appearance", "Navigation bar, theme, dynamic colour", androidx.compose.ui.graphics.Color(0xFF8E6FD8), androidx.compose.ui.graphics.Color.White),
    SettingsGroup("behavior", Icons.Rounded.Tune, "Behavior", "Player gestures and artwork tap", androidx.compose.ui.graphics.Color(0xFF2AA198), androidx.compose.ui.graphics.Color.White),
    SettingsGroup("playback", Icons.Rounded.PlayArrow, "Playback", "Crossfade, sleep timer, format badge", androidx.compose.ui.graphics.Color(0xFF3FA34D), androidx.compose.ui.graphics.Color.White),
    SettingsGroup("sources", Icons.Rounded.Storage, "Music Sources", "YouTube Music, JioSaavn, local files", androidx.compose.ui.graphics.Color(0xFFE07B24), androidx.compose.ui.graphics.Color.White),
    SettingsGroup("listen-together", Icons.Rounded.People, "Listen Together", "Party playback with friends", androidx.compose.ui.graphics.Color(0xFFD94F70), androidx.compose.ui.graphics.Color.White),
    SettingsGroup("connect", Icons.Rounded.Wifi, "Connect to PC", "Pairing with the desktop app", androidx.compose.ui.graphics.Color(0xFF3E7CB1), androidx.compose.ui.graphics.Color.White),
    SettingsGroup("backup", Icons.Rounded.Storage, "Backup & Restore", "Google Drive backup", androidx.compose.ui.graphics.Color(0xFFC9A227), androidx.compose.ui.graphics.Color(0xFF2A2000)),
    SettingsGroup("equalizer", Icons.Rounded.Equalizer, "Equalizer", "Tone shaping and presets", androidx.compose.ui.graphics.Color(0xFF7C4DBE), androidx.compose.ui.graphics.Color.White),
    SettingsGroup("developer", Icons.Rounded.Shield, "Developer", "Version and device info", androidx.compose.ui.graphics.Color(0xFF607D8B), androidx.compose.ui.graphics.Color.White),
    SettingsGroup("about", Icons.Rounded.Info, "About", "PixChord info and credits", androidx.compose.ui.graphics.Color(0xFF159BB5), androidx.compose.ui.graphics.Color.White),
)

@Composable
private fun SettingsGroupRow(group: SettingsGroup, onClick: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.55f,
            stiffness = 500f,
        ),
        label = "settingsRowPress",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(group.color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                group.icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = group.onColor,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = group.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = group.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionCard(icon: ImageVector, title: String, content: @Composable () -> Unit) {
    val group = SETTINGS_GROUPS.firstOrNull { it.title == title }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(group?.color ?: MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = group?.onColor ?: MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SourcesCard() {
    val configs by SourceRegistry.configs.collectAsState()
    val scope = rememberCoroutineScope()
    var testResult by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    SectionCard(Icons.Rounded.Storage, "Music Sources") {
        val youtube = configs.firstOrNull { it.kind == SourceKind.YOUTUBE }
        val jio = configs.firstOrNull { it.kind == SourceKind.JIOSAAVN }
        SourceToggleRow(
            title = "YouTube Music",
            subtitle = "InnerTube streaming and library",
            checked = youtube?.enabled ?: true,
            onCheckedChange = { on ->
                youtube?.let { SourceRegistry.setEnabled(it.id, on) }
            },
        )
        SourceToggleRow(
            title = "JioSaavn",
            subtitle = "Optional alternate catalogue",
            checked = jio?.enabled ?: false,
            onCheckedChange = { on ->
                jio?.let { SourceRegistry.setEnabled(it.id, on) }
            },
        )
        val context = LocalContext.current
        val prefs = remember {
            context.getSharedPreferences("pixchord_setup", Context.MODE_PRIVATE)
        }
        var localEnabled by remember { mutableStateOf(prefs.getBoolean("local_music_enabled", true)) }
        SwitchRow(
            title = "Local files",
            subtitle = "Device music library and opened files",
            checked = localEnabled,
            onCheckedChange = {
                localEnabled = it
                prefs.edit().putBoolean("local_music_enabled", it).apply()
            },
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                testing = true
                testResult = null
                scope.launch {
                    val ok = runCatching { YtMusicRepository.home().getOrThrow() }.isSuccess
                    testResult = if (ok) "YouTube Music reachable." else "Connection failed — check your network."
                    testing = false
                }
            },
            enabled = !testing,
        ) {
            Text(if (testing) "Checking…" else "Test connection")
        }
        testResult?.let { message ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (testing) {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SourceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SwitchRow(title = title, subtitle = subtitle, checked = checked, onCheckedChange = onCheckedChange)
}

@Composable
private fun ListenTogetherCard() {
    val state by ListenTogether.state.collectAsState()
    val scope = rememberCoroutineScope()
    var joinCode by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    SectionCard(Icons.Rounded.People, "Listen Together") {
        InfoRow("Status", state.connection.name.lowercase().replaceFirstChar { it.uppercase() })
        if (state.inParty) {
            InfoRow("Party code", state.code ?: "")
            InfoRow("Members", "${state.members.size} / ${state.maxMembers}")
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        ListenTogether.leaveParty()
                        busy = false
                    }
                },
                enabled = !busy,
            ) { Text("Leave party") }
        } else {
            OutlinedTextField(
                value = joinCode,
                onValueChange = { joinCode = it },
                singleLine = true,
                label = { Text("Party code") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        busy = true
                        message = null
                        scope.launch {
                            val result = ListenTogether.createParty()
                            message = result.exceptionOrNull()?.message
                            busy = false
                        }
                    },
                    enabled = !busy,
                ) { Text("Create party") }
                Button(
                    onClick = {
                        busy = true
                        message = null
                        scope.launch {
                            val result = ListenTogether.joinParty(joinCode.trim())
                            message = result.exceptionOrNull()?.message
                            busy = false
                        }
                    },
                    enabled = !busy && joinCode.isNotBlank(),
                ) { Text("Join") }
            }
        }
        message?.let { text ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ConnectCard() {
    val enabled by LanConnect.enabled.collectAsState()
    val peers by LanConnect.peers.collectAsState()
    val paired by LanConnect.paired.collectAsState()
    SectionCard(Icons.Rounded.Wifi, "Connect to PC") {
        SwitchRow(
            title = "Connect to PC",
            subtitle = "Let the desktop app find this phone on your network",
            checked = enabled,
            onCheckedChange = { LanConnect.setEnabled(it) },
        )
        InfoRow("Paired devices", "${paired.size}")
        InfoRow("Devices nearby", "${peers.size}")
    }
}

@Composable
private fun BackupCard() {
    val settings by DriveBackup.settings.collectAsState()
    SectionCard(Icons.Rounded.Storage, "Backup & Restore") {
        InfoRow(
            "Google Drive",
            settings.accountName ?: settings.account ?: if (settings.needsSignIn) "Sign-in needed" else "Not connected",
        )
        if (settings.lastSyncAt > 0) {
            InfoRow(
                "Last backup",
                java.text.DateFormat.getDateTimeInstance().format(java.util.Date(settings.lastSyncAt)),
            )
        }
        settings.lastError?.let { InfoRow("Last error", it) }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Automatic backup",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BackupFrequency.entries, key = { it.name }) { frequency ->
                ChoiceChip(frequency.name.lowercase().replaceFirstChar { it.uppercase() }, settings.frequency == frequency) {
                    DriveBackup.setFrequency(frequency)
                }
            }
        }
    }
}

@Composable
private fun EqualizerCard() {
    val enabled by AppSettings.equalizerEnabled.collectAsState()
    val mode by AppSettings.equalizerMode.collectAsState()
    val preset by AppSettings.equalizerPreset.collectAsState()
    val toneX by AppSettings.equalizerToneX.collectAsState()
    val toneY by AppSettings.equalizerToneY.collectAsState()
    val balance by AppSettings.equalizerBalance.collectAsState()
    SectionCard(Icons.Rounded.Equalizer, "Equalizer") {
        SwitchRow(
            title = "Equalizer",
            subtitle = "Tone shaping for the playing stream",
            checked = enabled,
            onCheckedChange = { AppSettings.setEqualizerEnabled(it) },
        )
        if (enabled) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Mode",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Dynamic tone", mode.name == "DYNAMIC") {
                    AppSettings.setEqualizerMode(com.pixchord.data.settings.EqualizerMode.DYNAMIC)
                }
                ChoiceChip("Manual bands", mode.name == "MANUAL") {
                    AppSettings.setEqualizerMode(com.pixchord.data.settings.EqualizerMode.MANUAL)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Preset",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EqualizerPreset.entries, key = { it.name }) { entry ->
                    ChoiceChip(entry.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }, preset == entry) {
                        AppSettings.setEqualizerPreset(entry)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Tone X: $toneX", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Slider(
                value = toneX.toFloat(),
                onValueChange = { AppSettings.setEqualizerTone(it.toInt(), toneY) },
                valueRange = -12f..12f,
                steps = 23,
            )
            Text("Tone Y: $toneY", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Slider(
                value = toneY.toFloat(),
                onValueChange = { AppSettings.setEqualizerTone(toneX, it.toInt()) },
                valueRange = -12f..12f,
                steps = 23,
            )
            Text(
                "Balance: ${"%.1f".format(balance)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Slider(
                value = balance,
                onValueChange = { AppSettings.setEqualizerBalance(it) },
                valueRange = -1f..1f,
            )
        }
    }
}

/**
 * About page following PixelPlayerOSS AboutScreen structure
 * (lostf1sh/PixelPlayerOSS presentation/screens/AboutScreen.kt): hero card
 * with version pill and signal chips, support card, project link cards,
 * maintainer/contributor cards with avatars and social actions.
 */
@Composable
private fun AboutCard(context: Context) {
    var showCredits by remember { mutableStateOf(false) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(500),
        label = "aboutAlpha",
    )
    val offsetY by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (appeared) 0.dp else 40.dp,
        animationSpec = androidx.compose.animation.core.tween(400, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "aboutOffset",
    )
    Column(
        Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY.toPx()
        },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero card
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(com.pixchord.R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "PixChord",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = "Music, rebuilt your way — streaming, local files and listening together.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SignalChip(Icons.Rounded.Public, "Open source")
                SignalChip(Icons.Rounded.AutoAwesome, "Community first")
                SignalChip(Icons.Rounded.Palette, "Material 3 Expressive")
            }
        }

        // Support card
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "SUPPORT PIXCHORD",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    )
                    Text(
                        text = "Free and open source, forever",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Text(
                text = "PixChord is built in the open and will stay free. Star the repository, report bugs, and share it with people who listen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("GPL-3.0", "InnerTube", "Local files").forEach { label ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            androidx.compose.material3.FilledTonalButton(
                onClick = { openUrl(context, "https://github.com/baconroblox9999-alt/PixChord") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open GitHub repository", fontWeight = FontWeight.SemiBold)
            }
        }

        AboutSectionHeader("Project", "Source, licenses and releases")
        val links = listOf(
            Triple(Icons.Rounded.Code, "Source code", "github.com/baconroblox9999-alt/PixChord") to {
                openUrl(context, "https://github.com/baconroblox9999-alt/PixChord")
            },
            Triple(Icons.Rounded.Balance, "Licenses & credits", "GPL-3.0 and the projects PixChord builds on") to {
                showCredits = true
            },
            Triple(Icons.Rounded.NewReleases, "Releases", "Download the latest alpha build") to {
                openUrl(context, "https://github.com/baconroblox9999-alt/PixChord/releases")
            },
        )
        links.forEachIndexed { index, (triple, onClick) ->
            val (icon, title, subtitle) = triple
            val shape = expressiveGroupShape(index, links.size)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onClick() }
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AboutSectionHeader("Maintainer", "Who keeps PixChord moving")
        ContributorCard(
            name = "@baconroblox9999-alt",
            role = "Maintainer",
            detail = "Maintains PixChord. GitHub: @baconroblox9999-alt.",
            avatarUrl = "https://github.com/baconroblox9999-alt.png",
            badge = null,
            githubUrl = "https://github.com/baconroblox9999-alt",
        )
        ContributorCard(
            name = "Muse Spark",
            role = "AI contributor",
            detail = "Builds and reviews PixChord alongside the maintainer.",
            avatarUrl = null,
            badge = "AI assistant",
            githubUrl = null,
        )
    }

    if (showCredits) {
        AlertDialog(
            onDismissRequest = { showCredits = false },
            title = { Text("Credits & licenses") },
            text = {
                Text(
                    "PixChord is a fork of BitChord by kushagrasinghx (GPL-3.0). " +
                        "Player structure follows PixelPlayerOSS by PixelPlayerHQ; " +
                        "Home, Search and Library layouts follow Metrolist by " +
                        "MetrolistGroup. Ported files keep their original " +
                        "copyright headers; the full text of GPL-3.0 ships with " +
                        "the repository LICENSE file.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showCredits = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun SignalChip(icon: ImageVector, label: String) {
    Row(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun AboutSectionHeader(title: String, subtitle: String) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun ContributorCard(
    name: String,
    role: String,
    detail: String,
    avatarUrl: String?,
    badge: String?,
    githubUrl: String?,
) {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(enabled = githubUrl != null) {
                githubUrl?.let { openUrl(context, it) }
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (avatarUrl != null) {
            coil3.compose.AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        } else {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                role,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                modifier = Modifier.padding(top = 4.dp),
            )
            badge?.let {
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
        if (githubUrl != null) {
            IconButton(onClick = { openUrl(context, githubUrl) }) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(com.pixchord.R.drawable.ic_launcher_foreground),
                    contentDescription = "Open GitHub profile",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Grouped-list corner pattern (outer corners round, inner corners tight). */
private fun expressiveGroupShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 8.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner,
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer,
        )
        else -> RoundedCornerShape(inner)
    }
}

private fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
