package io.github.svijaykoushik.exact

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.svijaykoushik.exact.haptics.DeviceHaptics
import io.github.svijaykoushik.exact.haptics.LocalHaptics
import io.github.svijaykoushik.exact.shell.CalculatorScreen
import io.github.svijaykoushik.exact.shell.CalculatorViewModel
import io.github.svijaykoushik.exact.sounds.KeySoundPlayer
import io.github.svijaykoushik.exact.sounds.KeySounds
import io.github.svijaykoushik.exact.sounds.LocalSounds
import io.github.svijaykoushik.exact.sounds.PoolVoices
import io.github.svijaykoushik.designsystem.theme.EvenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Swaps the starting theme for the app theme; the splash ends with the first frame (no hold condition).
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val notice = LicenseNotice { assets.open(MICROSOFT_LICENSE_ASSET) }
        setContent {
            EvenTheme {
                // The view model survives rotation and window changes; the session inside it holds the calculation.
                val vm: CalculatorViewModel = viewModel(factory = CalculatorViewModel.Factory(applicationContext))
                var showLicenses by rememberSaveable { mutableStateOf(false) }
                val haptics = remember { DeviceHaptics(applicationContext) }
                val sounds = remember { KeySoundPlayer(PoolVoices(cacheDir)::voice) }
                val keySounds by vm.keySounds.collectAsState()
                DisposableEffect(sounds) { onDispose { sounds.release() } }
                LaunchedEffect(keySounds) {
                    sounds.setting = keySounds
                    // the volume buttons set the volume the sounds use, also between two sounds
                    volumeControlStream = if (keySounds == KeySounds.Off) AudioManager.USE_DEFAULT_STREAM_TYPE else AudioManager.STREAM_MUSIC
                }
                CompositionLocalProvider(LocalHaptics provides haptics, LocalSounds provides sounds) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        if (showLicenses) {
                            LicensesScreen(noticeText = notice.text(), onBack = { showLicenses = false })
                        } else {
                            CalculatorScreen(vm, onOpenLicenses = { showLicenses = true })
                        }
                    }
                }
            }
        }
    }
}
