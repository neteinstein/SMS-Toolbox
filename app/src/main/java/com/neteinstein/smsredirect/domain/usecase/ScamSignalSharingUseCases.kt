package com.neteinstein.smsredirect.domain.usecase

import com.neteinstein.smsredirect.domain.messaging.MessageLinks
import com.neteinstein.smsredirect.domain.messaging.SpamAssessment
import com.neteinstein.smsredirect.domain.model.ScamCheckCounts
import com.neteinstein.smsredirect.domain.model.ScamSignalRecord
import com.neteinstein.smsredirect.domain.model.ScamSignalsStatus
import com.neteinstein.smsredirect.domain.partner.ScamSignalsContract
import com.neteinstein.smsredirect.domain.repository.ScamSignalShareRepository
import com.neteinstein.smsredirect.domain.sms.DefaultSmsAppChecker
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId

private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1_000L
private const val RETENTION_DAYS = 30L

private fun epochDay(
    epochMs: Long,
    zone: ZoneId,
): Long =
    Instant
        .ofEpochMilli(epochMs)
        .atZone(zone)
        .toLocalDate()
        .toEpochDay()

/**
 * Records the outcome of the spam/fraud check of one incoming message for Perfsentient, if the
 * user turned sharing on. Only the time, the signal kinds, whether there was a link and the
 * conversation id are kept, for 30 days; the text is read here only to tell whether it had a link.
 */
class RecordScamCheckUseCase(
    private val repository: ScamSignalShareRepository,
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    suspend operator fun invoke(
        assessment: SpamAssessment,
        text: String,
        threadId: Long?,
    ) {
        if (!repository.isSharingEnabled()) return
        val at = now()
        val record =
            if (assessment.suspicious) {
                ScamSignalRecord(
                    receivedAtMs = at,
                    signals = assessment.signals,
                    hasLink = MessageLinks.find(text).isNotEmpty(),
                    threadId = threadId?.takeIf { it > 0 },
                )
            } else {
                null
            }
        val today = epochDay(at, zone())
        repository.record(today, record)
        repository.deleteOlderThan(at - RETENTION_DAYS * MILLIS_PER_DAY, today - RETENTION_DAYS)
    }
}

class ObserveScamSignalSharingUseCase(
    private val repository: ScamSignalShareRepository,
) {
    operator fun invoke(): Flow<Boolean> = repository.observeSharingEnabled()
}

/** The user's opt-in, from Settings or the consent dialog Perfsentient's "Connect" button opens. */
class SetScamSignalSharingUseCase(
    private val repository: ScamSignalShareRepository,
) {
    suspend operator fun invoke(enabled: Boolean) = repository.setSharingEnabled(enabled)
}

/** What the partner provider returns. With sharing off there are no signals and no counts. */
class GetScamSignalsForPartnerUseCase(
    private val repository: ScamSignalShareRepository,
    private val defaultSmsAppChecker: DefaultSmsAppChecker,
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    suspend fun status(): ScamSignalsStatus {
        val enabled = repository.isSharingEnabled()
        return ScamSignalsStatus(
            contractVersion = ScamSignalsContract.CONTRACT_VERSION,
            sharingEnabled = enabled,
            isDefaultSmsApp = runCatching { defaultSmsAppChecker.isDefaultSmsApp() }.getOrDefault(false),
            today =
                if (enabled) {
                    repository.counts(epochDay(now(), zone()))
                } else {
                    ScamCheckCounts.NONE
                },
        )
    }

    suspend fun signals(sinceMs: Long): List<ScamSignalRecord> =
        if (repository.isSharingEnabled()) {
            repository.signalsSince(sinceMs).sortedBy { it.receivedAtMs }
        } else {
            emptyList()
        }
}
