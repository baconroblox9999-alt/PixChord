package com.music.bitchord.ui.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * PixChord: Material 3 [Switch] under BitChord's old `IosSwitch` name.
 *
 * BitChord drew a hand-rolled iOS 26 capsule (green track, stretching white
 * thumb). PixChord drops the iOS drawing entirely and delegates to the stock
 * Material 3 switch — following PixelPlayerOSS's settings rows, which use
 * plain Material 3 switches — so every settings toggle in the app becomes a
 * themed M3 switch in one place. The call shape is unchanged (it was already
 * M3's), so no call site needs editing. A null [onCheckedChange] remains a
 * read-out, the way M3's does.
 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors? = null,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        thumbContent = thumbContent,
        enabled = enabled,
        colors = colors ?: SwitchDefaults.colors(),
    )
}
