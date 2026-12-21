package com.citg.welcome

import android.app.Application
import com.citg.welcome.data.ContentStore
import com.citg.welcome.data.DeviceStore
import com.citg.welcome.data.GuestStore
import com.citg.welcome.data.api.DemoTvApi
import com.citg.welcome.data.api.Network
import com.citg.welcome.data.api.TvApi
import com.citg.welcome.data.repo.TvRepository
import com.citg.welcome.device.AdminReceiver
import com.citg.welcome.device.AppUpdater
import com.citg.welcome.device.StreamingAppCleaner

/**
 * Wires the few singletons the app needs.
 *
 * Hand-rolled rather than a DI framework: this app has one repository and one
 * API, and a box with 2 GB of RAM should not pay for a graph it doesn't need.
 */
class WelcomeApplication : Application() {

    val deviceStore: DeviceStore by lazy { DeviceStore(this) }
    val api: TvApi by lazy {
        if (BuildConfig.DEMO) DemoTvApi(this) else Network.create(deviceStore)
    }
    val appUpdater: AppUpdater by lazy { AppUpdater(this) }
    val repository: TvRepository by lazy {
        TvRepository(api, deviceStore, ContentStore(this), GuestStore(this), updateProblem = {
            appUpdater.problem ?: setupProblem()
        })
    }
    val streamingApps: StreamingAppCleaner by lazy { StreamingAppCleaner(this) }

    /**
     * A box that isn't device owner can't wipe YouTube and Netflix at check-out,
     * nor stay locked on screen. Reported in the heartbeat (last_error), so TV
     * Boxes shows it, instead of failing silently. Not in the demo build.
     */
    private fun setupProblem(): String? =
        if (BuildConfig.DEMO || streamingApps.isDeviceOwner()) null
        else "Not device owner: YouTube and Netflix sign-ins can't be wiped at check-out, and the screen " +
            "isn't locked. Set the box up again with -DeviceOwner."

    override fun onCreate() {
        super.onCreate()
        // Re-apply the lock-task whitelist on every start: a firmware update on
        // the box can quietly drop it.
        AdminReceiver.applyKioskPolicies(this)
    }
}
