package com.citg.welcome.data.repo

import android.util.Log
import java.net.Inet4Address
import java.net.NetworkInterface
import com.citg.welcome.BuildConfig
import com.citg.welcome.data.ContentStore
import com.citg.welcome.data.DeviceStore
import com.citg.welcome.data.GuestStore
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
    /**
     * Staff warnings (the head dev's checks). Each stays up, through outages
     * and restarts, until its problem is fixed:
     *  - [registerProblem]: the box can't get into the system with its Box ID:
     *    no hotel ID (set up without `-HotelId`), or the server refused it.
     *    Not set by a network failure (that is [offline]);
     *  - [noIp]: the box has no IP address on any network (checked each poll);
     *  - [ipShared]: the server last said another box of this hotel reports
     *    this box's IP.
     */
    val registerProblem: Boolean = false,
    val noIp: Boolean = false,
    val ipShared: Boolean = false,
)

/**
 * Single source of truth for what this room's TV should show.
 *
 * Guest data is held in memory and, so the personalised screen survives any
 * downtime (a power cut included), also kept encrypted on the box (GuestStore),
 * guarded so a checked-out guest can never linger (plan sections 7 and 8).
 */
class TvRepository(
    private val api: TvApi,
    private val deviceStore: DeviceStore,
    private val contentStore: ContentStore,
    private val guestStore: GuestStore,
    /** An app update that can't go ahead (AppUpdater), reported like a poll error. */
    private val updateProblem: () -> String? = { null },
) {
    // Starts from the content saved on the box and, if the server-confirmed
    // guest is still within its guards (GuestStore), that guest too — so the
    // personalised screen is up the instant the box boots, before or without
    // the server. A box that has never reached the server uses the app's
    // standard content (Content()).
    private val _room = MutableStateFlow(
        guestStore.loadValid(System.currentTimeMillis()).let { cached ->
            RoomUi(
                state = if (cached != null) TvState.OfflineOccupied else TvState.Unknown,
                content = contentStore.load() ?: Content(),
                guest = cached,
                registered = deviceStore.isRegistered(),
                registerProblem = deviceStore.registerWarning,
                noIp = localIpAddress() == null,
                ipShared = deviceStore.ipSharedWarning,
            )
        }
    )
    val room: StateFlow<RoomUi> = _room.asStateFlow()

    /** Version we last fetched content/guest for; -1 forces a first fetch. */
    private var loadedVersion: Long = -1L
    private var consecutiveFailures: Int = 0
    private var lastError: String? = null
    private var lastConfirmWriteMs: Long = 0L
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
            setRegisterProblem(true)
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
            setRegisterProblem(false)
            loadedVersion = -1L
            true
        }
    } catch (e: HttpException) {
        // 4xx: the server answered and said no (unknown Box ID, unknown hotel).
        // 5xx is the server being down, not this box's problem.
        Log.w(TAG, "register failed: HTTP ${e.code()}")
        if (e.code() in 400..499) setRegisterProblem(true)
        false
    } catch (e: Exception) {
        Log.w(TAG, "register failed: ${e.javaClass.simpleName}")
        false
    }

    /**
     * One poll tick. Called every [POLL_INTERVAL_MS] by StatePollingService.
     *
     * On three failures in a row (~30 s) the box goes offline: it keeps showing
     * the last confirmed guest while GuestStore's guards hold (until the end
     * of the check-out day, 48 h at most), otherwise it drops to Vacant. A
     * stale name can never sit on a TV.
     */
    private fun setRegisterProblem(value: Boolean) {
        deviceStore.registerWarning = value
        _room.update { it.copy(registerProblem = value) }
    }

    suspend fun refresh() {
        val noIp = localIpAddress() == null
        if (_room.value.noIp != noIp) _room.update { it.copy(noIp = noIp) }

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
            if (consecutiveFailures >= FAILURES_BEFORE_VACANT) fallBackOffline()
            return
        }

        if (state.clearApps) {
            // Guest data goes now; the caller wipes the streaming apps and
            // then calls confirmCleared().
            forgetGuest()
        }

        val versionChanged = state.version != loadedVersion
        // The duplicate-IP warning follows the server's answers only, so an
        // outage or a restart can't hide it before it is fixed.
        deviceStore.ipSharedWarning = state.ipShared
        _room.update { it.copy(state = state, offline = false, ipShared = state.ipShared) }

        if (versionChanged) {
            val contentLoaded = loadContent()
            val guestLoaded = if (state.isOccupied) loadGuest() else true.also { forgetGuest() }
            // Only a version whose content and guest both arrived counts as
            // loaded. If one failed (a network blip just as the stay changed:
            // a new check-in or check-out, a corrected name), the next poll
            // fetches again instead of waiting for the next change.
            if (contentLoaded && guestLoaded) loadedVersion = state.version
        } else if (!state.isOccupied) {
            forgetGuest()
        }

        // Keep the saved guest's "last confirmed" stamp fresh (throttled), so a
        // long stay never trips GuestStore's staleness guard mid-stay.
        if (state.isOccupied && _room.value.guest != null) {
            val now = System.currentTimeMillis()
            if (now - lastConfirmWriteMs > CONFIRM_WRITE_THROTTLE_MS) {
                guestStore.markConfirmed(now)
                lastConfirmWriteMs = now
            }
        }
    }

    /** Returns false when it should be tried again on the next poll. */
    private suspend fun loadContent(): Boolean =
        try {
            val content = api.content()
            _room.update { it.copy(content = contentStore.withSavedImages(content)) }
            // Keep it for outages, with any new logo or photo, then point the
            // screens at the saved images.
            contentStore.save(content)
            val local = contentStore.withSavedImages(content)
            if (local != _room.value.content) _room.update { it.copy(content = local) }
            true
        } catch (e: Exception) {
            Log.w(TAG, "content failed: ${e.javaClass.simpleName}") // keep the copy we have
            answeredNo(e)
        }

    /** Returns false when it should be tried again on the next poll. */
    private suspend fun loadGuest(): Boolean =
        try {
            val guest = api.guest().takeIf { it.name.isNotBlank() }
            _room.update { it.copy(guest = guest) }
            // Keep the confirmed guest on the box (encrypted) for an outage; a
            // room the server confirms vacant clears it.
            if (guest != null) guestStore.save(guest, System.currentTimeMillis()) else guestStore.clear()
            true
        } catch (e: Exception) {
            Log.w(TAG, "guest failed: ${e.javaClass.simpleName}")
            val refused = answeredNo(e)
            // The server says occupied but the guest didn't arrive. No answer
            // or a server error is downtime: keep the guest saved on the box
            // (same guards as an outage) rather than blank the Welcome screen
            // until the next poll. A refusal (4xx, e.g. "vacant" just as the
            // guest left) means there is no guest to show.
            val keep = if (refused) null else guestStore.loadValid(System.currentTimeMillis())
            if (_room.value.guest != keep) _room.update { it.copy(guest = keep) }
            refused
        }

    /**
     * The server answered and refused (4xx, e.g. 404 "vacant" just as the guest
     * left): asking again won't change that until the version does. No answer
     * or a server error (5xx): worth trying again.
     */
    private fun answeredNo(e: Exception): Boolean = e is HttpException && e.code() in 400..499

    /** Server says vacant / checked out: the name leaves memory and the box. */
    private fun forgetGuest() {
        guestStore.clear()
        if (_room.value.guest != null) _room.update { it.copy(guest = null) }
    }

    /**
     * The server has been unreachable for ~30 s. Keep showing the last
     * confirmed guest while its guards hold (GuestStore), so an outage — a
     * power cut included — doesn't drop the TV to the standard screen;
     * otherwise show Vacant. Either way, re-fetch everything once the server
     * is back.
     */
    private fun fallBackOffline() {
        loadedVersion = -1L
        val cached = guestStore.loadValid(System.currentTimeMillis())
        if (cached != null) {
            _room.update { it.copy(state = TvState.OfflineOccupied, guest = cached, offline = true) }
        } else {
            guestStore.clear()
            _room.update { it.copy(state = TvState.Unknown, guest = null, offline = true) }
        }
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

        /** At most one "still here" write to GuestStore this often. */
        private const val CONFIRM_WRITE_THROTTLE_MS = 60_000L
    }
}

/**
 * This box's IPv4 address on the hotel network (wired or Wi-Fi), or null when
 * it has none. Private addresses (192.168.x, 10.x, 172.16-31.x) come first.
 */
internal fun localIpAddress(): String? = try {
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
