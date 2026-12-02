package com.citg.welcome.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.citg.welcome.MainActivity
import com.citg.welcome.service.StatePollingService

/**
 * Brings the TV back by itself after a power cut (plan section 7: visible
 * within 90 s of power returning).
 *
 * The HOME intent filter already makes the launcher open this app, but a box
 * that boots straight into another launcher, or one where the app was swiped
 * away, still needs this nudge.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            return
        }

        Log.i(TAG, "boot completed — starting the welcome screen")

        try {
            StatePollingService.start(context)
        } catch (e: Exception) {
            Log.w(TAG, "could not start polling service", e)
        }

        try {
            context.startActivity(
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Log.w(TAG, "could not start MainActivity", e)
        }
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}
