package com.prince.ghanaianteacherslessonaid.ads

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.prince.ghanaianteacherslessonaid.ui.components.pulseAlpha
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen

/**
 * Native (video capable) ads that take the size and corner shape of the buttons around them.
 *
 * To keep them honest (and inside AdMob's rules) they are NOT dressed as buttons: every one has a
 * visible "Ad" label, an amber outline, and the ad's own video / image, and the whole card is
 * not tappable by us (only the ad's own call-to-action and media are).
 */
sealed interface NativeAdState {
    object Loading : NativeAdState
    object Failed : NativeAdState
    class Loaded(val ad: NativeAd) : NativeAdState
}

private val AdAccent = Color(0xFFFFC53D)

/** Loads one native ad for a screen. Keep the call at the top of the screen, not inside a lazy list item. */
@Composable
fun rememberNativeAd(): NativeAdState = rememberNativeAds(1)[0]

/**
 * Loads [count] native ads in one request (used when a screen needs several, like the tools hub).
 * The ads are destroyed when the screen leaves the composition.
 */
@Composable
fun rememberNativeAds(count: Int): List<NativeAdState> {
    val context = LocalContext.current.applicationContext
    val canRequest by Ads.canRequestAds.collectAsState()
    val consentDone by Ads.consentFinished.collectAsState()
    var states by remember(count) { mutableStateOf<List<NativeAdState>>(List(count) { NativeAdState.Loading }) }

    DisposableEffect(canRequest, count) {
        if (!canRequest) {
            return@DisposableEffect onDispose { }
        }
        val loaded = mutableListOf<NativeAd>()
        var finished = false
        var disposed = false

        fun publish() {
            states = List(count) { i ->
                when {
                    i < loaded.size -> NativeAdState.Loaded(loaded[i])
                    finished -> NativeAdState.Failed
                    else -> NativeAdState.Loading
                }
            }
        }

        var loaderRef: AdLoader? = null
        val loader = AdLoader.Builder(context, AdConfig.NATIVE)
            .forNativeAd { ad ->
                if (disposed) {
                    ad.destroy()
                } else {
                    loaded += ad
                    if (loaded.size >= count || loaderRef?.isLoading == false) finished = true
                    publish()
                }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    finished = true
                    if (!disposed) publish()
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    // Video starts muted; the teacher can turn the sound on from the ad itself.
                    .setVideoOptions(VideoOptions.Builder().setStartMuted(true).build())
                    .build()
            )
            .build()
        loaderRef = loader

        val request = AdRequest.Builder().build()
        if (count > 1) loader.loadAds(request, count) else loader.loadAd(request)

        onDispose {
            disposed = true
            loaded.forEach { it.destroy() }
            loaded.clear()
        }
    }

    // No ads possible (consent refused, SDK not started): stop showing "loading" placeholders.
    return if (!canRequest) List(count) { if (consentDone) NativeAdState.Failed else NativeAdState.Loading } else states
}

// -------------------------------------------------------------------------------------------------
// Compose wrappers
// -------------------------------------------------------------------------------------------------

/**
 * Square-ish tile with the same corner shape as the library / tool tiles: video on top, then the
 * "Ad" label and the headline. The video area is 120 dp tall, the minimum AdMob allows for video.
 * Draws nothing when the ad failed (callers normally leave the tile out of the grid in that case).
 */
@Composable
fun NativeAdTile(state: NativeAdState, modifier: Modifier = Modifier, height: Dp = 150.dp) {
    val shape = RoundedCornerShape(24.dp)
    when (state) {
        NativeAdState.Failed -> Unit
        NativeAdState.Loading -> AdPlaceholder(modifier.height(height), shape)
        is NativeAdState.Loaded -> AdFrame(modifier.height(height), shape) {
            AdContent(state.ad, tile = true, Modifier.fillMaxSize())
        }
    }
}

/** Full-width horizontal card (video on the left, text and button on the right) for list pages. */
@Composable
fun NativeAdRow(state: NativeAdState, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    when (state) {
        NativeAdState.Failed -> Unit
        NativeAdState.Loading -> AdPlaceholder(modifier.fillMaxWidth().height(AD_ROW_HEIGHT), shape)
        is NativeAdState.Loaded -> AdFrame(modifier.fillMaxWidth().height(AD_ROW_HEIGHT), shape) {
            AdContent(state.ad, tile = false, Modifier.fillMaxSize())
        }
    }
}

private val AD_ROW_HEIGHT = 136.dp

