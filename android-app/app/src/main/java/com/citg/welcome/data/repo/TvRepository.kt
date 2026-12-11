package com.citg.welcome.data.repo

import android.util.Log
import java.net.Inet4Address
import java.net.NetworkInterface
import com.citg.welcome.BuildConfig
import com.citg.welcome.data.ContentStore
import com.citg.welcome.data.DeviceStore
import com.citg.welcome.data.api.TvApi
import com.citg.welcome.data.model.ClearedRequest
import com.citg.welcome.data.model.Content
import com.citg.welcome.data.model.Guest
import com.citg.welcome.data.model.Heartbeat
import com.citg.welcome.data.model.RegisterRequest
import com.citg.welcome.data.model.TvState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import retrofit2.HttpException

/** What the screens render. Guest is null whenever the room is not confirmed occupied. */
data class RoomUi(
    val state: TvState = TvState.Unknown,
    val content: Content = Content(),
    val guest: Guest? = null,
    val registered: Boolean = false,
    /** True after the server has failed to answer for ~30 s; false again on its first answer. */
    val offline: Boolean = false,
)

/**
 * Single source of truth for what this room's TV should show.
 *
 * Holds guest data in memory only: the guest's name is never written to disk
 * (plan section 8).
 */
class TvRepository(
    private val api: TvApi,
    private val deviceStore: DeviceStore,
    private val contentStore: ContentStore,
    /** An app update that can't go ahead (AppUpdater), reported like a poll error. */
    private val updateProblem: () -> String? = { null },
) {
    // Starts from the hotel content saved on the box, so the screens look
    // right before the server answers, or while it can't. A box that has
    // never reached the server uses the app's standard content (Content()).
    private val _room = MutableStateFlow(
        RoomUi(
            content = contentStore.load() ?: Content(),
            registered = deviceStore.isRegistered(),
        )
    )
    val room: StateFlow<RoomUi> = _room.asStateFlow()

    /** Version we last fetched content/guest for; -1 forces a first fetch. */
    private var loadedVersion: Long = -1L
    private var consecutiveFailures: Int = 0
    private var lastError: String? = null
    private val startedAt: Long = System.currentTimeMillis()

    /**
     * The box registers itself; there is no setup-code screen. It sends
     * `BOX-<its Android ID>` as the setup code and the hotel ID it was set up
     * with, so the server lists it in that hotel's TV Boxes page, where staff
     * assign it to a room. Until that succeeds the TV shows Vacant, and the
     * next poll tries again. A box with no hotel ID (set up without
     * `-HotelId`) doesn't register at all. The demo has no setup: it uses
     * the demo hotel.
     */
    private suspend fun registerSelf(): Boolean {
        val hotelId = deviceStore.hotelId() ?: if (BuildConfig.DEMO) DEMO_HOTEL_ID else null
        if (hotelId == null) {
            Log.w(TAG, "no hotel id: set the box up with setup-box.ps1 -HotelId")
            return false
        }
        return register("BOX-${deviceStore.boxId}", hotelId)
    }

    /** Swaps the box's ID for its token. Returns true when the box is now provisioned. */
    private suspend fun register(setupCode: String, hotelId: Int): Boolean = try {
        val response = api.register(RegisterRequest(setupCode.trim().uppercase(), hotelId))
        if (response.deviceToken.isBlank()) {
            false
        } else {
            deviceStore.saveRegistration(response.deviceToken)
            _room.update { it.copy(registered = true) }
            loadedVersion = -1L
            true
        }
    } catch (e: Exception) {
        Log.w(TAG, "register failed: ${e.javaClass.simpleName}")
        false
    }

    /**
     * One poll tick. Called every [POLL_INTERVAL_MS] by StatePollingService.
     *
     * On three failures in a row (~30 s) the screen drops to Vacant and the
     * guest's name leaves memory, so a stale name can never sit on a TV.
     */
    suspend fun refresh() {
        if (!deviceStore.isRegistered() && !registerSelf()) {
            _room.update { it.copy(registered = false) }
            return
        }

        val state = try {
            api.state().also {
                consecutiveFailures = 0
                lastError = null
            }
        } catch (e: Exception) {
            if (e is HttpException && e.code() == HTTP_UNAUTHORIZED) {
                // The server no longer knows this token: staff removed the box
                // on TV Boxes. Drop it and register again on the next poll, so
                // the box shows up there as a new box.
                Log.w(TAG, "token refused (401): registering again")
                deviceStore.clearRegistration()
            }
            consecutiveFailures++
            lastError = e.javaClass.simpleName
            Log.w(TAG, "state failed ($consecutiveFailures): ${e.javaClass.simpleName}")
            if (consecutiveFailures >= FAILURES_BEFORE_VACANT) fallBackToVacant()
            return
        }

        if (state.clearApps) {
            // Guest data goes now; the caller wipes the streaming apps and
            // then calls confirmCleared().
            forgetGuest()
        }

        val versionChanged = state.version != loadedVersion
        _room.update { it.copy(state = state, offline = false) }

        if (versionChanged) {
            loadContent()
            if (state.isOccupied) loadGuest() else forgetGuest()
            loadedVersion = state.version
        } else if (!state.isOccupied) {
            forgetGuest()
        }
    }

    private suspend fun loadContent() {
        try {
            val content = api.content()
            _room.update { it.copy(content = contentStore.withSavedImages(content)) }
            // Keep it for outages, with any new logo or photo, then point the
            // screens at the saved images.
            contentStore.save(content)
            val local = contentStore.withSavedImages(content)
            if (local != _room.value.content) _room.update { it.copy(content = local) }
        } catch (e: Exception) {
            Log.w(TAG, "content failed: ${e.javaClass.simpleName}") // keep the copy we have
        }
    }

    private suspend fun loadGuest() {
        try {
            val guest = api.guest()
            _room.update { it.copy(guest = guest.takeIf { g -> g.name.isNotBlank() }) }
        } catch (e: Exception) {
            Log.w(TAG, "guest failed: ${e.javaClass.simpleName}")
            forgetGuest()   // unconfirmed guest is never shown
        }
    }

    /** Server says vacant, or we can't reach it: the name must leave memory. */
    private fun forgetGuest() {
        if (_room.value.guest != null) _room.update { it.copy(guest = null) }
    }

    private fun fallBackToVacant() {
        loadedVersion = -1L   // re-fetch everything once the server is back
        _room.update { it.copy(state = TvState.Unknown, guest = null, offline = true) }
    }

    suspend fun sendHeartbeat() {
        if (!deviceStore.isRegistered()) return
        try {
            api.heartbeat(
                Heartbeat(
                    appVersion = BuildConfig.VERSION_NAME,
                    uptimeSeconds = (System.currentTimeMillis() - startedAt) / 1000,
                    lastError = lastError ?: updateProblem(),
                    ip = localIpAddress(),
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "heartbeat failed: ${e.javaClass.simpleName}")
        }
    }

    /** Tells the server the check-out wipe is done, so it drops `clear_apps`. */
    suspend fun confirmCleared() {
        try {
            api.cleared(ClearedRequest(true))
        } catch (e: Exception) {
            Log.w(TAG, "cleared failed: ${e.javaClass.simpleName}")
        }
    }

    companion object {
        private const val TAG = "TvRepository"

        private const val HTTP_UNAUTHORIZED = 401

        /** The demo build's hotel: CRHT, as in mock-api/content.json. */
        private const val DEMO_HOTEL_ID = 85

        /** Plan section 7. */
        const val POLL_INTERVAL_MS = 10_000L
        const val HEARTBEAT_INTERVAL_MS = 60_000L
        const val FAILURES_BEFORE_VACANT = 3
    }
}

/**
 * This box's IPv4 address on the hotel network (wired or Wi-Fi), or null when
 * it has none. Private addresses (192.168.x, 10.x, 172.16-31.x) come first.
 */
private fun localIpAddress(): String? = try {
    NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        .filter { it.isUp && !it.isLoopback && !it.isVirtual }
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>()
        .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress }
        .sortedByDescending { it.isSiteLocalAddress }
        .firstOrNull()
        ?.hostAddress
} catch (e: Exception) {
    null
}
