package com.neteinstein.smsredirect.data.repository

import android.content.SharedPreferences
import androidx.core.content.edit
import com.neteinstein.smsredirect.domain.model.ScamCheckCounts
import com.neteinstein.smsredirect.domain.model.ScamSignalRecord
import com.neteinstein.smsredirect.domain.repository.ScamSignalShareRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The scam signals shared with Perfsentient live in SharedPreferences rather than Room: a few
 * hundred lines at most (30 days, capped), device-local and opt-in, not worth a schema migration
 * (see the Room trap in CLAUDE.md). Left out of cloud backups and device transfers
 * (data_extraction_rules.xml): it describes this phone only.
 */
class SharedPreferencesScamSignalShareRepository(
    private val prefs: SharedPreferences,
) : ScamSignalShareRepository {
    private val enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, false))
    private val lock = Mutex()

    override fun observeSharingEnabled(): Flow<Boolean> = enabled.asStateFlow()

    override suspend fun isSharingEnabled(): Boolean = enabled.value

    override suspend fun setSharingEnabled(enabled: Boolean) =
        lock.withLock {
            prefs.edit {
                putBoolean(KEY_ENABLED, enabled)
                if (!enabled) {
                    remove(KEY_RECORDS)
                    remove(KEY_COUNTS)
                }
            }
            this.enabled.value = enabled
        }

    override suspend fun record(
        day: Long,
        record: ScamSignalRecord?,
    ) = lock.withLock {
        val counts = ScamSignalCodec.decodeCounts(prefs.getString(KEY_COUNTS, null)).toMutableMap()
        val current = counts[day] ?: ScamCheckCounts.NONE
        counts[day] = ScamCheckCounts(current.assessed + 1, current.suspicious + if (record != null) 1 else 0)
        prefs.edit {
            putString(KEY_COUNTS, ScamSignalCodec.encodeCounts(counts))
            if (record != null) {
                val records = ScamSignalCodec.decodeRecords(prefs.getString(KEY_RECORDS, null)) + record
                putString(KEY_RECORDS, ScamSignalCodec.encodeRecords(records.takeLast(MAX_RECORDS)))
            }
        }
    }

    override suspend fun signalsSince(sinceMs: Long): List<ScamSignalRecord> =
        ScamSignalCodec.decodeRecords(prefs.getString(KEY_RECORDS, null)).filter { it.receivedAtMs > sinceMs }

    override suspend fun counts(day: Long): ScamCheckCounts =
        ScamSignalCodec.decodeCounts(prefs.getString(KEY_COUNTS, null))[day] ?: ScamCheckCounts.NONE

    override suspend fun deleteOlderThan(
        timestampMs: Long,
        day: Long,
    ) = lock.withLock {
        val records = ScamSignalCodec.decodeRecords(prefs.getString(KEY_RECORDS, null))
        val counts = ScamSignalCodec.decodeCounts(prefs.getString(KEY_COUNTS, null))
        prefs.edit {
            putString(KEY_RECORDS, ScamSignalCodec.encodeRecords(records.filter { it.receivedAtMs >= timestampMs }))
            putString(KEY_COUNTS, ScamSignalCodec.encodeCounts(counts.filterKeys { it >= day }))
        }
    }

    companion object {
        const val PREFS_NAME = "scam_signal_sharing"
        private const val KEY_ENABLED = "sharing_enabled"
        private const val KEY_RECORDS = "records"
        private const val KEY_COUNTS = "counts"
        private const val MAX_RECORDS = 500
    }
}