@Composable
private fun AdFrame(modifier: Modifier, shape: Shape, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, AdAccent.copy(alpha = 0.8f), shape),
        content = content
    )
}

@Composable
private fun AdPlaceholder(modifier: Modifier, shape: Shape) {
    val alpha = pulseAlpha()
    Box(
        modifier
            .graphicsLayer { this.alpha = alpha }
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
    )
}

@Composable
private fun AdContent(ad: NativeAd, tile: Boolean, modifier: Modifier) {
    val titleColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    AndroidView(
        modifier = modifier,
        factory = { ctx -> if (tile) buildTileView(ctx) else buildRowView(ctx) },
        update = { view ->
            val h = view.tag as AdHolder
            h.headline.setTextColor(titleColor)
            h.headline.text = ad.headline.orEmpty()
            h.body?.let {
                it.setTextColor(mutedColor)
                it.text = ad.body.orEmpty()
                it.visibility = if (ad.body.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            h.cta?.let {
                it.text = ad.callToAction.orEmpty()
                it.visibility = if (ad.callToAction.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            if (h.bound !== ad) {
                // The views must be registered before the ad is attached to the NativeAdView.
                view.mediaView = h.media
                view.headlineView = h.headline
                h.body?.let { view.bodyView = it }
                h.cta?.let { view.callToActionView = it }
                view.setNativeAd(ad)
                h.bound = ad
            }
        }
    )
}

// -------------------------------------------------------------------------------------------------
// The ad layouts, built in code (no XML needed)
// -------------------------------------------------------------------------------------------------

private class AdHolder(
    val media: MediaView,
    val headline: TextView,
    val body: TextView?,
    val cta: TextView?
) {
    var bound: NativeAd? = null
}

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

private fun Context.px(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

private fun Context.rounded(color: Int, radiusDp: Int): GradientDrawable =
    GradientDrawable().apply {
        setColor(color)
        cornerRadius = radiusDp * resources.displayMetrics.density
    }

/** The "Ad" label every native ad must show. */
private fun adBadge(ctx: Context): TextView = TextView(ctx).apply {
    text = "Ad"
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
    typeface = Typeface.DEFAULT_BOLD
    setTextColor(0xFF1F2A44.toInt())
    gravity = Gravity.CENTER
    background = ctx.rounded(0xFFFFC53D.toInt(), 4)
    minWidth = ctx.px(20)
    minHeight = ctx.px(16)
    setPadding(ctx.px(5), ctx.px(1), ctx.px(5), ctx.px(1))
}

private fun buildTileView(ctx: Context): NativeAdView {
    val media = MediaView(ctx).apply { layoutParams = LinearLayout.LayoutParams(MATCH, ctx.px(120)) }
    val headline = TextView(ctx).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = ctx.px(6) }
    }
    val footer = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = ctx.px(3) }
        addView(adBadge(ctx))
        addView(headline)
    }
    val column = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(ctx.px(5), ctx.px(5), ctx.px(5), ctx.px(4))
        layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
        addView(media)
        addView(footer)
    }
    return NativeAdView(ctx).apply {
        addView(column)
        tag = AdHolder(media, headline, body = null, cta = null)
    }
}

private fun buildRowView(ctx: Context): NativeAdView {
    val media = MediaView(ctx).apply { layoutParams = LinearLayout.LayoutParams(ctx.px(120), ctx.px(120)) }
    val headline = TextView(ctx).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = ctx.px(6) }
    }
    val header = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.TOP
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP)
        addView(adBadge(ctx), LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = ctx.px(1) })
        addView(headline)
    }
    val body = TextView(ctx).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = ctx.px(3) }
    }
    val cta = TextView(ctx).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(0xFFFFFFFF.toInt())
        gravity = Gravity.CENTER
        maxLines = 1
        background = ctx.rounded(BrandGreen.toArgb(), 16)
        setPadding(ctx.px(14), ctx.px(6), ctx.px(14), ctx.px(6))
        layoutParams = LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = ctx.px(6) }
    }
    val texts = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f).apply { marginStart = ctx.px(10) }
        addView(header)
        addView(body)
        addView(cta)
    }
    val row = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(ctx.px(8), ctx.px(8), ctx.px(8), ctx.px(8))
        layoutParams = FrameLayout.LayoutParams(MATCH, MATCH)
        addView(media)
        addView(texts)
    }
    return NativeAdView(ctx).apply {
        addView(row)
        tag = AdHolder(media, headline, body, cta)
    }
}
