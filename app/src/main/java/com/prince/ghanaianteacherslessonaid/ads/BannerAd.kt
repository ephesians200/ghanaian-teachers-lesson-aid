package com.prince.ghanaianteacherslessonaid.ads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.prince.ghanaianteacherslessonaid.util.findActivity

/** A banner that failed to load (offline, no ad available) is tried again after this long. */
private const val BANNER_RETRY_MS = 45_000L

/**
 * The banner pinned to the bottom of the app, just above the Android navigation buttons.
 * It takes no space until an ad has actually loaded, so offline the app looks exactly as before.
 *
 * [onVisibleChange] tells the caller whether the banner is currently on screen, so it can hand the
 * navigation-bar padding to the banner (and the screens above it do not add the same gap twice).
 */
@Composable
fun BannerAdBar(modifier: Modifier = Modifier, onVisibleChange: (Boolean) -> Unit = {}) {
    val canRequest by Ads.canRequestAds.collectAsState()
    if (!canRequest) return
    val context = LocalContext.current

    BoxWithConstraints(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val bannerSize = remember(widthDp) {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
        }
        var loaded by remember(bannerSize) { mutableStateOf(false) }
        val alive = remember(bannerSize) { booleanArrayOf(true) }
        val adView = remember(bannerSize) {
            AdView(context).apply {
                adUnitId = AdConfig.BANNER
                setAdSize(bannerSize)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        loaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loaded = false
                        postDelayed({
                            if (alive[0]) loadAd(AdRequest.Builder().build())
                        }, BANNER_RETRY_MS)
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }

        // Pause / resume with the screen; destroy when the banner leaves.
        val owner = context.findActivity() as? LifecycleOwner
        DisposableEffect(adView, owner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> adView.pause()
                    Lifecycle.Event.ON_RESUME -> adView.resume()
                    else -> {}
                }
            }
            owner?.lifecycle?.addObserver(observer)
            onDispose {
                owner?.lifecycle?.removeObserver(observer)
                alive[0] = false
                adView.destroy()
            }
        }

        LaunchedEffect(loaded) { onVisibleChange(loaded) }
        DisposableEffect(Unit) { onDispose { onVisibleChange(false) } }

        AndroidView(
            factory = { adView },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (loaded) bannerSize.height.dp else 0.dp)
        )
    }
}
