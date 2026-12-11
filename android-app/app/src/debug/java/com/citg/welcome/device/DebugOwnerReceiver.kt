package com.citg.welcome.device

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Test builds only (src/debug): gives up device owner, so a test box or the
 * emulator can be used normally again (a device owner app can't be removed).
 * Sent from the PC with adb (see src/debug/AndroidManifest.xml).
 */
class DebugOwnerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
        if (!dpm.isDeviceOwnerApp(context.packageName)) {
            Log.i(TAG, "not device owner: nothing to do")
            return
        }
        @Suppress("DEPRECATION")
        dpm.clearDeviceOwnerApp(context.packageName)
        Log.i(TAG, "device owner cleared")
    }

    private companion object {
        const val TAG = "DebugOwnerReceiver"
        const val ACTION = "com.citg.welcome.DEBUG_CLEAR_OWNER"
    }
}
