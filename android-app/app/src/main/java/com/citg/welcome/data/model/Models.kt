package com.citg.welcome.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire models for the /api/tv endpoints (plan section 6).
 * (Never write "slash-star" inside a comment: Kotlin nests block comments, so
 * it opens a new one and the rest of the file is swallowed.)
 *
 * Every field has a default so a server that omits one never crashes a TV in a
 * guest room. Defaults are the safe/vacant option.
 */

/** GET /state — polled every 10 s. The server decides Vacant vs Welcome. */
@Serializable
data class TvState(
    val state: String = VACANT,
    val version: Long = 0L,
    @SerialName("clear_apps") val clearApps: Boolean = false,
    /** The app version this box should run (App Updates on the back office); null = none sent. */
    @SerialName("app_update") val appUpdate: AppUpdate? = null,
    /** Another box of this hotel reports the same IP: the TV shows a staff warning. */
    @SerialName("ip_shared") val ipShared: Boolean = false,
) {
    val isOccupied: Boolean get() = state == OCCUPIED

    companion object {
        const val OCCUPIED = "occupied"
        const val VACANT = "vacant"

        /** What the app shows before the server has answered, and whenever it can't. */
        val Unknown = TvState(state = VACANT, version = -1L)

        /** Shown from the saved stay (GuestStore) during an outage, until the server answers again. */
        val OfflineOccupied = TvState(state = OCCUPIED, version = -1L)
    }
}

/**
 * GET /content — branding and copy for this hotel. The last good copy is kept
 * on the box (ContentStore). These defaults are the app's standard content,
 * for a box that has never reached the server: Crown Regency's name, the
 * bundled logo and photo, the app's own welcome text, and no Hotel Info,
 * Wi-Fi or language list.
 */
@Serializable
data class Content(
    /**
     * The hotel's ID, the branch's ID in the dining system (e.g. 85 for
     * Crown Regency Hotel & Towers): picks the branch's photo built into the
     * app. Null or unknown means the standard photo.
     */
    @SerialName("hotel_id") val hotelId: Int? = null,
    @SerialName("hotel_name") val hotelName: String = "Crown Regency",
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("welcome_message") val welcomeMessage: String = "",
    /** The welcome line in other languages, by language code ("ja" -> "…"). */
    @SerialName("welcome_messages") val welcomeMessages: Map<String, String> = emptyMap(),
    /** The languages the guest can pick, in order. Empty means every one the app has. */
    val languages: List<Language> = emptyList(),
    @SerialName("info_tiles") val infoTiles: List<InfoTile> = emptyList(),
    /** The guest Wi-Fi, shown with a QR code on Welcome. Null or a blank name hides it. */
    val wifi: Wifi? = null,
    /**
     * The branch's online ordering site (e.g. https://dining.crownregency.online/?hotel=85 for CRHT, hotel ID 85),
     * shown as a QR code in the Dining pop-up. One per branch, set in the dashboard.
     */
    @SerialName("dining_url") val diningUrl: String? = null,
    /**
     * The hotel's own birthday message (English, set on Hotel Content), shown
     * under the birthday greeting to a guest using English. Null or blank, and
     * in every other language: the app's built-in message.
     */
    @SerialName("birthday_message") val birthdayMessage: String? = null,
    /**
     * SHA-256 of the hotel's admin PIN (Hotel Content), never the PIN itself:
     * the hidden Settings open only after it is typed (AdminPin). Null: no
     * PIN set, so Settings stay closed.
     */
    @SerialName("admin_pin_sha256") val adminPinSha256: String? = null,
)

/** The tile staff marked as Dining (it carries Order Food in Hotel Info), or null when none is. */
val Content.diningTile: InfoTile?
    get() = infoTiles.firstOrNull { it.role == InfoTile.ROLE_DINING }

/** [Content.diningUrl] when it is a web address a phone can open, else null. */
val Content.diningOrderUrl: String?
    get() = diningUrl?.trim()?.takeIf {
        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }

