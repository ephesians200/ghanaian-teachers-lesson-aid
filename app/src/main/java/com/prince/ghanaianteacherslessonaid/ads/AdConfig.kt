package com.prince.ghanaianteacherslessonaid.ads

/**
 * Every ad unit id and ad timing lives here.
 *
 * !!! The ids are Google's official TEST ids. They always show a "Test Ad" and earn nothing, which
 * is exactly what you want while building. Before you publish, create your own ad units in AdMob and
 * paste their ids over these (and replace the app id "admobAppId" in build.gradle.kts). Never tap
 * live ads on your own phone: Google can ban the account for it.
 */
object AdConfig {
    const val BANNER = "ca-app-pub-4955598430856685/2445378048"
    const val APP_OPEN = "ca-app-pub-4955598430856685/8819214707"
    const val NATIVE = "ca-app-pub-4955598430856685/7562893224" // native video
    const val REWARDED = "ca-app-pub-4955598430856685/7216332307"

    /** The launch ad is skipped if one was shown less than this long ago. */
    const val LAUNCH_AD_MIN_GAP_MS = 30L * 60L * 1000L

    /** How long the launch cover waits for the launch ad to load before the app simply opens. */
    const val LAUNCH_AD_LOAD_TIMEOUT_MS = 3500L

    /** A preloaded rewarded ad is thrown away after this long (Google expires them after about an hour). */
    const val REWARDED_MAX_AGE_MS = 50L * 60L * 1000L

    /** How long a tap on "Watch ad" waits for a still-loading rewarded ad before the action just runs. */
    const val REWARDED_LOAD_TIMEOUT_MS = 6000L
}
