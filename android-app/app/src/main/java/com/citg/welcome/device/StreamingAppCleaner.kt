package com.citg.welcome.device

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/**
 * Finds, launches and wipes the installed streaming apps (plan section 7).
 *
 * Wiping at check-out is the important part: without it the next guest finds
 * the last guest still signed in to YouTube or Netflix. It needs device owner,
 * which Setup B provides; on a pilot box (Setup A) the wipe quietly no-ops and
 * [canClear] reports false so the dashboard can flag it.
 */
class StreamingAppCleaner(private val context: Context) {

    private val dpm: DevicePolicyManager? =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

    private val admin: ComponentName = ComponentName(context, AdminReceiver::class.java)

    /** Device owner is what allows lock task mode and clearing other apps' data. */
    fun isDeviceOwner(): Boolean =
        dpm?.isDeviceOwnerApp(context.packageName) == true

    fun canClear(): Boolean = isDeviceOwner() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    fun youTubePackage(): String? = firstInstalled(YOUTUBE_PACKAGES)

    fun netflixPackage(): String? = firstInstalled(NETFLIX_PACKAGES)

    /** Launches an app by package name. Returns false if it could not be started. */
    fun launch(packageName: String?): Boolean {
        if (packageName == null) return false
        val intent: Intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "could not launch $packageName", e)
            false
        }
    }

    /**
     * Clears the streaming apps' stored data, which signs the guest out.
     *
     * Best effort: a box that is not device owner simply cannot do this, and a
     * guest-room TV must not get stuck on check-out because of it.
     */
    fun clearStreamingData() {
        if (!canClear()) {
            Log.w(TAG, "not device owner; cannot clear streaming sign-ins")
            return
        }
        val manager = dpm ?: return
        (YOUTUBE_PACKAGES + NETFLIX_PACKAGES)
            .filter { isInstalled(it) }
            .forEach { packageName ->
                try {
                    manager.clearApplicationUserData(
                        admin,
                        packageName,
                        { it.run() },               // run the callback inline
                    ) { pkg, succeeded ->
                        Log.i(TAG, "cleared $pkg: $succeeded")
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "clear failed for $packageName", e)
                }
            }
    }

    private fun firstInstalled(candidates: List<String>): String? =
        candidates.firstOrNull { isInstalled(it) }

    private fun isInstalled(packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: Exception) {
        false
    }

    companion object {
        private const val TAG = "StreamingAppCleaner"

        /** TV build first, phone build as the fallback (plan section 7). */
        val YOUTUBE_PACKAGES = listOf(
            "com.google.android.youtube.tv",
            "com.google.android.youtube",
        )
        val NETFLIX_PACKAGES = listOf(
            "com.netflix.ninja",
            "com.netflix.mediaclient",
        )
    }
}
