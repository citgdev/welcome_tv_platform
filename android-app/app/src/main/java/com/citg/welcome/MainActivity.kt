package com.citg.welcome

import android.app.ActivityManager
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.lifecycle.ViewModelProvider
import com.citg.welcome.device.AppUpdater
import com.citg.welcome.device.BootLaunch
import com.citg.welcome.service.StatePollingService
import com.citg.welcome.ui.TvViewModel
import com.citg.welcome.ui.WelcomeApp
import com.citg.welcome.ui.screens.admin.AdminPinPad
import com.citg.welcome.ui.theme.CitgTheme

/**
 * The only activity. It is the box's home screen, so it opens on power-up and
 * the Home key always comes back here (plan section 7).
 *
 * Back is handled inside Compose (see WelcomeApp): on Welcome and Vacant it
 * does nothing, because dropping out of the home screen would leave a guest
 * looking at a bare Android launcher. Home, once this app is the box's default
 * home screen, comes back here too (see [onNewIntent]), so neither key ever
 * leaves the app.
 */
class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TvViewModel

    /** downTime of the OK hold we have already acted on, so one 5 s hold fires once. */
    private var adminExitFiredFor = Long.MIN_VALUE

    /** The admin PIN pad is up (after a 5 s OK hold): Settings open only with the right PIN. */
    private var pinPadOpen by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as WelcomeApplication
        saveHotelId(intent)

        // A welcome screen that goes to sleep is a black TV in a guest's room.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        viewModel = ViewModelProvider(
            this,
            TvViewModel.factory(app.repository, app.deviceStore),
        )[TvViewModel::class.java]

        StatePollingService.start(this)

        setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                // While the PIN pad is up, no key reaches the screen behind it.
                Box(modifier = Modifier.fillMaxSize().onPreviewKeyEvent { pinPadOpen }) {
                    WelcomeApp(
                        viewModel = viewModel,
                        streamingApps = app.streamingApps,
                    )
                }
                if (pinPadOpen) {
                    val content = app.repository.room.value.content
                    CitgTheme {
                        AdminPinPad(
                            pinHash = content.adminPinSha256,
                            hotelId = content.hotelId ?: app.deviceStore.hotelId(),
                            onRight = {
                                pinPadOpen = false
                                openAdminSettings()
                            },
                            onClose = { pinPadOpen = false },
                        )
                    }
                }
            }
        }
    }

    /**
     * Home pressed while the app is already open. It is the box's home screen
     * (singleTask), so Android hands the Home press to this activity: return to
     * Welcome/Vacant, which also closes Hotel Info.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        saveHotelId(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) viewModel.goHome()
    }

    /**
     * The hotel this box belongs to, given once at setup by
     * tools/setup-box.ps1 (`am start ... --ei hotel_id 85`). Kept on the box;
     * later starts (boot, Home) carry no ID and change nothing.
     */
    private fun saveHotelId(intent: Intent?) {
        val id = intent?.getIntExtra(EXTRA_HOTEL_ID, 0) ?: 0
        if (id > 0) (application as WelcomeApplication).deviceStore.setHotelId(id)
    }

    override fun onResume() {
        super.onResume()
        BootLaunch.inFront = true
        startLockTaskIfOwner()
    }

    /**
     * Pins the app to the screen so a guest cannot wander into Settings.
     *
     * Only works once the box is device owner (Setup B). On a pilot box this is
     * a no-op, and a failure here must never take the welcome screen down.
     */
    private fun startLockTaskIfOwner() {
        val app = application as WelcomeApplication
        if (!app.streamingApps.isDeviceOwner()) return
        try {
            if (!isInLockTaskMode()) startLockTask()
        } catch (e: Exception) {
            Log.w(TAG, "could not enter lock task mode", e)
        }
    }

    override fun onPause() {
        BootLaunch.inFront = false
        super.onPause()
    }

    /**
     * A guest is using the remote here: the app stops bringing itself forward
     * after boot. Not onUserInteraction, which Android also calls when another
     * app opens over this one, as a box's own launcher does at boot.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        BootLaunch.guestActive = true
        AppUpdater.lastKeyAt = SystemClock.elapsedRealtime() // an app update waits until nobody is using the TV

        // Admin escape hatch: hold OK for 5 s, then type the hotel's admin PIN
        // (Hotel Content), to leave the kiosk and open Settings (e.g. to set a
        // static IP). A normal tap still selects; only a full hold brings up the
        // PIN pad, so a guest can't get in. The app re-pins itself when the
        // admin returns to it (onResume), so the kiosk heals on its own.
        if (isOkKey(event.keyCode) && !pinPadOpen) {
            when (event.action) {
                KeyEvent.ACTION_DOWN ->
                    if (event.downTime != adminExitFiredFor &&
                        event.eventTime - event.downTime >= ADMIN_HOLD_MS
                    ) {
                        adminExitFiredFor = event.downTime
                        pinPadOpen = true
                        return true // swallow, so the long hold is not also a "select"
                    }

                KeyEvent.ACTION_UP ->
                    if (event.downTime == adminExitFiredFor) {
                        adminExitFiredFor = Long.MIN_VALUE
                        return true // swallow the release that ended the hold
                    }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun isOkKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
            keyCode == KeyEvent.KEYCODE_BUTTON_A

    /**
     * Leave the kiosk and open Android Settings, for an on-site admin (set a
     * static IP, change Wi-Fi, …). If Settings cannot open, re-pin at once so
     * the box is never left unlocked.
     */
    private fun openAdminSettings() {
        try {
            if (isInLockTaskMode()) stopLockTask()
        } catch (e: Exception) {
            Log.w(TAG, "could not leave lock task mode", e)
        }
        try {
            startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: Exception) {
            Log.w(TAG, "could not open Settings; re-pinning", e)
            startLockTaskIfOwner()
        }
    }

    private fun isInLockTaskMode(): Boolean {
        val am = getSystemService(ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    private companion object {
        const val TAG = "MainActivity"
        const val EXTRA_HOTEL_ID = "hotel_id"

        /** How long OK must be held to open the admin Settings escape hatch. */
        const val ADMIN_HOLD_MS = 5_000L
    }
}
