package com.fuga.app

import android.content.Intent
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
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.fuga.app.core.AppContainer
import com.fuga.app.core.AppScaffold
import com.fuga.app.core.FugaApplication
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.theme.resolveDarkTheme
import com.fuga.app.invitations.InvitationIntents
import com.fuga.app.onboarding.OnboardingHost
import com.fuga.app.platform.nfc.isReplayedFromHistory
import com.fuga.app.platform.nfc.isTagLaunch
import com.fuga.app.platform.nfc.ndefMessageOf

// AppCompatActivity (not ComponentActivity) so the per-app language backport works on API 29 to 32.
class MainActivity : AppCompatActivity() {
    private val container: AppContainer
        get() = (application as FugaApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        // D33: the splash theme hands over to Theme.Fuga here; it must run before super.onCreate().
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val container = container
        // A recreation (savedInstanceState != null) never replays the launch tag or the Invitation launch.
        if (savedInstanceState == null) {
            handleTagLaunch(intent)
            handleInvitationLaunch(intent)
        }
        setContent {
            val mode by container.themeModeHolder.mode.collectAsState()
            val landscape by container.landscapeHolder.landscape.collectAsState()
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
            FugaTheme(darkTheme = dark, landscape = landscape) {
                if (onboardingVisible) OnboardingHost(container) else AppScaffold(container)
            }
        }
    }

    // singleTask: a tag scanned while FUGA is open (in front or in the background) arrives here instead of creating a
    // second instance. singleTop was not enough when the app was behind another screen.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleTagLaunch(intent)
        handleInvitationLaunch(intent)
    }

    /**
     * An Invitation notification (content tap or "View options", 7.5) carries only the record id. The extra is cleared
     * afterwards so a recreation cannot open the screen again. Nothing about the Invitation is logged.
     */
    private fun handleInvitationLaunch(intent: Intent?) {
        val recordId = InvitationIntents.recordIdOf(intent) ?: return
        setIntent(Intent(Intent.ACTION_MAIN))
        container.onInvitationLaunched(recordId)
    }

    /**
     * NDEF_DISCOVERED (9.13): classify the tag's message and show the result on the Spaces screen. Nothing is written.
     * The action is cleared afterwards so a recreation cannot show it again. The payload is never logged.
     */
    private fun handleTagLaunch(intent: Intent?) {
        if (!isTagLaunch(intent)) return
        // A task restored from the recents list re-delivers its first intent: that is not a new touch (one Arrival per touch).
        val replayed = isReplayedFromHistory(intent)
        val message = if (replayed) null else ndefMessageOf(intent!!)
        setIntent(Intent(Intent.ACTION_MAIN))
        if (!replayed) container.onTagLaunched(message)
    }

    override fun onResume() {
        super.onResume()
        // Re-read the real permission and detection states every time the app comes back (2.3, 3.5).
        container.onResume(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // The quick-settings shade does not pause the Activity: re-read NFC when focus returns.
        if (hasFocus) container.onWindowFocusGained()
    }

    override fun onPause() {
        // The NFC state receiver lives only while the app is visible.
        container.onPause(this)
        super.onPause()
    }
}
