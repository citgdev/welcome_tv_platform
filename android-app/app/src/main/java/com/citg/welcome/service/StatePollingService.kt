package com.citg.welcome.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.citg.welcome.R
import com.citg.welcome.WelcomeApplication
import com.citg.welcome.device.BootLaunch
import com.citg.welcome.data.repo.TvRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlin.random.Random
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps this room's TV in step with the server (plan section 7).
 *
 * A foreground service, not a WorkManager job: the TV must switch to the
 * guest's name within seconds of check-in, and Android will not run background
 * work that often. The notification is invisible on a TV but is what keeps the
 * process alive.
 */
class StatePollingService : Service() {

    private val job: Job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)

    private var bootRetries: Job? = null

    private val repository: TvRepository
        get() = (application as WelcomeApplication).repository

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildNotification())
        startPolling()
        startHeartbeat()
    }

    private fun startPolling() = scope.launch {
        // After a hotel-wide power cut every box boots at once. A little
        // randomness keeps 500 rooms from asking the server in the same second
        // when it comes back.
        delay(Random.nextLong(POLL_JITTER_MS))
        while (isActive) {
            try {
                repository.refresh()
                handleCheckoutIfRequested()
                checkAppUpdate()
            } catch (e: Exception) {
                Log.w(TAG, "poll tick failed", e)
            }
            delay(TvRepository.POLL_INTERVAL_MS + Random.nextLong(-POLL_JITTER_MS / 2, POLL_JITTER_MS / 2))
        }
    }

    private fun startHeartbeat() = scope.launch {
        while (isActive) {
            delay(TvRepository.HEARTBEAT_INTERVAL_MS)
            try {
                repository.sendHeartbeat()
            } catch (e: Exception) {
                Log.w(TAG, "heartbeat failed", e)
            }
        }
    }

    /** App Updates: only on a real answer from the server, never while it can't be reached. */
    private fun checkAppUpdate() {
        val room = repository.room.value
        if (room.offline || room.state.version < 0) return
        (application as WelcomeApplication).appUpdater.check(room.state.appUpdate)
    }

    /**
     * Check-out: the guest's name has already left memory in the repository;
     * here we wipe the streaming sign-ins and tell the server it is done.
     */
    private suspend fun handleCheckoutIfRequested() {
        if (!repository.room.value.state.clearApps) return
        Log.i(TAG, "check-out: clearing streaming sign-ins")
        (application as WelcomeApplication).streamingApps.clearStreamingData()
        repository.confirmCleared()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra(EXTRA_AFTER_BOOT, false) == true) bringForwardAfterBoot()
        // Restart if Android kills us: a room with a dead poller shows a stale
        // screen, which is the one thing this app must never do.
        return START_STICKY
    }

    /** See [BootLaunch]: keeps the welcome screen in front during the first minute after boot. */
    private fun bringForwardAfterBoot() {
        // Both boot broadcasts start the service: one round of retries is enough.
        if (bootRetries?.isActive == true) return
        bootRetries = scope.launch { retryAfterBoot() }
    }

    private suspend fun retryAfterBoot() {
        var waited = 0L
        for (at in BootLaunch.RETRY_DELAYS_MS) {
            delay(at - waited)
            waited = at
            if (!BootLaunch.needed) return
            if (BootLaunch.inFront) continue
            Log.i(TAG, "welcome screen not in front ${at / 1000} s after boot: bringing it forward")
            BootLaunch.bringToFront(this@StatePollingService)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Room status",
                NotificationManager.IMPORTANCE_MIN,
            ).apply {
                description = "Keeps the welcome screen in step with the front desk."
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Connected to the front desk")
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "StatePollingService"
        private const val CHANNEL_ID = "room_status"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_JITTER_MS = 2_000L

        private const val EXTRA_AFTER_BOOT = "after_boot"

        fun start(context: Context, afterBoot: Boolean = false) {
            val intent = Intent(context, StatePollingService::class.java)
                .putExtra(EXTRA_AFTER_BOOT, afterBoot)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
