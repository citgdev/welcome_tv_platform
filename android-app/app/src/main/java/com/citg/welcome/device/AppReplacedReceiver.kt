package com.citg.welcome.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.citg.welcome.service.StatePollingService

/**
 * The app has just been updated (App Updates): Android stopped it to install
 * the new version. Start it again, as after a power cut. It was on screen
 * when the update started (AppUpdater only installs then), so it comes back
 * to the front.
 */
class AppReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        Log.i("AppReplacedReceiver", "app updated: starting it again")
        try {
            StatePollingService.start(context)
        } catch (e: Exception) {
            Log.w("AppReplacedReceiver", "could not start polling service", e)
        }
        BootLaunch.bringToFront(context)
    }
}
