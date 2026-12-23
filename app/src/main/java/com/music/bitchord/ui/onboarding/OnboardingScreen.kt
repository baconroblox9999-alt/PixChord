package com.music.bitchord.ui.onboarding

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.ThemeMode
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.ic_google_g
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.icons.SfIcons
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.sin

/**
 * PixChord setup wizard, cloned from PixelPlayerOSS's setup flow:
 * Welcome -> Media permission -> Notifications -> Name (Listen Together) ->
 * Google sign-in -> App theme -> All set.
 *
 * The permission pages fire the real Android permission dialogs; denying or
 * skipping never traps the user (the step-bar arrow always advances).
 * Drawn in flat Material 3 colours — no mesh gradient, no Liquid Glass.
 * Shown once, to new installs.
 */
@Composable
fun OnboardingScreen(
    signedIn: Boolean,
    initialName: String,
    /** Saves the party name. Called on Next from the name page. */
    onNameChosen: (String) -> Unit,
    /** Opens the Google sign-in. The caller finishes onboarding once it lands. */
    onSignIn: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable { mutableIntStateOf(PAGE_WELCOME) }
    var name by rememberSaveable { mutableStateOf(initialName) }
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = page > PAGE_WELCOME) { page-- }
    // "Sign in with Google" goes through the app's own sign-in WebView, raised
    // over this page; the account landing advances to the theme page.
    LaunchedEffect(signedIn, page) {
        if (signedIn && page == PAGE_CONNECT) page = PAGE_THEME
    }

    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Swallows every touch the pages don't, so nothing reaches the app
            // laid out underneath — and a tap on the backdrop puts the keyboard
            // away, which is where a thumb goes to dismiss one.
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState > initialState
                val slide = tween<androidx.compose.ui.unit.IntOffset>(420)
                (slideInHorizontally(slide) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(320, 100)))
                    .togetherWith(
                        slideOutHorizontally(slide) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(200)),
                    )
            },
            label = "onboardingPage",
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
        ) { shown ->
            OnboardingPage {
                when (shown) {
                    PAGE_WELCOME -> WelcomePage(
                        onNext = { page = PAGE_MEDIA },
                    )
                    PAGE_MEDIA -> PermissionPage(
                        step = 2,
                        title = stringResource(R.string.pixchord_setup_media_title),
                        body = stringResource(R.string.pixchord_setup_media_body),
                        icon = BitChordIcons.MusicNote,
                        buttonLabel = stringResource(R.string.pixchord_setup_media_button),
                        permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            "android.permission.READ_MEDIA_AUDIO"
                        } else {
                            "android.permission.READ_EXTERNAL_STORAGE"
                        },
                        onBack = { page = PAGE_WELCOME },
                        onNext = { page = PAGE_NOTIFICATIONS },
                    )
                    PAGE_NOTIFICATIONS -> PermissionPage(
                        step = 3,
                        title = stringResource(R.string.pixchord_setup_notif_title),
                        body = stringResource(R.string.pixchord_setup_notif_body),
                        icon = Icons.Filled.Notifications,
                        buttonLabel = stringResource(R.string.pixchord_setup_notif_button),
                        permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            "android.permission.POST_NOTIFICATIONS"
                        } else {
                            null
                        },
                        onBack = { page = PAGE_MEDIA },
                        onNext = { page = PAGE_NAME },
                    )
                    PAGE_NAME -> NamePage(
                        name = name,
                        onNameChange = { name = it.take(NAME_LIMIT) },
                        onNext = next@{
                            val chosen = name.trim()
                            if (chosen.isEmpty()) return@next
                            focusManager.clearFocus()
                            onNameChosen(chosen)
                            page = if (signedIn) PAGE_THEME else PAGE_CONNECT
                        },
                    )
                    PAGE_CONNECT -> ConnectPage(
                        onBack = { page = PAGE_NAME },
                        onSignIn = onSignIn,
                        onSkip = { page = PAGE_THEME },
                    )
                    PAGE_THEME -> ThemePage(
                        onBack = { page = PAGE_CONNECT },
                        onNext = { page = PAGE_FINISH },
                    )
                    else -> FinishPage(
                        onFinish = onFinish,
                    )
                }
            }
        }
    }
}

/** The column every page is laid out in, capped so a tablet doesn't stretch it. */
@Composable
private fun OnboardingPage(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 28.dp),
            content = content,
        )
    }
}

