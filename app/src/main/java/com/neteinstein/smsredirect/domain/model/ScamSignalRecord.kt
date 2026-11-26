package com.neteinstein.smsredirect.domain.model

import com.neteinstein.smsredirect.domain.messaging.SpamSignal

/**
 * A suspicious message, as shared with Perfsentient: when it arrived, why it was flagged, whether
 * it had a link, and its conversation. Never its text, sender or links.
 */
data class ScamSignalRecord(
    val receivedAtMs: Long,
    val signals: Set<SpamSignal>,
    val hasLink: Boolean,
    val threadId: Long?,
)

/** How many incoming messages were checked, and flagged, on one day. */
data class ScamCheckCounts(
    val assessed: Int,
    val suspicious: Int,
) {
    companion object {
        val NONE = ScamCheckCounts(0, 0)
    }
}

/** What the partner provider answers. */
data class ScamSignalsStatus(
    val contractVersion: Int,
    val sharingEnabled: Boolean,
    val isDefaultSmsApp: Boolean,
    val today: ScamCheckCounts,
)
