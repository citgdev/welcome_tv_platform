package com.citg.welcome.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.citg.welcome.data.model.Guest
import kotlinx.serialization.json.Json
import java.util.Calendar

/**
 * The last guest the server confirmed for this room, kept on the box so the
 * personalised Welcome screen (and its language button) survive ANY downtime —
 * a network or server outage, or a full power cut / reboot — not just a brief
 * network blip (plan section 7, "Outages").
 *
 * This is guest data on disk, which plan section 8 otherwise avoids, so it is
 * written encrypted (Android Keystore, like the device token in DeviceStore)
 * and tightly guarded:
 *   - it is only ever shown while the box is OFFLINE; any answer from the
 *     server wins and replaces it,
 *   - it is dropped the instant the server reports the room vacant / checked
 *     out (TvRepository.forgetGuest),
 *   - it is ignored once the stay's check-out DAY is over (midnight after the
 *     check-out date, not the check-out time: a late check-out the box could
 *     not hear about during an outage keeps the Welcome screen), and
 *   - it is ignored once it has not been confirmed for [MAX_AGE_MS].
 * So a checked-out guest's name can never linger on a TV.
 */
class GuestStore(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    } catch (e: Exception) {
        // Some cheap boxes ship a broken Keystore (see DeviceStore). Falling
        // back keeps the feature working on app-private storage.
        Log.w(TAG, "Keystore unavailable, falling back to plain prefs", e)
        context.getSharedPreferences(FALLBACK_FILE_NAME, Context.MODE_PRIVATE)
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** Keep [guest] as this room's confirmed guest, stamped [nowMs]. */
    fun save(guest: Guest, nowMs: Long) {
        try {
            prefs.edit()
                .putString(KEY_GUEST, json.encodeToString(Guest.serializer(), guest))
                .putLong(KEY_CONFIRMED_AT, nowMs)
                .apply()
        } catch (e: Exception) {
            Log.w(TAG, "save failed: ${e.javaClass.simpleName}")
        }
    }

    /** The server confirmed the same guest again at [nowMs]: keep the stamp fresh. */
    fun markConfirmed(nowMs: Long) {
        if (!prefs.contains(KEY_GUEST)) return
        prefs.edit().putLong(KEY_CONFIRMED_AT, nowMs).apply()
    }

    /** Forget the saved guest (check-out, or nothing valid left to show). */
    fun clear() {
        prefs.edit().remove(KEY_GUEST).remove(KEY_CONFIRMED_AT).apply()
    }

    /**
     * The saved guest to show while offline at [nowMs], or null when there is
     * none or a guard has tripped (too old, or past the stay's check-out).
     */
    fun loadValid(nowMs: Long): Guest? {
        val raw = prefs.getString(KEY_GUEST, null) ?: return null
        val confirmedAt = prefs.getLong(KEY_CONFIRMED_AT, 0L)
        if (confirmedAt <= 0L || nowMs - confirmedAt > MAX_AGE_MS) return null
        val guest = try {
            json.decodeFromString(Guest.serializer(), raw)
        } catch (e: Exception) {
            Log.w(TAG, "saved guest unreadable: ${e.javaClass.simpleName}")
            return null
        }
        if (guest.name.isBlank()) return null
        val cutoff = guest.checkOut?.let(::checkOutCutoffMillis)
        if (cutoff != null && nowMs >= cutoff) return null
        return guest
    }

    private companion object {
        const val TAG = "GuestStore"
        const val FILE_NAME = "citg_guest_secure"
        const val FALLBACK_FILE_NAME = "citg_guest"
        const val KEY_GUEST = "guest"
        const val KEY_CONFIRMED_AT = "confirmed_at"

        /**
         * Backstop for a long outage: after this long with no server
         * confirmation the saved guest is no longer shown. The check-out-time
         * guard is the primary limit; this covers a stay with no readable
         * check-out, or a box whose clock is wrong.
         */
        const val MAX_AGE_MS = 48L * 60 * 60 * 1000  // 48 hours
    }
}

/**
 * When an offline box stops showing the saved guest, from `/guest`
 * `check_out` ("2026-12-07" or "2026-12-07T12:00"): midnight at the END of the
 * check-out day, in the box's own time zone (the hotel's). The check-out time
 * itself is not the limit: staff often extend a stay on the day (a late
 * check-out), and a box that is offline can't hear about it, so cutting off at
 * the old time dropped a guest who was still in the room (2026-12-15). A guest
 * who really left is cleared by the server's first answer after the outage.
 * Null when the string can't be read.
 */
internal fun checkOutCutoffMillis(text: String): Long? {
    val match = CHECK_OUT.matchEntire(text.trim()) ?: return null
    val (year, month, day) = match.destructured
    val month0 = month.toInt() - 1
    if (month0 !in 0..11 || day.toInt() !in 1..31) return null
    val at = Calendar.getInstance().apply {
        clear()
        isLenient = false
        set(year.toInt(), month0, day.toInt(), 0, 0)
    }
    return runCatching {
        at.timeInMillis  // throws on an impossible date (isLenient = false)
        at.add(Calendar.DAY_OF_MONTH, 1)
        at.timeInMillis
    }.getOrNull()
}

private val CHECK_OUT = Regex("""(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2})(?::\d{2}(?:\.\d+)?)?(?:Z|[+-]\d{2}:?\d{2})?)?""")
