package app.ytaudio

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/** Invisible share target. Validates the link, hands it to the service, and returns to the previous app. */
class ShareActivity : ComponentActivity() {

    private var url: String? = null
    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { start() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Some apps send EXTRA_TEXT as a CharSequence rather than a String, so read it generically.
        val text = intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        url = text.takeIf { YouTubeUrl.parse(it) != null }
        if (url == null) {
            val msg = if (YouTubeUrl.hasYouTubeHost(text)) R.string.err_unsupported else R.string.err_not_youtube
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        // Android 13+: without this, the media notification/lock-screen controls stay hidden.
        // Asked once (system dialog only); playback proceeds either way.
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Prefs.put(this, "notif_asked", true)       // the home screen then knows to point at system settings
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else start()
    }

    private fun start() {
        val started = Compat.startPlayback(
            this,
            Intent(this, PlaybackService::class.java)
                .setAction(PlaybackService.ACTION_PLAY)
                .putExtra(PlaybackService.EXTRA_URL, url)
                // Default: the new link replaces what is playing. Only the opt-in setting adds to the queue.
                .putExtra(PlaybackService.EXTRA_ENQUEUE, Prefs.shareMode(this) == "queue")
        )
        if (!started) Toast.makeText(this, R.string.err_start_blocked, Toast.LENGTH_LONG).show()
        finish()
    }
}
