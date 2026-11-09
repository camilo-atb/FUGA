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
import com.fuga.app.core.AppScaffold
import com.fuga.app.core.FugaApplication
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.resolveDarkTheme

// AppCompatActivity (not ComponentActivity) so the per-app language backport works on API 29 to 32.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as FugaApplication).container
        setContent {
            val mode by container.themeModeHolder.mode.collectAsState()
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
                AppScaffold(container)
            }
        }
    }
}