/** The hotel's guest Wi-Fi, set per hotel in the dashboard. */
@Serializable
data class Wifi(
    val ssid: String = "",
    val password: String = "",
    /** "WPA" (WPA/WPA2/WPA3), "WEP" or "nopass" for an open network. */
    val security: String = "WPA",
    /** True when the network doesn't broadcast its name. */
    val hidden: Boolean = false,
)

@Serializable
data class Language(
    val code: String = "en",
    val label: String = "English",
)

/**
 * One Hotel Info tile. Content is per hotel, set in the dashboard.
 * [translations] holds the tile in other languages, by language code; a field
 * left out there falls back to the one above it.
 *
 * [role] marks a tile the app also uses elsewhere: "dining" is the Dining
 * button on Welcome and its pop-up. Null for an ordinary tile.
 */
@Serializable
data class InfoTile(
    val role: String? = null,
    val key: String = "",
    val value: String = "",
    val detail: String? = null,
    val translations: Map<String, InfoTileText> = emptyMap(),
) {
    companion object {
        const val ROLE_DINING = "dining"
    }
}

@Serializable
data class InfoTileText(
    val key: String? = null,
    val value: String? = null,
    val detail: String? = null,
)

/**
 * GET /guest — occupied rooms only.
 *
 * Held in memory only and dropped at check-out or when the server goes quiet
 * (plan sections 7 and 8).
 */
@Serializable
data class Guest(
    val name: String = "",
    @SerialName("check_in") val checkIn: String? = null,
    @SerialName("check_out") val checkOut: String? = null,
    /**
     * True on the guest's birthday (from Hotelogix's date of birth), or on the
     * day staff switched on the birthday greeting for the room (Rooms).
     */
    val birthday: Boolean = false,
    /** The name staff typed to greet on the birthday; null or blank greets [name]. */
    @SerialName("birthday_name") val birthdayName: String? = null,
    /** The hotel's birthday title and message (Hotel Content), sent on the birthday only. English. */
    @SerialName("birthday_greeting") val birthdayGreeting: GuestMessage? = null,
    /** The hotel's Welcome message while it shows (its hours after check-in), English. */
    val welcome: GuestMessage? = null,
    /** The hotel's Check-out Reminder in its last hours before check-out, English. */
    val reminder: GuestMessage? = null,
)

/**
 * A message the hotel wrote on Hotel Content (M_WelcomeMessage), as staff
 * typed it: "{GuestName}" is where the app puts the guest's name. English only:
 * other languages show the app's own text.
 */
@Serializable
data class GuestMessage(
    val title: String = "",
    val message: String = "",
)

/**
 * POST /register — the box adds itself and gets its token. It sends its own
 * ID and the hotel it was set up for, so it appears in that hotel's TV Boxes
 * page, where staff pick its room.
 */
@Serializable
data class RegisterRequest(
    @SerialName("setup_code") val setupCode: String,
    @SerialName("hotel_id") val hotelId: Int,
)

@Serializable
data class RegisterResponse(
    @SerialName("device_token") val deviceToken: String = "",
)

/**
 * Part of GET /state: a new version of this app for the box to install
 * (device/AppUpdater). The box installs it only if [versionCode] is higher
 * than its own and the downloaded file matches [size] and [sha256].
 */
@Serializable
data class AppUpdate(
    @SerialName("version_code") val versionCode: Long = 0L,
    @SerialName("version_name") val versionName: String = "",
    val url: String = "",
    val size: Long = 0L,
    val sha256: String = "",
)

/** POST /heartbeat — health only, never guest data. */
@Serializable
data class Heartbeat(
    @SerialName("app_version") val appVersion: String,
    @SerialName("uptime_seconds") val uptimeSeconds: Long,
    @SerialName("last_error") val lastError: String? = null,
    /**
     * The box's own address on the hotel network (e.g. 192.168.14.31), so
     * the dashboard can tell boxes apart. The server can't see it: every box
     * reaches it through the hotel's one public address.
     */
    @SerialName("ip") val ip: String? = null,
)

/** POST /cleared — confirms the check-out wipe finished. */
@Serializable
data class ClearedRequest(val cleared: Boolean = true)
