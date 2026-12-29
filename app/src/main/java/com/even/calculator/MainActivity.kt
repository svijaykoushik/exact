package com.even.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.even.calculator.haptics.DeviceHaptics
import com.even.calculator.haptics.LocalHaptics
import com.even.calculator.shell.CalculatorScreen
import com.even.calculator.shell.CalculatorViewModel
import com.even.designsystem.theme.EvenTheme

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
                CompositionLocalProvider(LocalHaptics provides haptics) {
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
