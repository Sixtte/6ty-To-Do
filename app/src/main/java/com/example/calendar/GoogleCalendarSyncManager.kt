package com.example.calendar

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.DateUtils
import com.example.data.GCalSyncState
import com.example.data.PreferencesStore
import com.example.data.SixtyDao
import com.example.data.TaskEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class GoogleCalendarSyncUiState(
    val isSyncing: Boolean = false,
    val lastError: String? = null,
    val needsReauth: Boolean = false
)

sealed class GCalSyncOutcome {
    data class Synced(val upsertedCount: Int, val deletedCount: Int) : GCalSyncOutcome()
    data object SkippedOfflineOrDisabled : GCalSyncOutcome()
    data object NeedsReauth : GCalSyncOutcome()
    data class Failed(val message: String) : GCalSyncOutcome()
}

/**
 * Serialized one-way sync engine pushing Sydue tasks (and queued deletions) to Google Calendar.
 * Guarded by a [Mutex] so concurrent edits and manual refreshes cannot duplicate events.
 */
class GoogleCalendarSyncManager(
    private val appContext: Context,
    private val dao: SixtyDao,
    private val prefsStore: PreferencesStore,
    private val authManager: GoogleCalendarAuthManager,
    private val apiClient: GoogleCalendarApiClient = GoogleCalendarApiClient()
) {
    private val syncMutex = Mutex()
    private val _uiState = MutableStateFlow(GoogleCalendarSyncUiState())
    val uiState: StateFlow<GoogleCalendarSyncUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.update { it.copy(lastError = null) }
    }

    fun resetStateOnDisconnect() {
        _uiState.value = GoogleCalendarSyncUiState()
    }

    suspend fun fetchAccountEmail(accessToken: String): String? {
        return when (val result = apiClient.fetchUserEmail(accessToken)) {
            is GCalApiResult.Success -> result.data
            else -> null
        }
    }

    suspend fun syncSilentlyIfEnabled(): GCalSyncOutcome {
        val prefs = prefsStore.getOnce()
        if (!prefs.isGCalConnected || !prefs.gcalSyncEnabled) {
            return GCalSyncOutcome.SkippedOfflineOrDisabled
        }
        if (!isOnline()) {
            return GCalSyncOutcome.SkippedOfflineOrDisabled
        }
        return when (val auth = authManager.authorize(appContext)) {
            is GCalAuthOutcome.Authorized -> syncWithToken(auth.accessToken, allowSilentRetry = true)
            is GCalAuthOutcome.NeedsResolution -> {
                _uiState.update { it.copy(needsReauth = true, lastError = null) }
                GCalSyncOutcome.NeedsReauth
            }
            is GCalAuthOutcome.Failed -> GCalSyncOutcome.Failed(auth.message)
        }
    }

    suspend fun syncWithToken(
        initialToken: String,
        allowSilentRetry: Boolean = true
    ): GCalSyncOutcome = syncMutex.withLock {
        val prefs = prefsStore.getOnce()
        if (!prefs.isGCalConnected || !prefs.gcalSyncEnabled) {
            return@withLock GCalSyncOutcome.SkippedOfflineOrDisabled
        }
        if (!isOnline()) {
            _uiState.update { it.copy(lastError = "Offline — changes will sync when reconnected.") }
            return@withLock GCalSyncOutcome.SkippedOfflineOrDisabled
        }

        _uiState.update { it.copy(isSyncing = true, lastError = null, needsReauth = false) }
        var activeToken = initialToken
        var retriedAuth = false
        var upserted = 0
        var deleted = 0

        try {
            suspend fun tryRefreshToken(): String? {
                if (!allowSilentRetry || retriedAuth) return null
                retriedAuth = true
                authManager.clearToken(activeToken)
                return when (val next = authManager.authorize(appContext)) {
                    is GCalAuthOutcome.Authorized -> {
                        activeToken = next.accessToken
                        next.accessToken
                    }
                    else -> null
                }
            }

            // 1. Drain detached deletions (from deleted tasks / categories / undone recurring spawns)
            val pendingDeletions = dao.getPendingCalendarDeletionsOnce()
            for (entry in pendingDeletions) {
                var result = apiClient.deleteEvent(activeToken, entry.eventId)
                if (result is GCalApiResult.Unauthorized) {
                    val refreshed = tryRefreshToken()
                    if (refreshed != null) {
                        result = apiClient.deleteEvent(refreshed, entry.eventId)
                    }
                }
                when (result) {
                    is GCalApiResult.Success, is GCalApiResult.NotFound -> {
                        dao.deletePendingCalendarDeletion(entry.eventId)
                        deleted++
                    }
                    is GCalApiResult.Unauthorized -> {
                        _uiState.update { it.copy(isSyncing = false, needsReauth = true, lastError = "Please reconnect Google Calendar.") }
                        return@withLock GCalSyncOutcome.NeedsReauth
                    }
                    is GCalApiResult.NetworkError -> {
                        _uiState.update { it.copy(isSyncing = false, lastError = "Network unavailable. Pending changes saved.") }
                        return@withLock GCalSyncOutcome.Failed(result.message)
                    }
                    is GCalApiResult.HttpError -> {
                        _uiState.update { it.copy(isSyncing = false, lastError = result.message) }
                        return@withLock GCalSyncOutcome.Failed(result.message)
                    }
                }
            }

            // 2. Push pending task deletes and upserts
            val pendingTasks = dao.getTasksPendingCalendarSyncOnce()
            for (task in pendingTasks) {
                when (task.gcalSyncStateEnum) {
                    GCalSyncState.PENDING_DELETE -> {
                        val eventId = task.googleCalendarEventId
                        if (eventId.isNullOrBlank()) {
                            dao.updateTaskCalendarSync(task.id, null, GCalSyncState.NONE.dbValue)
                            continue
                        }
                        var result = apiClient.deleteEvent(activeToken, eventId)
                        if (result is GCalApiResult.Unauthorized) {
                            val refreshed = tryRefreshToken()
                            if (refreshed != null) {
                                result = apiClient.deleteEvent(refreshed, eventId)
                            }
                        }
                        when (result) {
                            is GCalApiResult.Success, is GCalApiResult.NotFound -> {
                                dao.updateTaskCalendarSync(task.id, null, GCalSyncState.NONE.dbValue)
                                deleted++
                            }
                            is GCalApiResult.Unauthorized -> {
                                _uiState.update { it.copy(isSyncing = false, needsReauth = true, lastError = "Please reconnect Google Calendar.") }
                                return@withLock GCalSyncOutcome.NeedsReauth
                            }
                            is GCalApiResult.NetworkError -> {
                                _uiState.update { it.copy(isSyncing = false, lastError = "Network unavailable. Pending changes saved.") }
                                return@withLock GCalSyncOutcome.Failed(result.message)
                            }
                            is GCalApiResult.HttpError -> {
                                _uiState.update { it.copy(isSyncing = false, lastError = result.message) }
                                return@withLock GCalSyncOutcome.Failed(result.message)
                            }
                        }
                    }

                    GCalSyncState.PENDING_UPSERT -> {
                        val outcome = upsertTask(task, activeToken, ::tryRefreshToken)
                        when (outcome) {
                            is UpsertOutcome.Synced -> upserted++
                            is UpsertOutcome.Deleted -> deleted++
                            is UpsertOutcome.Unauthorized -> {
                                _uiState.update { it.copy(isSyncing = false, needsReauth = true, lastError = "Please reconnect Google Calendar.") }
                                return@withLock GCalSyncOutcome.NeedsReauth
                            }
                            is UpsertOutcome.Error -> {
                                _uiState.update { it.copy(isSyncing = false, lastError = outcome.message) }
                                return@withLock GCalSyncOutcome.Failed(outcome.message)
                            }
                        }
                    }

                    else -> Unit
                }
            }

            // 3. Pull read-only external events (-7 to +30 days) as Fixed blocks (non-fatal)
            pullExternalEvents(
                currentToken = activeToken,
                calendarEmail = prefs.gcalAccountEmail,
                tryRefreshToken = ::tryRefreshToken
            )

            prefsStore.setGCalLastSyncedAt(DateUtils.nowIsoUtc())
            _uiState.update { it.copy(isSyncing = false, lastError = null, needsReauth = false) }
            GCalSyncOutcome.Synced(upsertedCount = upserted, deletedCount = deleted)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Calendar sync failed"
            _uiState.update { it.copy(isSyncing = false, lastError = msg) }
            GCalSyncOutcome.Failed(msg)
        }
    }

    private suspend fun pullExternalEvents(
        currentToken: String,
        calendarEmail: String?,
        tryRefreshToken: suspend () -> String?
    ) {
        val todayKey = DateUtils.todayKey()
        val timeMin = GoogleCalendarEventMapper.formatUtcRfc3339(DateUtils.plusDaysKey(todayKey, -7), endOfDay = false)
        val timeMax = GoogleCalendarEventMapper.formatUtcRfc3339(DateUtils.plusDaysKey(todayKey, 30), endOfDay = true)
        var result = apiClient.listEvents(currentToken, timeMin, timeMax)
        if (result is GCalApiResult.Unauthorized) {
            val refreshed = tryRefreshToken()
            if (refreshed != null) {
                result = apiClient.listEvents(refreshed, timeMin, timeMax)
            }
        }
        if (result is GCalApiResult.Success) {
            val events = GoogleCalendarEventMapper.parseExternalEventsJson(
                responseJson = result.data,
                calendarEmail = calendarEmail
            )
            dao.replaceExternalCalendarEvents(events)
        }
    }

    private sealed class UpsertOutcome {
        data object Synced : UpsertOutcome()
        data object Deleted : UpsertOutcome()
        data object Unauthorized : UpsertOutcome()
        data class Error(val message: String) : UpsertOutcome()
    }

    private suspend fun upsertTask(
        task: TaskEntity,
        currentToken: String,
        tryRefreshToken: suspend () -> String?
    ): UpsertOutcome {
        var token = currentToken
        val eventJson = GoogleCalendarEventMapper.buildEventJson(task)
        if (eventJson == null) {
            // Task no longer has a due date: remove remote event if any.
            val existingId = task.googleCalendarEventId
            if (!existingId.isNullOrBlank()) {
                var delResult = apiClient.deleteEvent(token, existingId)
                if (delResult is GCalApiResult.Unauthorized) {
                    val refreshed = tryRefreshToken()
                    if (refreshed != null) {
                        token = refreshed
                        delResult = apiClient.deleteEvent(token, existingId)
                    }
                }
                if (delResult is GCalApiResult.Unauthorized) return UpsertOutcome.Unauthorized
                if (delResult is GCalApiResult.NetworkError) return UpsertOutcome.Error(delResult.message)
                if (delResult is GCalApiResult.HttpError) return UpsertOutcome.Error(delResult.message)
                dao.updateTaskCalendarSync(task.id, null, GCalSyncState.NONE.dbValue)
                return UpsertOutcome.Deleted
            }
            dao.updateTaskCalendarSync(task.id, null, GCalSyncState.NONE.dbValue)
            return UpsertOutcome.Deleted
        }

        val existingEventId = task.googleCalendarEventId
        val result: GCalApiResult<String> = if (!existingEventId.isNullOrBlank()) {
            // Fetch existing remote description so non-Sydue metadata/marker lines survive PUT updates.
            var remoteDescription: String? = null
            var fetchResult = apiClient.getEventDescription(token, existingEventId)
            if (fetchResult is GCalApiResult.Unauthorized) {
                val refreshed = tryRefreshToken()
                if (refreshed != null) {
                    token = refreshed
                    fetchResult = apiClient.getEventDescription(token, existingEventId)
                }
            }
            if (fetchResult is GCalApiResult.Success) {
                remoteDescription = fetchResult.data
            }

            val mergedJson = GoogleCalendarEventMapper.buildEventJson(
                task = task,
                remoteDescription = remoteDescription
            ) ?: eventJson

            var updateResult = apiClient.updateEvent(token, existingEventId, mergedJson)
            if (updateResult is GCalApiResult.Unauthorized) {
                val refreshed = tryRefreshToken()
                if (refreshed != null) {
                    token = refreshed
                    updateResult = apiClient.updateEvent(token, existingEventId, mergedJson)
                }
            }
            if (updateResult is GCalApiResult.NotFound) {
                // Event was deleted directly in Google Calendar: recreate it cleanly.
                apiClient.createEvent(token, eventJson)
            } else {
                updateResult
            }
        } else {
            var createResult = apiClient.createEvent(token, eventJson)
            if (createResult is GCalApiResult.Unauthorized) {
                val refreshed = tryRefreshToken()
                if (refreshed != null) {
                    token = refreshed
                    createResult = apiClient.createEvent(token, eventJson)
                }
            }
            createResult
        }

        return when (result) {
            is GCalApiResult.Success -> {
                dao.updateTaskCalendarSync(task.id, result.data, GCalSyncState.SYNCED.dbValue)
                UpsertOutcome.Synced
            }
            is GCalApiResult.Unauthorized -> UpsertOutcome.Unauthorized
            is GCalApiResult.NotFound -> UpsertOutcome.Error("Calendar event not found")
            is GCalApiResult.NetworkError -> UpsertOutcome.Error("Network unavailable. Pending changes saved.")
            is GCalApiResult.HttpError -> UpsertOutcome.Error(result.message)
        }
    }

    private fun isOnline(): Boolean {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
