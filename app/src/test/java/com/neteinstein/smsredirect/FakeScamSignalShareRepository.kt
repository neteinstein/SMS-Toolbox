package com.neteinstein.smsredirect

import com.neteinstein.smsredirect.domain.model.ScamCheckCounts
import com.neteinstein.smsredirect.domain.model.ScamSignalRecord
import com.neteinstein.smsredirect.domain.repository.ScamSignalShareRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeScamSignalShareRepository(
    enabled: Boolean = false,
) : ScamSignalShareRepository {
    val enabled = MutableStateFlow(enabled)
    val records = mutableListOf<ScamSignalRecord>()
    val counts = mutableMapOf<Long, ScamCheckCounts>()
    var deletedBefore: Pair<Long, Long>? = null

    override fun observeSharingEnabled(): Flow<Boolean> = enabled

    override suspend fun isSharingEnabled(): Boolean = enabled.value

    override suspend fun setSharingEnabled(enabled: Boolean) {
        this.enabled.value = enabled
        if (!enabled) {
            records.clear()
            counts.clear()
        }
    }

    override suspend fun record(
        day: Long,
        record: ScamSignalRecord?,
    ) {
        val current = counts[day] ?: ScamCheckCounts.NONE
        counts[day] = ScamCheckCounts(current.assessed + 1, current.suspicious + if (record != null) 1 else 0)
        record?.let(records::add)
    }

    override suspend fun signalsSince(sinceMs: Long): List<ScamSignalRecord> = records.filter { it.receivedAtMs > sinceMs }

    override suspend fun counts(day: Long): ScamCheckCounts = counts[day] ?: ScamCheckCounts.NONE

    override suspend fun deleteOlderThan(
        timestampMs: Long,
        day: Long,
    ) {
        deletedBefore = timestampMs to day
        records.removeAll { it.receivedAtMs < timestampMs }
        counts.keys.removeAll { it < day }
    }
}
