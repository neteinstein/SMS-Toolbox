package com.neteinstein.smsredirect.domain.repository

import com.neteinstein.smsredirect.domain.model.ScamCheckCounts
import com.neteinstein.smsredirect.domain.model.ScamSignalRecord
import kotlinx.coroutines.flow.Flow

/** Scam-warning metadata kept for Perfsentient, and the user's choice to share it. */
interface ScamSignalShareRepository {
    fun observeSharingEnabled(): Flow<Boolean>

    suspend fun isSharingEnabled(): Boolean

    /** Turning sharing off also deletes everything recorded so far. */
    suspend fun setSharingEnabled(enabled: Boolean)

    /** Counts one checked message on [day] (epoch day), and stores [record] when it was suspicious. */
    suspend fun record(
        day: Long,
        record: ScamSignalRecord?,
    )

    suspend fun signalsSince(sinceMs: Long): List<ScamSignalRecord>

    suspend fun counts(day: Long): ScamCheckCounts

    /** Forgets records older than [timestampMs] and counts older than [day]. */
    suspend fun deleteOlderThan(
        timestampMs: Long,
        day: Long,
    )
}