/** PixelPlayer's welcome page: left-aligned wordmark, beta pill, hero art. */
@Composable
private fun ColumnScope.WelcomePage(onNext: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.pixchord_setup_welcome_prefix),
            textAlign = TextAlign.Start,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.app_name),
            textAlign = TextAlign.Start,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            ),
        )
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text(
                text = stringResource(R.string.pixchord_setup_alpha_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(20.dp))
        // Hero art (PixelPlayer's welcome illustration, copied under
        // GPL-3.0) with the sine wave animated along its bottom edge.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.9f)
                .clip(RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.welcome_art),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            val wave = rememberInfiniteTransition(label = "pixchordSetupWave")
            val phase by wave.animateFloat(
                initialValue = 0f,
                targetValue = (2 * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
                label = "pixchordSetupWavePhase",
            )
            val waveColor = MaterialTheme.colorScheme.primary
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .height(36.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                val midY = size.height / 2f
                var prev = Offset(0f, midY + sin(phase.toDouble()).toFloat() * 6f)
                var x = 0f
                while (x <= size.width) {
                    val y = midY + sin(phase + x / size.width * (2 * PI * 3.5)).toFloat() * 6f
                    val cur = Offset(x, y)
                    drawLine(waveColor, prev, cur, strokeWidth = 5f, cap = StrokeCap.Round)
                    prev = cur
                    x += 10f
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.onboarding_title),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Spacer(Modifier.weight(1f))
    SetupBottomBar(
        label = stringResource(R.string.pixchord_setup_lets_go),
        enabled = true,
        isCheck = false,
        onClick = onNext,
    )
    Spacer(Modifier.height(16.dp))
}

/** A permission ask: PixelPlayer's centred title/body, art card, pill button. */
@Composable
private fun ColumnScope.PermissionPage(
    step: Int,
    title: String,
    body: String,
    icon: ImageVector,
    buttonLabel: String,
    permission: String?,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onNext() }
    Spacer(Modifier.height(16.dp))
    BackButton(onBack)
    Spacer(Modifier.height(20.dp))
    Text(
        text = title,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(14.dp))
    Text(
        text = body,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(28.dp))
    SetupIllustration(icon)
    Spacer(Modifier.weight(1f))
    Button(
        onClick = { if (permission != null) launcher.launch(permission) else onNext() },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Text(
            text = buttonLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
    Spacer(Modifier.height(8.dp))
    TextButton(
        onClick = onNext,
        modifier = Modifier.align(Alignment.CenterHorizontally),
    ) {
        Text(stringResource(R.string.pixchord_setup_skip))
    }
    Spacer(Modifier.height(12.dp))
    SetupStepBar(step = step, onClick = onNext)
    Spacer(Modifier.height(16.dp))
}

/** The tilted-card illustration block PixelPlayer puts mid-page. */
@Composable
private fun SetupIllustration(icon: ImageVector) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.9f)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
        }
    }
}

/**
 * PixelPlayer's setup bottom bar: a tonal sheet with "Step X of N" at the
 * start and one big circular arrow button at the end.
 */
@Composable
private fun SetupStepBar(step: Int, onClick: () -> Unit) {
    SetupBottomBar(
        label = stringResource(R.string.pixchord_setup_step, step, TOTAL_PAGES),
        enabled = true,
        isCheck = false,
        onClick = onClick,
    )
}

