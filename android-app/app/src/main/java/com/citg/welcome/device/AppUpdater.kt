package com.citg.welcome.device

import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.citg.welcome.BuildConfig
import com.citg.welcome.data.model.AppUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Installs new versions of this app sent from the back office (App Updates).
 *
 * The server names the version this box should run in its /state answer. When
 * it is newer than this app, the box downloads it and checks it is exactly the
 * file the server describes (size, SHA-256), the same app, the version
 * promised, and signed with the same key as the app running now. Then it waits
 * until nobody is using the TV (this app on screen, no remote key for
 * [IDLE_MS]), so a guest watching YouTube or reading Hotel Info is never
 * interrupted, and installs it silently: device owner may do that. Android
 * then restarts the app (see [AppReplacedReceiver]).
 *
 * A problem goes to the back office in the heartbeat's last_error as
 * "Update <version>: ...", shown on App Updates. Nothing here touches guest data.
 */
class AppUpdater(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val dir = File(context.noBackupFilesDir, "app-update")

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /** What the back office shows when an update can't go ahead; null when fine. */
    val problem: String? get() = prefs.getString(KEY_PROBLEM, null)

    /**
     * Called after every poll with the server's answer. [update] null from the
     * server = nothing to install. Never blocks the poll: work runs on its own.
     */
    fun check(update: AppUpdate?) {
        if (BuildConfig.DEMO) return
        if (update == null || update.versionCode <= BuildConfig.VERSION_CODE) {
            forgetAll()
            return
        }
        if (job?.isActive == true) return
        job = scope.launch {
            try {
                step(update)
            } catch (e: Exception) {
                Log.w(TAG, "update step failed", e)
                fail(update, "error ${e.javaClass.simpleName}", RETRY_LATER_MS)
            }
        }
    }

    private fun step(update: AppUpdate) {
        if (waitingAfterFailure(update)) return
        if (!isDeviceOwner()) {
            setProblem(update, "this box isn't device owner, so it can't install updates by itself " +
                "(set it up with -DeviceOwner, or install the APK by hand)")
            return
        }
        val apk = readyFile(update) ?: download(update) ?: return
        if (!isIdle()) return
        install(apk, update)
    }

    // ------------------------------------------------------------------ download and checks

    private fun fileFor(update: AppUpdate) = File(dir, "${update.versionCode}-${update.sha256.take(16)}.apk")

    /** The APK already downloaded and checked for this update, if any. */
    private fun readyFile(update: AppUpdate): File? {
        val file = fileFor(update)
        return if (file.isFile && prefs.getString(KEY_CHECKED, null) == file.name) file else null
    }

    private fun download(update: AppUpdate): File? {
        if (update.url.isBlank() || update.sha256.length != 64 || update.size <= 0) {
            fail(update, "the server sent an incomplete update", NEVER)
            return null
        }
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() } // an older download
        val part = File(dir, "download.part")
        val digest = MessageDigest.getInstance("SHA-256")
        Log.i(TAG, "downloading version ${update.versionName}")

        client.newCall(Request.Builder().url(update.url).build()).execute().use { response ->
            if (!response.isSuccessful) {
                fail(update, "download failed (HTTP ${response.code})", RETRY_LATER_MS)
                return null
            }
            val body = response.body ?: run {
                fail(update, "download failed (empty answer)", RETRY_LATER_MS)
                return null
            }
            var total = 0L
            body.byteStream().use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > update.size) {
                            fail(update, "the download is bigger than the server said", RETRY_LATER_MS)
                            return null
                        }
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                    }
                }
            }
            if (total != update.size) {
                fail(update, "the download stopped early ($total of ${update.size} bytes)", RETRY_LATER_MS)
                return null
            }
        }

        val sha = digest.digest().joinToString("") { "%02x".format(it) }
        if (!sha.equals(update.sha256, ignoreCase = true)) {
            part.delete()
            fail(update, "the download is damaged (checksum differs)", RETRY_LATER_MS)
            return null
        }

        val reason = whyNotInstallable(part, update)
        if (reason != null) {
            part.delete()
            fail(update, reason, NEVER) // the same file will never pass: wait for another
            return null
        }

        val file = fileFor(update)
        if (!part.renameTo(file)) {
            fail(update, "could not keep the download", RETRY_LATER_MS)
            return null
        }
        prefs.edit().putString(KEY_CHECKED, file.name).apply()
        setProblem(null, null)
        Log.i(TAG, "version ${update.versionName} downloaded and checked; installs when the TV is idle")
        return file
    }

    /** Null if [apk] is this app, the promised newer version, signed with our key. */
    private fun whyNotInstallable(apk: File, update: AppUpdate): String? {
        val pm = context.packageManager
        // GET_SIGNATURES is needed too: up to Android 10, getPackageArchiveInfo only reads an
        // APK's certificates when GET_SIGNATURES is set, so GET_SIGNING_CERTIFICATES alone gives
        // signingInfo = null on our API 28 boxes and every update was refused.
        @Suppress("DEPRECATION")
        val flags = PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        val archive = pm.getPackageArchiveInfo(apk.path, flags)
            ?: return "the file is not an Android app"
        if (archive.packageName != context.packageName) {
            return "the file is another app (${archive.packageName})"
        }
        val code = versionCodeOf(archive)
        if (code != update.versionCode) return "the file is version $code, not ${update.versionCode}"
        if (code <= BuildConfig.VERSION_CODE) return "the file isn't newer than the app on this box"

        val installed = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val theirs = signers(archive) ?: return "the file's signature can't be read"
        val ours = signers(installed) ?: return "this app's signature can't be read"
        if (theirs != ours) return "signed with a different key than the app on this box"
        return null
    }

    private fun signers(info: PackageInfo): Set<Signature>? {
        val signing = info.signingInfo ?: return null
        val list = if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
        return list?.toSet()?.takeIf { it.isNotEmpty() }
    }

    private fun versionCodeOf(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()

    // ------------------------------------------------------------------ install

    /** This app on screen and no remote key for [IDLE_MS]: nobody is using the TV. */
    private fun isIdle(): Boolean =
        BootLaunch.inFront && SystemClock.elapsedRealtime() - lastKeyAt >= IDLE_MS

    private fun install(apk: File, update: AppUpdate) {
        Log.i(TAG, "installing version ${update.versionName}")
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("app.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            prefs.edit()
                .putLong(KEY_INSTALLING, update.versionCode)
                .putString(KEY_INSTALLING_NAME, update.versionName)
                .apply()
            val result = PendingIntent.getBroadcast(
                context, sessionId,
                Intent(context, InstallResultReceiver::class.java).setPackage(context.packageName),
                // Mutable: the installer adds the result to it.
                PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0),
            )
            session.commit(result.intentSender)
        }
        // On success Android stops this app now and starts the new version.
    }

    /** The installer's answer (InstallResultReceiver): only failures reach us. */
    fun onInstallResult(status: Int, message: String?) {
        val code = prefs.getLong(KEY_INSTALLING, 0L)
        val name = prefs.getString(KEY_INSTALLING_NAME, null) ?: code.toString()
        prefs.edit().remove(KEY_INSTALLING).remove(KEY_INSTALLING_NAME).apply()
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> Log.i(TAG, "version $name installed")
            PackageInstaller.STATUS_PENDING_USER_ACTION -> record(name, "Android asked for someone to confirm the install", RETRY_LATER_MS)
            else -> record(name, "install failed (${message ?: "status $status"})", RETRY_LATER_MS)
        }
    }

    // ------------------------------------------------------------------ bookkeeping

    private fun isDeviceOwner(): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        return dpm?.isDeviceOwnerApp(context.packageName) == true
    }

    private fun waitingAfterFailure(update: AppUpdate): Boolean =
        prefs.getString(KEY_FAILED_SHA, null) == update.sha256 &&
            System.currentTimeMillis() < prefs.getLong(KEY_RETRY_AT, 0L)

    private fun fail(update: AppUpdate, reason: String, retryInMs: Long) {
        Log.w(TAG, "version ${update.versionName}: $reason")
        prefs.edit()
            .putString(KEY_FAILED_SHA, update.sha256)
            .putLong(KEY_RETRY_AT, if (retryInMs == NEVER) Long.MAX_VALUE else System.currentTimeMillis() + retryInMs)
            .apply()
        setProblem(update, reason)
    }

    private fun record(name: String, reason: String, retryInMs: Long) {
        Log.w(TAG, "version $name: $reason")
        prefs.edit()
            .putString(KEY_PROBLEM, "Update $name: $reason".take(240))
            .putLong(KEY_RETRY_AT, System.currentTimeMillis() + retryInMs)
            .apply()
    }

    private fun setProblem(update: AppUpdate?, reason: String?) {
        val text = if (update == null || reason == null) null else "Update ${update.versionName}: $reason".take(240)
        if (text != prefs.getString(KEY_PROBLEM, null)) prefs.edit().putString(KEY_PROBLEM, text).apply()
    }

    /** No update to install (none sent, or this app is already that version or newer). */
    private fun forgetAll() {
        if (prefs.all.isEmpty() && dir.listFiles().isNullOrEmpty()) return
        prefs.edit().clear().apply()
        dir.listFiles()?.forEach { it.delete() }
    }

    companion object {
        private const val TAG = "AppUpdater"
        private const val PREFS = "app_update"
        private const val KEY_PROBLEM = "problem"
        private const val KEY_CHECKED = "checked_file"
        private const val KEY_FAILED_SHA = "failed_sha"
        private const val KEY_RETRY_AT = "retry_at"
        private const val KEY_INSTALLING = "installing_code"
        private const val KEY_INSTALLING_NAME = "installing_name"

        private const val NEVER = -1L
        private const val RETRY_LATER_MS = 15 * 60 * 1000L

        /** No remote key for this long = nobody is using the TV. Shorter on test builds. */
        val IDLE_MS = if (BuildConfig.DEBUG) 60_000L else 5 * 60_000L

        /** Last remote key in this app (MainActivity); app start counts as one. */
        @Volatile
        var lastKeyAt: Long = SystemClock.elapsedRealtime()
    }
}
