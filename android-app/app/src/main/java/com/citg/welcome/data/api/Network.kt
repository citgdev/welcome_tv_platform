package com.citg.welcome.data.api

import com.citg.welcome.BuildConfig
import com.citg.welcome.data.DeviceStore
import com.citg.welcome.data.repo.localIpAddress
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Builds the single [TvApi] the app uses.
 *
 * Timeouts are short on purpose: a box with no server must fall back to the
 * Vacant screen inside ~30 s (plan section 7), so a call may not hang longer
 * than the 10 s poll interval.
 */
object Network {

    private val json = Json {
        ignoreUnknownKeys = true   // server may add fields; old boxes keep working
        coerceInputValues = true
        explicitNulls = false
    }

    fun create(deviceStore: DeviceStore): TvApi {
        val auth = Interceptor { chain ->
            // The box's permanent ID (BOX-<Android ID>) is how the server
            // authenticates it now: there is no per-box secret to keep in sync.
            // The token is still sent when present so an older server keeps working.
            val builder = chain.request().newBuilder()
                .header("X-Box-Id", "BOX-${deviceStore.boxId}")
            // Its LAN IP too, so the server fills in or follows the box's IP
            // within one poll (TV Boxes), not only at the next heartbeat.
            localIpAddress()?.let { builder.header("X-Box-Ip", it) }
            deviceStore.deviceToken()?.takeIf { it.isNotBlank() }?.let {
                builder.header("Authorization", "Bearer $it")
            }
            chain.proceed(builder.build())
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(auth)
            .apply {
                if (BuildConfig.DEBUG) {
                    // BASIC, not BODY: never log a guest name.
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                        }
                    )
                }
            }
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TvApi::class.java)
    }
}
