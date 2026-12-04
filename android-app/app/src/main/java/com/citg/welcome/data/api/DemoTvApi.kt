package com.citg.welcome.data.api

import android.content.Context
import com.citg.welcome.data.model.ClearedRequest
import com.citg.welcome.data.model.Content
import com.citg.welcome.data.model.Folio
import com.citg.welcome.data.model.FolioRequest
import com.citg.welcome.data.model.Guest
import com.citg.welcome.data.model.Heartbeat
import com.citg.welcome.data.model.RegisterRequest
import com.citg.welcome.data.model.RegisterResponse
import com.citg.welcome.data.model.TvState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The server, faked inside the app, for the demo build only (`-Pdemo=true`).
 *
 * Answers every call from the sample files in mock-api/, which the demo build
 * packs into the APK under assets/demo/, with the hotel photo and logo next to
 * them. Nothing goes over the network, so the demo shows every screen on any
 * phone or box. The bill is sample data, not a guest's: the real build never
 * stores a bill on the box.
 */
class DemoTvApi(private val context: Context) : TvApi {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private suspend fun read(name: String): String = withContext(Dispatchers.IO) {
        context.assets.open("demo/$name").bufferedReader().use { it.readText() }
    }

    override suspend fun register(body: RegisterRequest) =
        RegisterResponse(deviceToken = "demo", hotelCode = "DEMO")

    override suspend fun state(): TvState = json.decodeFromString(read("state.json"))

    override suspend fun content(): Content =
        json.decodeFromString<Content>(read("content.json")).copy(
            logoUrl = "$ASSETS/logo.png",
            photoUrl = "$ASSETS/hotel.webp",
        )

    override suspend fun guest(): Guest = json.decodeFromString(read("guest.json"))

    override suspend fun folio(body: FolioRequest): Response<Folio> =
        if (body.pin == DEMO_PIN) {
            // Stamped "now", so the demo bill reads "Updated just now".
            Response.success(
                json.decodeFromString<Folio>(read("folio.json")).copy(
                    updatedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(Date()),
                )
            )
        } else {
            Response.error(401, "".toResponseBody())
        }

    override suspend fun heartbeat(body: Heartbeat): Response<Unit> = Response.success(Unit)

    override suspend fun cleared(body: ClearedRequest): Response<Unit> = Response.success(Unit)

    private companion object {
        const val ASSETS = "file:///android_asset/demo"
        const val DEMO_PIN = "1234"
    }
}
