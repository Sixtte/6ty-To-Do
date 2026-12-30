package com.example.calendar

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed class GCalAuthOutcome {
    data class Authorized(val accessToken: String) : GCalAuthOutcome()
    data class NeedsResolution(val pendingIntent: PendingIntent) : GCalAuthOutcome()
    data class Failed(val message: String) : GCalAuthOutcome()
}

/**
 * Manages short-lived OAuth bearer tokens for Google Calendar via Google Identity Services
 * AuthorizationClient. Uses least-privilege `calendar.events` scope plus email identity.
 * No client secrets or long-lived refresh tokens are stored on device.
 */
class GoogleCalendarAuthManager(private val appContext: Context) {

    val requestedScopes: List<Scope> = listOf(
        Scope(SCOPE_CALENDAR_EVENTS),
        Scope(SCOPE_OPENID),
        Scope(SCOPE_USERINFO_EMAIL)
    )

    suspend fun authorize(context: Context = appContext): GCalAuthOutcome =
        suspendCancellableCoroutine { continuation ->
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(requestedScopes)
                .build()
            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!continuation.isActive) return@addOnSuccessListener
                    val pendingIntent = result.pendingIntent
                    val token = result.accessToken
                    when {
                        result.hasResolution() && pendingIntent != null ->
                            continuation.resume(GCalAuthOutcome.NeedsResolution(pendingIntent))
                        !token.isNullOrBlank() ->
                            continuation.resume(GCalAuthOutcome.Authorized(token))
                        else ->
                            continuation.resume(GCalAuthOutcome.Failed("No access token returned by Google"))
                    }
                }
                .addOnFailureListener { error ->
                    if (!continuation.isActive) return@addOnFailureListener
                    continuation.resume(
                        GCalAuthOutcome.Failed(error.localizedMessage ?: "Google authorization failed")
                    )
                }
        }

    fun extractTokenFromIntent(data: Intent?): String? {
        if (data == null) return null
        return try {
            Identity.getAuthorizationClient(appContext)
                .getAuthorizationResultFromIntent(data)
                .accessToken
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearToken(accessToken: String) {
        if (accessToken.isBlank()) return
        suspendCancellableCoroutine { continuation ->
            val request = ClearTokenRequest.builder()
                .setToken(accessToken)
                .build()
            Identity.getAuthorizationClient(appContext)
                .clearToken(request)
                .addOnCompleteListener {
                    if (continuation.isActive) continuation.resume(Unit)
                }
        }
    }

    suspend fun revokeAccess(accountEmail: String?) {
        if (accountEmail.isNullOrBlank()) return
        suspendCancellableCoroutine { continuation ->
            val request = RevokeAccessRequest.builder()
                .setScopes(requestedScopes)
                .setAccount(Account(accountEmail, GOOGLE_ACCOUNT_TYPE))
                .build()
            Identity.getAuthorizationClient(appContext)
                .revokeAccess(request)
                .addOnCompleteListener {
                    if (continuation.isActive) continuation.resume(Unit)
                }
        }
    }

    companion object {
        const val SCOPE_CALENDAR_EVENTS = "https://www.googleapis.com/auth/calendar.events"
        const val SCOPE_OPENID = "openid"
        const val SCOPE_USERINFO_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
        private const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }
}
