package com.citg.welcome.data

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.UUID

/**
 * This box's own settings.
 *
 * The device token is the one secret on the box, so it is kept in
 * EncryptedSharedPreferences, whose key lives in the Android Keystore
 * (plan section 9). No guest data is ever stored here.
 */
class DeviceStore(context: Context) {

    private val appContext: Context = context.applicationContext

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
        // Some cheap boxes ship a broken Keystore. Falling back keeps the TV
        // working; the dashboard can revoke the token if a box is lost.
        Log.w(TAG, "Keystore unavailable, falling back to plain prefs", e)
        context.getSharedPreferences(FALLBACK_FILE_NAME, Context.MODE_PRIVATE)
    }

    fun deviceToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun isRegistered(): Boolean = !deviceToken().isNullOrBlank()

    fun saveRegistration(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
    }

    /**
     * The hotel this box belongs to: the branch's ID in the dining system
     * (`M_Branch.BranchID`, e.g. 85 for Crown Regency Hotel & Towers). Set
     * when the box is set up (tools/setup-box.ps1 -HotelId) and sent when it
     * registers, so it shows up in that hotel's TV Boxes page only. Null
     * until set: the box then doesn't register.
     */
    fun hotelId(): Int? = prefs.getInt(KEY_HOTEL_ID, 0).takeIf { it > 0 }

    /**
     * Saves the hotel ID given at setup. A box moved to another hotel drops
     * its token, so it registers again under the new hotel.
     */
    fun setHotelId(id: Int) {
        if (id <= 0 || id == hotelId()) return
        prefs.edit().putInt(KEY_HOTEL_ID, id).remove(KEY_TOKEN).apply()
    }

    /**
     * This box's own ID, sent when it registers itself (there is no setup-code
     * screen). Android's per-device ID; if a box has none, a random ID made once
     * and kept, so the same box always registers as the same box.
     */
    val boxId: String by lazy {
        val androidId = Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        if (!androidId.isNullOrBlank() && androidId != BROKEN_ANDROID_ID) {
            androidId.uppercase()
        } else {
            prefs.getString(KEY_BOX_ID, null) ?: UUID.randomUUID().toString().replace("-", "").uppercase()
                .also { prefs.edit().putString(KEY_BOX_ID, it).apply() }
        }
    }

    /** Guest's chosen language for the app's own text. Not guest data. */
    var languageCode: String
        get() = prefs.getString(KEY_LANGUAGE, "en") ?: "en"
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    /**
     * The TV's staff warnings, kept across restarts and outages so they stay up
     * until the problem is actually fixed: the server last said another box
     * of this hotel has this box's IP, or last refused this box's Box ID.
     */
    var ipSharedWarning: Boolean
        get() = prefs.getBoolean(KEY_WARN_IP_SHARED, false)
        set(value) {
            if (value != ipSharedWarning) prefs.edit().putBoolean(KEY_WARN_IP_SHARED, value).apply()
        }

    var registerWarning: Boolean
        get() = prefs.getBoolean(KEY_WARN_REGISTER, false)
        set(value) {
            if (value != registerWarning) prefs.edit().putBoolean(KEY_WARN_REGISTER, value).apply()
        }

    /** Used only when a box is being re-provisioned. */
    fun clearRegistration() {
        prefs.edit().remove(KEY_TOKEN).apply()
    }

    private companion object {
        const val TAG = "DeviceStore"
        const val FILE_NAME = "citg_device_secure"
        const val FALLBACK_FILE_NAME = "citg_device"
        const val KEY_TOKEN = "device_token"
        const val KEY_HOTEL_ID = "hotel_id"
        const val KEY_LANGUAGE = "language"
        const val KEY_BOX_ID = "box_id"
        const val KEY_WARN_IP_SHARED = "warn_ip_shared"
        const val KEY_WARN_REGISTER = "warn_register"

        /** The ID an old Android bug gave many devices at once; useless as an ID. */
        const val BROKEN_ANDROID_ID = "9774d56d682e549c"
    }
}
