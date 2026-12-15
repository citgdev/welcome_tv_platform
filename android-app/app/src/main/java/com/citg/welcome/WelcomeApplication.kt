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
        TvRepository(api, deviceStore, ContentStore(this), GuestStore(this), updateProblem = { appUpdater.problem })
    }
    val streamingApps: StreamingAppCleaner by lazy { StreamingAppCleaner(this) }

    override fun onCreate() {
        super.onCreate()
        // Re-apply the lock-task whitelist on every start: a firmware update on
        // the box can quietly drop it.
        AdminReceiver.applyKioskPolicies(this)
    }
}
