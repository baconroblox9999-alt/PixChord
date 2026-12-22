package com.music.bitchord.ui.pixchord

/*
 * PixChord elements — small Material 3 components adapted for PixChord.
 *
 * Sources / inspiration (all GPL-3.0, PixChord is GPL-3.0 too):
 *  - Metrolist (MetrolistGroup/Metrolist): word-timed lyric sweeping — words light
 *    up one by one as they are sung. BitChord's own LyricLine.revealedChars does
 *    the same job in the player; WordSweepText below is the standalone element
 *    version of that idea, with no player-state coupling.
 *  - PixelPlayerOSS (PixelPlayerHQ/PixelPlayerOSS): Material 3 expressive
 *    surfaces, album-art palette/dynamic colour and animated player surfaces.
 *    PixChord takes the same approach: flat Material 3 colour roles derived
 *    from the current artwork instead of Liquid Glass backdrop effects.
 *  - BouncyTile / BouncingPlayButton: press-and-hold spring "boing" tiles in
 *    the style of Metrolist's player controls.
 */

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/** One word of a word-timed lyric line, with its sung interval in milliseconds. */
data class WordTimed(val word: String, val startMs: Long, val endMs: Long)

/**
 * Word-by-word lyric sweep (Metrolist-style): sung words are full-strength,
 * the word being sung fills left-to-right, upcoming words stay dimmed.
 */
@Composable
fun WordSweepText(
    words: List<WordTimed>,
    positionMs: Long,
    modifier: Modifier = Modifier,
) {
    val sung = MaterialTheme.colorScheme.onSurface
    val upcoming = MaterialTheme.colorScheme.onSurfaceVariant
    val current = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            words.forEachIndexed { index, timed ->
                val style = when {
                    positionMs >= timed.endMs -> SpanStyle(color = sung)
                    positionMs >= timed.startMs -> {
                        val fraction = ((positionMs - timed.startMs).toFloat() /
                            (timed.endMs - timed.startMs).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        val whole = timed.word
                        val litChars = (whole.length * fraction).toInt().coerceIn(0, whole.length)
                        appendWithStyle(whole.substring(0, litChars), SpanStyle(color = current))
                        appendWithStyle(whole.substring(litChars), SpanStyle(color = upcoming))
                        null
                    }
                    else -> SpanStyle(color = upcoming)
                }
                if (style != null) appendWithStyle(timed.word, style)
                if (index < words.lastIndex) append(" ")
            }
        },
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier,
    )
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.appendWithStyle(
    text: String,
    style: SpanStyle,
) {
    withStyle(style) { append(text) }
}

/** A tile that squashes while pressed and springs back with overshoot on release. */
@Composable
fun BouncyTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.32f, stiffness = 420f),
        label = "pixchordTileScale",
    )
    val rotation by animateFloatAsState(
        targetValue = if (pressed) -3f else 0f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 350f),
        label = "pixchordTileRotation",
    )
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onActivate,
                onLongClick = onActivate,
            ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Play FAB that bounces forever while [playing] is on, in the Metrolist way. */
@Composable
fun BouncingPlayButton(
    playing: Boolean,
    onToggle: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "pixchordBounce")
    val bounce by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(tween(420)),
        label = "pixchordPlayBounce",
    )
    val scale by animateFloatAsState(
        targetValue = if (playing) bounce else 1f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 400f),
        label = "pixchordPlayScale",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier,
    ) {
        FloatingActionButton(
            onClick = onToggle,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = label)
        }
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
