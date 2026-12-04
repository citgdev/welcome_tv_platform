package com.citg.welcome.device

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.citg.welcome.MainActivity

/**
 * Puts the welcome screen on the TV after the box powers up (plan section 7:
 * visible within 90 s of power returning).
 *
 * Being the box's default home app is not always enough. Some boxes start
 * their own launcher at boot anyway, and it can come up after our first start
 * and cover us. So during the first minute the app is brought back to the front
 * whenever it isn't there, until the guest has used the remote in it. After that
 * it never pulls itself forward, so a guest who has opened YouTube is left alone.
 *
 * Android 10 and newer block an app from opening itself from the background
 * unless it may "display over other apps". On those boxes that permission is
 * given once at setup (adb shell appops set <package> SYSTEM_ALERT_WINDOW allow).
 */
object BootLaunch {

    private const val TAG = "BootLaunch"

    /** How long after boot (ms) the screen is brought forward again. */
    val RETRY_DELAYS_MS = longArrayOf(5_000, 15_000, 30_000, 60_000)

    /** True while the welcome screen is the app on screen. */
    @Volatile
    var inFront = false

    /** True once a guest has pressed a key in the app: the retries stop for good. */
    @Volatile
    var guestActive = false

    /** False once there's no reason left to pull the app forward. */
    val needed: Boolean get() = !guestActive

    fun bringToFront(context: Context) {
        if (inFront || guestActive) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !Settings.canDrawOverlays(context)) {
            Log.w(TAG, "can't open the app after boot: display over other apps is not allowed")
        }
        try {
            context.startActivity(
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
        } catch (e: Exception) {
            Log.w(TAG, "could not start MainActivity", e)
        }
    }
}
