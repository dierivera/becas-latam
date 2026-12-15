package com.clubstudio.becaslatam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.android.gms.ads.MobileAds

private val BecasColors = lightColorScheme(
    primary = Color(0xFF1E4FA3),
    secondary = Color(0xFFF2B705),
    tertiary = Color(0xFFB3261E),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app only has a light theme, so keep dark system-bar icons even when the phone is in dark mode.
        val lightBars = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        if (BuildConfig.ADS_CONFIGURED) MobileAds.initialize(this)
        setContent {
            MaterialTheme(colorScheme = BecasColors) {
                BecasApp(
                    viewModel<BecasViewModel>(
                        factory = viewModelFactory { initializer { BecasViewModel(BecasRepository(seedJson = debugSeed())) } },
                    ),
                )
            }
        }
    }

    /** Debug builds bundle data/becas.json (see build.gradle.kts) so the UI can be checked without Firestore data. */
    private fun debugSeed(): String? =
        if (BuildConfig.DEBUG) runCatching { assets.open("becas.json").bufferedReader().use { it.readText() } }.getOrNull() else null
}
