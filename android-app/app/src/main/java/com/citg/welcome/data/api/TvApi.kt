package com.citg.welcome.data.api

import com.citg.welcome.data.model.ClearedRequest
import com.citg.welcome.data.model.Content
import com.citg.welcome.data.model.Guest
import com.citg.welcome.data.model.Heartbeat
import com.citg.welcome.data.model.RegisterRequest
import com.citg.welcome.data.model.RegisterResponse
import com.citg.welcome.data.model.TvState
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * The CITG server's TV endpoints (plan section 6).
 *
 * The device token in the Authorization header tells the server which hotel and
 * room this box is, so no call ever carries a room number.
 */
interface TvApi {

    /** Once, at install: swap the dashboard's setup code for this box's token. */
    @POST("register")
    suspend fun register(@Body body: RegisterRequest): RegisterResponse

    /** Every 10 s. Decides Welcome vs Vacant. */
    @GET("state")
    suspend fun state(): TvState

    /** At start-up and whenever `version` changes. */
    @GET("content")
    suspend fun content(): Content

    /** When the room is occupied and `version` changes. */
    @GET("guest")
    suspend fun guest(): Guest

    /** Every 60 s, for the dashboard's online/offline view. */
    @POST("heartbeat")
    suspend fun heartbeat(@Body body: Heartbeat): Response<Unit>

    /** Confirms the check-out wipe, so the server can clear its flag. */
    @POST("cleared")
    suspend fun cleared(@Body body: ClearedRequest = ClearedRequest()): Response<Unit>
}
