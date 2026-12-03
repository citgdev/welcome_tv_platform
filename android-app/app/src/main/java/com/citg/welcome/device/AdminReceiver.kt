package com.citg.welcome.device

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/**
 * Device owner receiver (plan sections 7 and 11).
 *
 * Set on a factory-reset box with:
 *   adb shell dpm set-device-owner com.citg.welcome/.device.AdminReceiver
 *
 * Once it is owner the app can stay locked on screen, clear the streaming apps'
 * data at check-out, and install its own updates silently.
 */
class AdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.i(TAG, "device admin enabled")
        applyKioskPolicies(context)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.w(TAG, "device admin disabled — the box is no longer locked down")
    }

    companion object {
        private const val TAG = "AdminReceiver"

        fun component(context: Context) = ComponentName(context, AdminReceiver::class.java)

        /**
         * Whitelists this app plus YouTube and Netflix for lock task mode, so a
         * guest can reach the streaming apps but nothing else.
         */
        fun applyKioskPolicies(context: Context) {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE)
                as? DevicePolicyManager ?: return
            if (!dpm.isDeviceOwnerApp(context.packageName)) return

            val admin = component(context)
            val allowed = buildList {
                add(context.packageName)
                addAll(StreamingAppCleaner.YOUTUBE_PACKAGES)
                addAll(StreamingAppCleaner.NETFLIX_PACKAGES)
            }.toTypedArray()

            try {
                dpm.setLockTaskPackages(admin, allowed)
                // The app is the home screen, so it must come back after a reboot
                // without anyone pressing a key. Android 11+ only: on Android 9/10
                // (minSdk 28) the method does not exist and would throw
                // NoSuchMethodError, which the catch below does not handle.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    dpm.setUserControlDisabledPackages(admin, listOf(context.packageName))
                }
            } catch (e: Exception) {
                Log.w(TAG, "could not apply kiosk policies", e)
            }
        }
    }
}
