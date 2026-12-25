package com.pixchord

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.pixchord.ui.setup.SetupWizard
import com.pixchord.ui.shell.MainShell
import com.pixchord.ui.theme.PixChordTheme

/**
 * PixChord 1.3.3 entry point (new application module, package com.pixchord).
 *
 * First launch (per-install flag `first_run_v133_done`, deliberately a NEW
 * key so installs upgrading from 1.3.1/1.3.2 still see the setup wizard
 * once) shows the PixelPlayer-style setup wizard; afterwards the main
 * shell. Theme choice from the wizard is stored in the same prefs file and
 * applied immediately.
 */
class MainActivity : ComponentActivity() {

    /**
     * Files opened from a file manager (VIEW for audio, see the manifest)
     * join the same queue/engine as streamed tracks: resolve the URI to a
     * Song off the main thread and hand it to the shell, which plays it.
     */
    private fun handleViewIntent(intent: android.content.Intent?) {
        val uri = intent?.data ?: return
        if (intent.action != android.content.Intent.ACTION_VIEW) return
        Thread {
            val song = runCatching {
                kotlinx.coroutines.runBlocking {
                    com.pixchord.data.LocalMediaRepository.songFromUri(this@MainActivity, uri)
                }
            }.getOrNull() ?: return@Thread
            com.pixchord.playback.LocalPlayRequests.latest.value = song
        }.start()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleViewIntent(intent)
        enableEdgeToEdge()
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        setContent {
            var setupDone by remember {
                mutableStateOf(prefs.getBoolean(KEY_SETUP_DONE, false))
            }
            var themeChoice by remember {
                mutableStateOf(prefs.getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM)
            }
            val dark = when (themeChoice) {
                THEME_DARK -> true
                THEME_LIGHT -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            PixChordTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    if (!setupDone) {
                        SetupWizard(
                            currentTheme = themeChoice,
                            onThemeChosen = { choice ->
                                themeChoice = choice
                                prefs.edit().putString(KEY_THEME, choice).apply()
                            },
                            onFinish = {
                                prefs.edit().putBoolean(KEY_SETUP_DONE, true).apply()
                                setupDone = true
                            },
                        )
                    } else {
                        BackHandler { moveTaskToBack(true) }
                        MainShell()
                    }
                }
            }
        }
    }

    companion object {
        const val PREFS = "pixchord_setup"
        const val KEY_SETUP_DONE = "first_run_v133_done"
        const val KEY_THEME = "theme_mode"
        const val THEME_DARK = "DARK"
        const val THEME_LIGHT = "LIGHT"
        const val THEME_SYSTEM = "SYSTEM"
    }
}
