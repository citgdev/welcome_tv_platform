package com.citg.welcome.device

import android.os.SystemClock
import java.security.MessageDigest

/**
 * The admin PIN that guards the hidden Settings (hold OK for 5 s, MainActivity).
 *
 * Admins set it on the back office's Hotel Content page, one per hotel. The
 * server keeps and sends only its hash (`/content` `admin_pin_sha256`), and
 * the box keeps that with the rest of the content (ContentStore), so the PIN
 * also works while the box is offline. With no PIN set, Settings stays closed:
 * IT can still use adb.
 *
 * The hash is SHA-256 of "citg-tv-admin:<hotel ID>:<PIN>", hex, exactly as the
 * server makes it (tv/services.py admin_pin_hash).
 */
object AdminPin {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 8

    /** Wrong PINs in a row before the pad locks for [LOCK_MS]. */
    const val MAX_TRIES = 5
    const val LOCK_MS = 5 * 60_000L

    private var wrongTries = 0
    private var lockedUntil = 0L

    fun hash(hotelId: Int, pin: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest("citg-tv-admin:$hotelId:$pin".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** True when [pin] is the hotel's PIN ([expected] is its hash from the server). */
    fun matches(expected: String?, hotelId: Int?, pin: String): Boolean {
        if (expected.isNullOrBlank() || hotelId == null || pin.length !in MIN_LENGTH..MAX_LENGTH) return false
        return MessageDigest.isEqual(
            hash(hotelId, pin).toByteArray(),
            expected.trim().lowercase().toByteArray(),
        )
    }

    /** Milliseconds the pad stays locked after too many wrong PINs; 0 when it is open. */
    fun lockedForMs(now: Long = SystemClock.elapsedRealtime()): Long = (lockedUntil - now).coerceAtLeast(0L)

    /**
     * Checks a typed PIN, counting wrong ones: after [MAX_TRIES] in a row the
     * pad locks for [LOCK_MS] (kept in memory: a restart takes a minute too).
     */
    fun tryPin(expected: String?, hotelId: Int?, pin: String, now: Long = SystemClock.elapsedRealtime()): Result {
        if (lockedForMs(now) > 0) return Result.Locked
        if (matches(expected, hotelId, pin)) {
            wrongTries = 0
            return Result.Right
        }
        wrongTries++
        if (wrongTries >= MAX_TRIES) {
            wrongTries = 0
            lockedUntil = now + LOCK_MS
            return Result.Locked
        }
        return Result.Wrong
    }

    enum class Result { Right, Wrong, Locked }
}
