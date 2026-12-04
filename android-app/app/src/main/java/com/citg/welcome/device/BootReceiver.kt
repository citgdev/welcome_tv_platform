package com.citg.welcome.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.citg.welcome.service.StatePollingService

/**
 * Brings the TV back by itself after a power cut (plan section 7: visible
 * within 90 s of power returning).
 *
 * The HOME intent filter already makes the launcher open this app, but a box
 * that boots straight into another launcher still needs this nudge
 * (see [BootLaunch]).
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

        // The service also brings the screen forward again during the first
        // minute, in case the box's own launcher comes up over it.
        try {
            StatePollingService.start(context, afterBoot = true)
        } catch (e: Exception) {
            Log.w(TAG, "could not start polling service", e)
        }

        BootLaunch.bringToFront(context)
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}
