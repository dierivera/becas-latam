package com.clubstudio.becaslatam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.ads.MobileAds

private val BecasColors = lightColorScheme(
    primary = Color(0xFF1E4FA3),
    secondary = Color(0xFFF2B705),
    tertiary = Color(0xFFB3261E),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.ADS_CONFIGURED) MobileAds.initialize(this)
        setContent {
            MaterialTheme(colorScheme = BecasColors) {
                BecasApp(viewModel<BecasViewModel>())
            }
        }
    }
}
