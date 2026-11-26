package com.prince.ghanaianteacherslessonaid.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

enum class RewardResult {
    /** The teacher watched the ad to the end. */
    Earned,

    /** The ad was closed early, so the action should not run. */
    Skipped,

    /** No ad could be shown (offline, no fill...). The action runs anyway so a feature is never locked. */
    Unavailable
}

/**
 * Everything ad-related that is not a view: consent, starting the SDK, the launch (app open) ad
 * and the rewarded ad used before share / print / save.
 */
object Ads {
    private val _canRequestAds = MutableStateFlow(false)

    /** True once consent allows ads and the SDK has been started. */
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _consentFinished = MutableStateFlow(false)

    /** True once the consent check is over (whatever the outcome), so screens can stop waiting for ads. */
    val consentFinished: StateFlow<Boolean> = _consentFinished.asStateFlow()

    /** Set the first time the launch ad is attempted in this process, so rotating the phone does not repeat it. */
    @Volatile
    var launchAdAttempted = false

    private var sdkStarted = false

    // ---------------------------------------------------------------------------------------
    // Consent + start
    // ---------------------------------------------------------------------------------------

    /**
     * Asks for ad consent where the law requires it (the form only appears in those regions),
     * then starts the SDK. Safe to call again; it does nothing once finished.
     */
    suspend fun prepare(activity: Activity) {
        if (_consentFinished.value) return
        val info = UserMessagingPlatform.getConsentInformation(activity)
        // Consent given in an earlier session: ads may start straight away.
        if (info.canRequestAds()) startSdk(activity.applicationContext)

        suspendCancellableCoroutine<Unit> { cont ->
            fun done() {
                if (cont.isActive) cont.resume(Unit)
            }
            info.requestConsentInfoUpdate(
                activity,
                ConsentRequestParameters.Builder().build(),
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ -> done() }
                },
                { _ -> done() }
            )
        }

        if (info.canRequestAds()) startSdk(activity.applicationContext)
        _consentFinished.value = true
    }

    private suspend fun startSdk(app: Context) {
        if (!sdkStarted) {
            sdkStarted = true
            // Google recommends starting the SDK off the main thread.
            withContext(Dispatchers.IO) { MobileAds.initialize(app) {} }
        }
        _canRequestAds.value = true
    }

    // ---------------------------------------------------------------------------------------
    // Launch ad (App Open format)
    // ---------------------------------------------------------------------------------------

    /**
     * Quick check used to decide whether to put the launch cover up at all: the phone is online and
     * no launch ad was shown in the last 30 minutes. (Offline, the app just opens straight away.)
     */
    fun launchAdLikely(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        val last = context.getSharedPreferences("ads_prefs", Context.MODE_PRIVATE).getLong("last_launch_ad", 0L)
        return System.currentTimeMillis() - last !in 0 until AdConfig.LAUNCH_AD_MIN_GAP_MS
    }

    /** Loads and shows the launch ad. Returns when it has been closed, or straight away if there is none. */
    suspend fun showLaunchAd(activity: ComponentActivity) {
        if (!_canRequestAds.value) return
        val prefs = activity.getSharedPreferences("ads_prefs", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong("last_launch_ad", 0L)
        if (now - last in 0 until AdConfig.LAUNCH_AD_MIN_GAP_MS) return

        val ad: AppOpenAd = withTimeoutOrNull(AdConfig.LAUNCH_AD_LOAD_TIMEOUT_MS) {
            suspendCancellableCoroutine<AppOpenAd?> { cont ->
                AppOpenAd.load(
                    activity.applicationContext,
                    AdConfig.APP_OPEN,
                    AdRequest.Builder().build(),
                    object : AppOpenAd.AppOpenAdLoadCallback() {
                        override fun onAdLoaded(ad: AppOpenAd) {
                            if (cont.isActive) cont.resume(ad)
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                )
            }
        } ?: return

        // The teacher may have left the app while the ad was loading.
        if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return

        suspendCancellableCoroutine<Unit> { cont ->
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    prefs.edit().putLong("last_launch_ad", System.currentTimeMillis()).apply()
                }

                override fun onAdDismissedFullScreenContent() {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    if (cont.isActive) cont.resume(Unit)
                }
            }
            ad.show(activity)
        }
    }

    // ---------------------------------------------------------------------------------------
    // Rewarded ad (before share / print / save)
    // ---------------------------------------------------------------------------------------

    private var rewarded: RewardedAd? = null
    private var rewardedLoadedAt = 0L
    private var rewardedLoading = false

    private fun hasFreshRewarded(): Boolean =
        rewarded != null && System.currentTimeMillis() - rewardedLoadedAt < AdConfig.REWARDED_MAX_AGE_MS

    /** Starts loading a rewarded ad so it is ready when the teacher taps share / print / save. */
    fun preloadRewarded(context: Context) {
        if (!_canRequestAds.value || rewardedLoading || hasFreshRewarded()) return
        rewardedLoading = true
        RewardedAd.load(
            context.applicationContext,
            AdConfig.REWARDED,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                    rewardedLoadedAt = System.currentTimeMillis()
                    rewardedLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewarded = null
                    rewardedLoading = false
                }
            }
        )
    }

    /**
     * Whether a rewarded ad is ready or on its way. When it is not (offline, no ad available), the
     * app skips the "you will watch an ad" popup and just does what the teacher asked for.
     */
    fun rewardedLikely(): Boolean = _canRequestAds.value && (hasFreshRewarded() || rewardedLoading)

    /** Shows a rewarded ad and says how it went. Waits a few seconds if the ad is still loading. */
    suspend fun playRewarded(activity: Activity): RewardResult {
        preloadRewarded(activity)
        val ad: RewardedAd = withTimeoutOrNull(AdConfig.REWARDED_LOAD_TIMEOUT_MS) {
            while (!hasFreshRewarded()) {
                if (!rewardedLoading) return@withTimeoutOrNull null
                delay(150)
            }
            rewarded
        } ?: return RewardResult.Unavailable

        rewarded = null
        return suspendCancellableCoroutine { cont ->
            var earned = false
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewarded(activity)
                    if (cont.isActive) cont.resume(if (earned) RewardResult.Earned else RewardResult.Skipped)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    preloadRewarded(activity)
                    if (cont.isActive) cont.resume(RewardResult.Unavailable)
                }
            }
            ad.show(activity) { earned = true }
        }
    }
}