@Composable
private fun SetupBottomBar(
    label: String,
    enabled: Boolean,
    isCheck: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        if (enabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .clickable(enabled = enabled) { onClick() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isCheck) BitChordIcons.Check else BitChordIcons.ChevronRight,
                    contentDescription = label,
                    tint = if (enabled) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.NamePage(
    name: String,
    onNameChange: (String) -> Unit,
    onNext: () -> Unit,
) {
    Spacer(Modifier.height(24.dp))
    Title(stringResource(R.string.onboarding_name_prompt))
    Spacer(Modifier.weight(1f))
    NameField(value = name, onValueChange = onNameChange, onDone = onNext)
    Spacer(Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.onboarding_name_footer),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
    Spacer(Modifier.height(28.dp))
    SetupBottomBar(
        label = stringResource(R.string.pixchord_setup_lets_go),
        enabled = name.isNotBlank(),
        isCheck = false,
        onClick = onNext,
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ColumnScope.ConnectPage(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onSkip: () -> Unit,
) {
    Spacer(Modifier.height(16.dp))
    BackButton(onBack)
    Spacer(Modifier.height(20.dp))
    Title(stringResource(R.string.onboarding_connect_title))
    Spacer(Modifier.height(14.dp))
    Text(
        text = stringResource(R.string.onboarding_connect_body),
        style = MaterialTheme.typography.bodyLarge,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(28.dp))
    SetupIllustration(SfIcons.Person)
    Spacer(Modifier.weight(1f))

    PillButton(
        label = stringResource(R.string.onboarding_sign_in_google),
        onClick = onSignIn,
        primary = true,
        leading = {
            Image(
                painter = painterResource(Res.drawable.ic_google_g),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
    )
    Spacer(Modifier.height(12.dp))
    PillButton(
        label = stringResource(R.string.onboarding_skip_sign_in),
        onClick = onSkip,
        primary = false,
    )
    Spacer(Modifier.height(12.dp))
    SetupStepBar(step = 5) { onSkip() }
    Spacer(Modifier.height(16.dp))
}

/** PixelPlayer's ThemeSelectionPage: big option cards, selected = primary. */
@Composable
private fun ColumnScope.ThemePage(onBack: () -> Unit, onNext: () -> Unit) {
    var selected by remember { mutableStateOf(AppSettings.themeMode.value) }
    Spacer(Modifier.height(16.dp))
    BackButton(onBack)
    Spacer(Modifier.height(20.dp))
    Text(
        text = stringResource(R.string.pixchord_setup_theme_title),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(14.dp))
    Text(
        text = stringResource(R.string.pixchord_setup_theme_body),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(28.dp))
    val options = listOf(
        ThemeMode.DARK to (SfIcons.SleepTimer to R.string.pixchord_setup_theme_dark_sub),
        ThemeMode.LIGHT to (SfIcons.Brightness to R.string.pixchord_setup_theme_light_sub),
        ThemeMode.SYSTEM to (SfIcons.Phone to R.string.pixchord_setup_theme_system_sub),
    )
    options.forEach { (mode, iconAndSub) ->
        val (icon, subRes) = iconAndSub
        val isSelected = selected == mode
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clickable {
                    selected = mode
                    AppSettings.setThemeMode(mode)
                },
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(subRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = BitChordIcons.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
    Text(
        text = stringResource(R.string.pixchord_setup_theme_footer),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.weight(1f))
    SetupStepBar(step = 6, onClick = onNext)
    Spacer(Modifier.height(16.dp))
}

/** PixelPlayer's finish page. */
@Composable
private fun ColumnScope.FinishPage(onFinish: () -> Unit) {
    Spacer(Modifier.height(56.dp))
    Text(
        text = stringResource(R.string.pixchord_setup_finish_title),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(28.dp))
    SetupIllustration(BitChordIcons.Check)
    Spacer(Modifier.height(20.dp))
    Text(
        text = stringResource(R.string.pixchord_setup_finish_body),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.weight(1f))
    SetupBottomBar(
        label = stringResource(R.string.pixchord_setup_step, TOTAL_PAGES, TOTAL_PAGES),
        enabled = true,
        isCheck = true,
        onClick = onFinish,
    )
    Spacer(Modifier.height(16.dp))
}

/** The one line each page exists to say, in the Material 3 display scale. */
@Composable
private fun Title(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.displaySmall.copy(
            fontWeight = FontWeight.Bold,
            lineHeight = 44.sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
    )
}

/**
 * PixChord: a standard Material 3 outlined text field with the expressive
 * extra-large corner shape (replaces BitChord's frosted capsule field).
 */
@Composable
private fun NameField(value: String, onValueChange: (String) -> Unit, onDone: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        placeholder = { Text(stringResource(R.string.onboarding_name_hint)) },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * PixChord: a full-width Material 3 button. Primary actions are filled
 * [Button]s, secondary actions are [FilledTonalButton]s — both fully rounded
 * in the expressive corner scale (replaces BitChord's frosted capsules).
 */
@Composable
private fun PillButton(
    label: String,
    onClick: () -> Unit,
    primary: Boolean,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val modifier = Modifier
        .fillMaxWidth()
        .height(56.dp)
    if (primary) {
        Button(onClick = onClick, enabled = enabled, modifier = modifier) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 17.sp,
                fontWeight = FontWeight.W700,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    } else {
        FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 17.sp,
                fontWeight = FontWeight.W700,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = BitChordIcons.ChevronRight,
            contentDescription = stringResource(R.string.onboarding_back),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { scaleX = -1f },
        )
    }
}

private const val PAGE_WELCOME = 0
private const val PAGE_MEDIA = 1
private const val PAGE_NOTIFICATIONS = 2
private const val PAGE_NAME = 3
private const val PAGE_CONNECT = 4
private const val PAGE_THEME = 5
private const val PAGE_FINISH = 6
private const val TOTAL_PAGES = 7

/** Long enough for a full name; the party server keeps the first 80. */
private const val NAME_LIMIT = 40
