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
) {
    val isOccupied: Boolean get() = state == OCCUPIED

    companion object {
        const val OCCUPIED = "occupied"
        const val VACANT = "vacant"

        /** What the app shows before the server has answered, and whenever it can't. */
        val Unknown = TvState(state = VACANT, version = -1L)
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
    @SerialName("hotel_name") val hotelName: String = "Crown Regency",
    /** Eyebrow above the Vacant headline, e.g. "Crown Regency Hotels & Resorts". */
    @SerialName("brand_name") val brandName: String = "Crown Regency Hotels & Resorts",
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
)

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
 */
@Serializable
data class InfoTile(
    val key: String = "",
    val value: String = "",
    val detail: String? = null,
    val translations: Map<String, InfoTileText> = emptyMap(),
)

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
)

/**
 * POST /folio — the bill, behind the 4-digit PIN.
 *
 * Never written to disk and never kept after the Bill screen closes.
 */
@Serializable
data class Folio(
    @SerialName("guest_name") val guestName: String = "",
    @SerialName("stay_label") val stayLabel: String = "",
    @SerialName("updated_label") val updatedLabel: String = "",
    /** When the bill was last fetched from Hotelogix, ISO 8601 with offset. The app writes "Updated …" from it. */
    @SerialName("updated_at") val updatedAt: String? = null,
    val lines: List<FolioItem> = emptyList(),
    val charges: Double = 0.0,
    val payments: Double = 0.0,
    val balance: Double = 0.0,
)

@Serializable
data class FolioItem(
    val date: String = "",
    val description: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    @SerialName("is_payment") val isPayment: Boolean = false,
)

/** POST /register — swaps a one-time setup code for this box's token. */
@Serializable
data class RegisterRequest(@SerialName("setup_code") val setupCode: String)

@Serializable
data class RegisterResponse(
    @SerialName("device_token") val deviceToken: String = "",
    @SerialName("hotel_code") val hotelCode: String = "",
)

/** POST /folio request body. */
@Serializable
data class FolioRequest(val pin: String)

/** POST /heartbeat — health only, never guest data. */
@Serializable
data class Heartbeat(
    @SerialName("app_version") val appVersion: String,
    @SerialName("uptime_seconds") val uptimeSeconds: Long,
    @SerialName("last_error") val lastError: String? = null,
)

/** POST /cleared — confirms the check-out wipe finished. */
@Serializable
data class ClearedRequest(val cleared: Boolean = true)
