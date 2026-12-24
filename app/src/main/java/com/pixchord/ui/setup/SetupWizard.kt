package com.pixchord.ui.setup

/*
 * PixChord first-run setup wizard — cloned from PixelPlayerOSS's setup
 * flow (PixelPlayerOSS/app/src/main/java/com/lostf1sh/pixelplayeross/
 * presentation/screens/SetupScreen.kt: WelcomePage, permission pages,
 * ThemeSelectionPage, FinishPage, bottom step bar), trimmed to the
 * 7 steps that apply to a streaming-first app:
 *
 *   Welcome -> Media permission -> Notifications -> Name ->
 *   Google sign-in (skippable) -> App theme -> All set
 *
 * Permission buttons fire the real Android permission dialogs; denying or
 * skipping never traps the user. Layout: left-aligned welcome headline,
 * centred page titles, tilted-card style illustration block, setup
 * bottom bar with "Step X of 7" and a big circular arrow button.
 */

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixchord.MainActivity
import com.pixchord.R
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SetupWizard(
    currentTheme: String,
    onThemeChosen: (String) -> Unit,
    onFinish: () -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(PAGE_WELCOME) }
    var name by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = page > PAGE_WELCOME) { page-- }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState > initialState
                val slide = tween<IntOffset>(420)
                (slideInHorizontally(slide) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(320, 100)))
                    .togetherWith(
                        slideOutHorizontally(slide) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(200)),
                    )
            },
            label = "pixchordSetupPage",
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding(),
        ) { shown ->
            SetupPageColumn {
                when (shown) {
                    PAGE_WELCOME -> WelcomePage(onNext = { page = PAGE_MEDIA })
                    PAGE_MEDIA -> PermissionPage(
                        step = 2,
                        title = stringResource(R.string.pixchord_setup_media_title),
                        body = stringResource(R.string.pixchord_setup_media_body),
                        icon = Icons.Filled.MusicNote,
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
                        onBack = { page = PAGE_NOTIFICATIONS },
                        onNext = { page = PAGE_GOOGLE },
                    )
                    PAGE_GOOGLE -> GooglePage(
                        onBack = { page = PAGE_NAME },
                        onContinue = { page = PAGE_THEME },
                    )
                    PAGE_THEME -> ThemePage(
                        currentTheme = currentTheme,
                        onThemeChosen = onThemeChosen,
                        onBack = { page = PAGE_GOOGLE },
                        onNext = { page = PAGE_FINISH },
                    )
                    else -> FinishPage(onFinish = onFinish)
                }
            }
        }
    }
}

@Composable
private fun SetupPageColumn(content: @Composable ColumnScope.() -> Unit) {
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
                text = stringResource(R.string.pixchord_setup_beta_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.9f)
                .clip(RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.welcome_art),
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
            text = stringResource(R.string.pixchord_setup_intro),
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
    SetupBackButton(onBack)
    Spacer(Modifier.height(20.dp))
    CenterTitle(title)
    Spacer(Modifier.height(14.dp))
    CenterBody(body)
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

@Composable
private fun ColumnScope.NamePage(
    name: String,
    onNameChange: (String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    Spacer(Modifier.height(16.dp))
    SetupBackButton(onBack)
    Spacer(Modifier.height(20.dp))
    Text(
        text = stringResource(R.string.pixchord_setup_name_title),
        style = MaterialTheme.typography.displaySmall.copy(
            fontWeight = FontWeight.Bold,
            lineHeight = 44.sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.weight(1f))
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        placeholder = { Text(stringResource(R.string.pixchord_setup_name_hint)) },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { if (name.isNotBlank()) onNext() }),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.pixchord_setup_name_footer),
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
private fun ColumnScope.GooglePage(
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    Spacer(Modifier.height(16.dp))
    SetupBackButton(onBack)
    Spacer(Modifier.height(20.dp))
    CenterTitle(stringResource(R.string.pixchord_setup_google_title))
    Spacer(Modifier.height(14.dp))
    CenterBody(stringResource(R.string.pixchord_setup_google_body))
    Spacer(Modifier.height(28.dp))
    SetupIllustration(Icons.Filled.Person)
    Spacer(Modifier.weight(1f))
    Button(
        onClick = onContinue,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Text(
            text = stringResource(R.string.pixchord_setup_google_button),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
    Spacer(Modifier.height(8.dp))
    TextButton(
        onClick = onContinue,
        modifier = Modifier.align(Alignment.CenterHorizontally),
    ) {
        Text(stringResource(R.string.pixchord_setup_skip))
    }
    Spacer(Modifier.height(12.dp))
    SetupStepBar(step = 5, onClick = onContinue)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ColumnScope.ThemePage(
    currentTheme: String,
    onThemeChosen: (String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    var selected by remember(currentTheme) { mutableStateOf(currentTheme) }
    Spacer(Modifier.height(16.dp))
    SetupBackButton(onBack)
    Spacer(Modifier.height(20.dp))
    CenterTitle(stringResource(R.string.pixchord_setup_theme_title))
    Spacer(Modifier.height(14.dp))
    CenterBody(stringResource(R.string.pixchord_setup_theme_body))
    Spacer(Modifier.height(28.dp))
    val options = listOf(
        Triple(MainActivity.THEME_DARK, Icons.Filled.DarkMode, R.string.pixchord_setup_theme_dark_sub),
        Triple(MainActivity.THEME_LIGHT, Icons.Filled.LightMode, R.string.pixchord_setup_theme_light_sub),
        Triple(MainActivity.THEME_SYSTEM, Icons.Filled.PhoneAndroid, R.string.pixchord_setup_theme_system_sub),
    )
    options.forEach { (choice, icon, subRes) ->
        val isSelected = selected == choice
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
                    selected = choice
                    onThemeChosen(choice)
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
                        text = stringResource(
                            when (choice) {
                                MainActivity.THEME_DARK -> R.string.pixchord_theme_dark
                                MainActivity.THEME_LIGHT -> R.string.pixchord_theme_light
                                else -> R.string.pixchord_theme_system
                            },
                        ),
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
                        imageVector = Icons.Filled.Check,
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

@Composable
private fun ColumnScope.FinishPage(onFinish: () -> Unit) {
    Spacer(Modifier.height(56.dp))
    CenterTitle(stringResource(R.string.pixchord_setup_finish_title))
    Spacer(Modifier.height(28.dp))
    SetupIllustration(Icons.Filled.Check)
    Spacer(Modifier.height(20.dp))
    CenterBody(stringResource(R.string.pixchord_setup_finish_body))
    Spacer(Modifier.weight(1f))
    SetupBottomBar(
        label = stringResource(R.string.pixchord_setup_step, TOTAL_PAGES, TOTAL_PAGES),
        enabled = true,
        isCheck = true,
        onClick = onFinish,
    )
    Spacer(Modifier.height(16.dp))
}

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

/** PixelPlayer's setup bottom bar: tonal sheet, label left, big round arrow. */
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
                    imageVector = if (isCheck) Icons.Filled.Check else Icons.Filled.ArrowForward,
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
private fun SetupBackButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun CenterTitle(text: String) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CenterBody(text: String) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
}

private const val PAGE_WELCOME = 0
private const val PAGE_MEDIA = 1
private const val PAGE_NOTIFICATIONS = 2
private const val PAGE_NAME = 3
private const val PAGE_GOOGLE = 4
private const val PAGE_THEME = 5
private const val PAGE_FINISH = 6
private const val TOTAL_PAGES = 7
private const val NAME_LIMIT = 40
