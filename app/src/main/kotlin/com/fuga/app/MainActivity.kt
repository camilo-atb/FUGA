package com.fuga.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.fuga.app.core.AppContainer
import com.fuga.app.core.AppScaffold
import com.fuga.app.core.FugaApplication
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.resolveDarkTheme
import com.fuga.app.onboarding.OnboardingHost

// AppCompatActivity (not ComponentActivity) so the per-app language backport works on API 29 to 32.
class MainActivity : AppCompatActivity() {
    private val container: AppContainer
        get() = (application as FugaApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = container
        setContent {
            val mode by container.themeModeHolder.mode.collectAsState()
            val onboardingVisible by container.onboarding.visible.collectAsState()
            val dark = resolveDarkTheme(mode, isSystemInDarkTheme())
            // Keep system bar icons readable in the chosen mode, not only in the system mode.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                onDispose { }
            }
            FugaTheme(darkTheme = dark) {
                if (onboardingVisible) OnboardingHost(container) else AppScaffold(container)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-read the real permission and detection states every time the app comes back (2.3, 3.5).
        container.onResume(this)
    }

    override fun onPause() {
        // The NFC state receiver lives only while the app is visible.
        container.onPause(this)
        super.onPause()
    }
}
