package com.prince.ghanaianteacherslessonaid

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.prince.ghanaianteacherslessonaid.ads.Ads
import com.prince.ghanaianteacherslessonaid.ads.BannerAdBar
import com.prince.ghanaianteacherslessonaid.ui.navigation.AppNavigation
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlueDark
import com.prince.ghanaianteacherslessonaid.ui.theme.GhanaianTeachersLessonAidTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** True while the blue cover is up waiting for the launch ad (fresh start only). */
    private var launchCover by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Every screen starts with a blue header, so the status bar is transparent with light icons.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT))

        // Only a fresh start gets the launch ad: not a screen rotation, and not coming back to the app.
        val freshStart = savedInstanceState == null
        launchCover = freshStart && Ads.launchAdLikely(this)

        setContent {
            GhanaianTeachersLessonAidTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) {
                        var bannerVisible by remember { mutableStateOf(false) }
                        // The banner is pinned under the whole app, above the Android navigation
                        // buttons. While it is on screen it takes over the navigation-bar padding, so
                        // the screens above it do not add the same gap a second time.
                        Column(
                            Modifier
                                .fillMaxSize()
                                .then(if (bannerVisible) Modifier.navigationBarsPadding() else Modifier)
                        ) {
                            Box(Modifier.weight(1f).fillMaxWidth()) { AppNavigation() }
                            // It waits until the launch ad is done, so two ads never overlap.
                            if (!launchCover) {
                                BannerAdBar(onVisibleChange = { bannerVisible = it })
                            }
                        }
                        if (launchCover) LaunchCover()
                    }
                }
            }
        }

        lifecycleScope.launch {
            try {
                // Consent (only where the law asks for it) and starting the ad SDK.
                Ads.prepare(this@MainActivity)
                // If the cover was already dismissed by the safety net below, the app is open and
                // in use, so no launch ad is shown over it.
                if (freshStart && launchCover) Ads.showLaunchAd(this@MainActivity)
            } finally {
                launchCover = false
            }
        }
        // Safety net: whatever happens (slow consent form, bad network) the app opens within 8 seconds.
        lifecycleScope.launch {
            delay(8000)
            launchCover = false
        }
    }
}

/** Branded cover shown for a moment at launch so the ad appears on top of a loading screen. */
@Composable
private fun LaunchCover() {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BrandBlueDark, BrandBlue))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier
                    .size(88.dp)
                    .background(Color.White, RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.School, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(52.dp))
            }
            Text("Ghanaian Teachers Aid", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
