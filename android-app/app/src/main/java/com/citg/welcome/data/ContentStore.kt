package com.citg.welcome.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.citg.welcome.data.model.Content
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * The last good copy of the hotel's content, kept on the box so the screens
 * still look right when the server can't be reached, even after a power cut
 * (plan section 7, "Outages").
 *
 * Only hotel content is kept: name, logo, photo, welcome text, Hotel Info,
 * Wi-Fi and languages. Never the guest's name or the bill (plan section 8).
 *
 * The logo and photo are downloaded next to it, so they show with no network.
 * A file is fetched again only when its URL changes: when a hotel replaces an
 * image, the dashboard gives it a new URL.
 */
class ContentStore(context: Context) {

    private val dir = File(context.filesDir, "hotel-content")
    private val file = File(dir, "content.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Serializable
    private data class Saved(
        val content: Content,
        /** Image kind ("logo", "photo") to the URL its saved file came from. */
        val images: Map<String, String> = emptyMap(),
    )

    /** The saved content with its saved images, or null if the box has none yet. */
    fun load(): Content? = read()?.let { withSaved(it.content, it.images) }

    /** [content] with its logo and photo pointing at the saved files, where they match. */
    fun withSavedImages(content: Content): Content = withSaved(content, read()?.images.orEmpty())

    /** Keeps [content] and downloads any logo or photo the box doesn't have yet. Blocking: call off the main thread. */
    fun save(content: Content) {
        try {
            dir.mkdirs()
            val before = read()?.images.orEmpty()
            val images = mutableMapOf<String, String>()
            for ((kind, url) in listOf(LOGO to content.logoUrl, PHOTO to content.photoUrl)) {
                if (url == null || !url.startsWith("http")) continue
                val target = imageFile(kind, url)
                val have = before[kind] == url && target.isFile
                if (have || download(url, target)) images[kind] = url
            }
            write(Saved(content, images))
            deleteUnused(images)
        } catch (e: Exception) {
            Log.w(TAG, "save failed: ${e.javaClass.simpleName}")
        }
    }

    private fun withSaved(content: Content, images: Map<String, String>): Content = content.copy(
        logoUrl = local(LOGO, content.logoUrl, images),
        photoUrl = local(PHOTO, content.photoUrl, images),
    )

    private fun local(kind: String, url: String?, images: Map<String, String>): String? {
        if (url == null || images[kind] != url) return url
        val saved = imageFile(kind, url)
        return if (saved.isFile) Uri.fromFile(saved).toString() else url
    }

    /** One file name per URL, so the image cache never mixes up an old photo with a new one. */
    private fun imageFile(kind: String, url: String) =
        File(dir, "$kind-${url.hashCode().toUInt().toString(16)}")

    private fun download(url: String, target: File): Boolean = try {
        http.newCall(Request.Builder().url(url).build()).execute().use { response ->
            val body = response.body
            if (!response.isSuccessful || body == null) return false
            val partial = File(dir, target.name + ".part")
            partial.outputStream().use { out -> body.byteStream().copyTo(out) }
            partial.renameTo(target)
        }
    } catch (e: Exception) {
        Log.w(TAG, "image download failed: ${e.javaClass.simpleName}")
        false
    }

    private fun deleteUnused(images: Map<String, String>) {
        val keep = images.map { (kind, url) -> imageFile(kind, url).name }.toSet() + file.name
        dir.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }

    private fun read(): Saved? = try {
        if (file.isFile) json.decodeFromString(Saved.serializer(), file.readText()) else null
    } catch (e: Exception) {
        Log.w(TAG, "saved content unreadable: ${e.javaClass.simpleName}")
        null
    }

    /** Written beside the old copy and swapped in, so a power cut mid-write never leaves half a file. */
    private fun write(saved: Saved) {
        val partial = File(dir, file.name + ".part")
        partial.writeText(json.encodeToString(Saved.serializer(), saved))
        if (!partial.renameTo(file)) {
            file.delete()
            partial.renameTo(file)
        }
    }

    private companion object {
        const val TAG = "ContentStore"
        const val LOGO = "logo"
        const val PHOTO = "photo"
    }
}
