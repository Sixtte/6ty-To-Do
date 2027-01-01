package com.example.calendar

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class GCalApiResult<out T> {
    data class Success<T>(val data: T) : GCalApiResult<T>()
    data object Unauthorized : GCalApiResult<Nothing>()
    data object NotFound : GCalApiResult<Nothing>()
    data class NetworkError(val message: String) : GCalApiResult<Nothing>()
    data class HttpError(val code: Int, val message: String) : GCalApiResult<Nothing>()
}

/**
 * Minimal OkHttp wrapper for Google Calendar v3 (`primary` calendar events) and OAuth userinfo.
 * Never logs bearer tokens or raw authorization headers.
 */
class GoogleCalendarApiClient(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchUserEmail(accessToken: String): GCalApiResult<String?> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(USERINFO_URL)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            execute(request) { body ->
                if (body.isBlank()) null else JSONObject(body).optString("email").takeIf { it.isNotBlank() }
            }
        }

    suspend fun createEvent(accessToken: String, eventJson: JSONObject): GCalApiResult<String> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(EVENTS_BASE_URL)
                .header("Authorization", "Bearer $accessToken")
                .post(eventJson.toString().toRequestBody(jsonMediaType))
                .build()
            execute(request) { body ->
                val id = JSONObject(body).optString("id")
                if (id.isBlank()) throw IOException("Missing event id in Calendar response")
                id
            }
        }

    suspend fun getEventDescription(
        accessToken: String,
        eventId: String
    ): GCalApiResult<String?> = withContext(Dispatchers.IO) {
        val encodedId = URLEncoder.encode(eventId, "UTF-8")
        val request = Request.Builder()
            .url("$EVENTS_BASE_URL/$encodedId?fields=description")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        execute(request) { body ->
            if (body.isBlank()) {
                null
            } else {
                val obj = JSONObject(body)
                if (obj.has("description") && !obj.isNull("description")) {
                    obj.optString("description")
                } else {
                    null
                }
            }
        }
    }

    suspend fun listEvents(
        accessToken: String,
        timeMinIso: String,
        timeMaxIso: String,
        maxResults: Int = 250
    ): GCalApiResult<JSONObject> = withContext(Dispatchers.IO) {
        val encMin = URLEncoder.encode(timeMinIso, "UTF-8")
        val encMax = URLEncoder.encode(timeMaxIso, "UTF-8")
        val url = "$EVENTS_BASE_URL?singleEvents=true&orderBy=startTime&timeMin=$encMin&timeMax=$encMax&maxResults=$maxResults"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        execute(request) { body ->
            if (body.isBlank()) JSONObject() else JSONObject(body)
        }
    }

    suspend fun updateEvent(
        accessToken: String,
        eventId: String,
        eventJson: JSONObject
    ): GCalApiResult<String> = withContext(Dispatchers.IO) {
        val encodedId = URLEncoder.encode(eventId, "UTF-8")
        // PUT replaces task-managed fields cleanly, handling all-day <-> timed switches and clearing RRULE.
        val request = Request.Builder()
            .url("$EVENTS_BASE_URL/$encodedId")
            .header("Authorization", "Bearer $accessToken")
            .put(eventJson.toString().toRequestBody(jsonMediaType))
            .build()
        execute(request) { body ->
            JSONObject(body).optString("id").takeIf { it.isNotBlank() } ?: eventId
        }
    }

    suspend fun deleteEvent(accessToken: String, eventId: String): GCalApiResult<Unit> =
        withContext(Dispatchers.IO) {
            val encodedId = URLEncoder.encode(eventId, "UTF-8")
            val request = Request.Builder()
                .url("$EVENTS_BASE_URL/$encodedId")
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            try {
                httpClient.newCall(request).execute().use { response ->
                    when (response.code) {
                        in 200..299, 404, 410 -> GCalApiResult.Success(Unit)
                        401 -> GCalApiResult.Unauthorized
                        else -> {
                            val msg = extractGoogleErrorMessage(response.body?.string(), response.code)
                            GCalApiResult.HttpError(response.code, msg)
                        }
                    }
                }
            } catch (e: IOException) {
                GCalApiResult.NetworkError(e.message ?: "Network error")
            }
        }

    private fun <T> execute(request: Request, parse: (String) -> T): GCalApiResult<T> {
        return try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when (response.code) {
                    in 200..299 -> {
                        try {
                            GCalApiResult.Success(parse(body))
                        } catch (e: Exception) {
                            GCalApiResult.HttpError(response.code, e.message ?: "Invalid server response")
                        }
                    }
                    401 -> GCalApiResult.Unauthorized
                    404, 410 -> GCalApiResult.NotFound
                    else -> GCalApiResult.HttpError(
                        response.code,
                        extractGoogleErrorMessage(body, response.code)
                    )
                }
            }
        } catch (e: IOException) {
            GCalApiResult.NetworkError(e.message ?: "Network error")
        }
    }

    private fun extractGoogleErrorMessage(body: String?, statusCode: Int): String {
        if (body.isNullOrBlank()) return "Calendar request failed ($statusCode)"
        return try {
            val errorObj = JSONObject(body).optJSONObject("error")
            errorObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: "Calendar request failed ($statusCode)"
        } catch (_: Exception) {
            "Calendar request failed ($statusCode)"
        }
    }

    companion object {
        private const val EVENTS_BASE_URL =
            "https://www.googleapis.com/calendar/v3/calendars/primary/events"
        private const val USERINFO_URL =
            "https://www.googleapis.com/oauth2/v3/userinfo"

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }
}
