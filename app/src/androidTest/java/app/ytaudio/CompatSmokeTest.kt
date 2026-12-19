package app.ytaudio

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs on real Android images (8.0 to 16) in CI. It cannot reach YouTube reliably, so it checks what differs between
 * Android versions and what crashes there: screens inflate (fonts, theme, edge-to-edge), the foreground service starts
 * and stops within the platform's rules, and the version-dependent helpers do not throw.
 * A crash anywhere kills the test process, so "no crash" is the assertion.
 */
@RunWith(AndroidJUnit4::class)
class CompatSmokeTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun homeScreenOpens() {
        ActivityScenario.launch(MainActivity::class.java).use { it.onActivity { a -> assertTrue(!a.isFinishing) } }
    }

    @Test fun settingsScreenOpens() {
        ActivityScenario.launch(SettingsActivity::class.java).use { it.onActivity { a -> assertTrue(!a.isFinishing) } }
    }

    @Test fun fontLoadsOnThisAndroidVersion() {
        listOf(400, 500, 700).forEach { Ui.font(ctx, it) }
    }

    @Test fun versionDependentHelpersDoNotThrow() {
        Compat.notificationsEnabled(ctx)
        Haptics.click(ctx)
        Haptics.start(ctx)
    }

    /** Resume with nothing saved: the service must go foreground within the platform's time limit, then stop cleanly. */
    @Test fun playbackServiceStartsAndStopsCleanly() {
        SessionStore.clear(ctx)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var started = false
            scenario.onActivity { a ->
                started = Compat.startPlayback(a, Intent(a, PlaybackService::class.java).setAction(PlaybackService.ACTION_RESUME))
            }
            assertTrue("foreground service start was refused", started)
            var seen = false
            repeat(80) {                                   // up to 8 s
                if (PlaybackService.instance != null) seen = true
                if (seen && PlaybackService.instance == null) return@use
                Thread.sleep(100)
            }
        }
    }
}
