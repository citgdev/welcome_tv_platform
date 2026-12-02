package com.citg.welcome.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * This box's own settings.
 *
 * The device token is the one secret on the box, so it is kept in
 * EncryptedSharedPreferences, whose key lives in the Android Keystore
 * (plan section 9). No guest data is ever stored here.
 */
class DeviceStore(context: Context) {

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

    fun saveRegistration(token: String, hotelCode: String) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_HOTEL, hotelCode)
            .apply()
    }

    fun hotelCode(): String? = prefs.getString(KEY_HOTEL, null)

    /** Guest's chosen language for the app's own text. Not guest data. */
    var languageCode: String
        get() = prefs.getString(KEY_LANGUAGE, "en") ?: "en"
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    /** Used only when a box is being re-provisioned. */
    fun clearRegistration() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_HOTEL).apply()
    }

    private companion object {
        const val TAG = "DeviceStore"
        const val FILE_NAME = "citg_device_secure"
        const val FALLBACK_FILE_NAME = "citg_device"
        const val KEY_TOKEN = "device_token"
        const val KEY_HOTEL = "hotel_code"
        const val KEY_LANGUAGE = "language"
    }
}
