package com.clubstudio.becaslatam

import android.os.Bundle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.ads.mediation.admob.AdMobAdapter

/** Bottom banner. Always non-personalized; shows nothing when no ad unit is configured. */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    if (!BuildConfig.ADS_CONFIGURED) return
    AndroidView(
        modifier = modifier.navigationBarsPadding().fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                val extras = Bundle().apply { putString("npa", "1") }
                loadAd(AdRequest.Builder().addNetworkExtrasBundle(AdMobAdapter::class.java, extras).build())
            }
        },
        onRelease = { it.destroy() },
    )
}
