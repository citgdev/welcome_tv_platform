package com.citg.welcome.data.api

import com.citg.welcome.BuildConfig
import com.citg.welcome.data.DeviceStore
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
            val token = deviceStore.deviceToken()
            val request = if (token.isNullOrBlank()) {
                chain.request()
            } else {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            }
            chain.proceed(request)
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(auth)
            .apply {
                if (BuildConfig.DEBUG) {
                    // BASIC, not BODY: never log a guest name or a bill.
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
