package app.ytaudio

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Everything that behaves differently between Android versions and can fail at run time lives here, so the rest
 * of the app never needs to know. See docs/COMPATIBILITY.md for the full version-by-version table.
 */
object Compat {
    private const val TAG = "YTAudio"

    /**
     * Starts the playback service in the foreground. Android 12+ refuses this when the app is not allowed to start a
     * foreground service from where it is (ForegroundServiceStartNotAllowedException, an IllegalStateException), and
     * some phones throw a SecurityException; neither may crash the app. Returns false if it could not start.
     */
    fun startPlayback(ctx: Context, intent: Intent): Boolean = try {
        ContextCompat.startForegroundService(ctx, intent)
        true
    } catch (e: IllegalStateException) {
        Log.w(TAG, "foreground service start not allowed", e); ErrorLog.record(ctx, "Could not start playback", e); false
    } catch (e: SecurityException) {
        Log.w(TAG, "foreground service start refused", e); ErrorLog.record(ctx, "Could not start playback", e); false
    }

    /** Works on every version: Android 13+ runtime permission, and the per-app switch on Android 8 to 12. */
    fun notificationsEnabled(ctx: Context): Boolean = NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    /** The system page for this app's notifications (Android 8+). Falls back to the general app page. */
    fun openNotificationSettings(ctx: Context) = open(
        ctx,
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName),
        fallback = ::appInfoIntent
    )

    /** The list where the user can exempt apps from battery optimisation (Android 6+). */
    fun openBatterySettings(ctx: Context) = open(
        ctx, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), fallback = ::appInfoIntent
    )

    fun openAppInfo(ctx: Context) = open(ctx, appInfoIntent(ctx), fallback = null)

    private fun appInfoIntent(ctx: Context) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))

    /** Settings screens differ (or are missing) on some phone skins, so every launch has a fallback. */
    private fun open(ctx: Context, intent: Intent, fallback: ((Context) -> Intent)?) {
        try {
            ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Log.w(TAG, "settings screen unavailable: ${intent.action}", e)
            if (fallback != null) open(ctx, fallback(ctx), fallback = null)
        }
    }
}
