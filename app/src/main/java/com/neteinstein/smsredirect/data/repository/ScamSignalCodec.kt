package com.neteinstein.smsredirect.data.repository

import com.neteinstein.smsredirect.domain.messaging.SpamSignal
import com.neteinstein.smsredirect.domain.model.ScamCheckCounts
import com.neteinstein.smsredirect.domain.model.ScamSignalRecord

/**
 * Plain-text storage format for the shared scam signals: one record per line,
 * `receivedAtMs|SIGNAL,SIGNAL|hasLink(0/1)|threadId`, and counts as `day:assessed:suspicious`.
 * Lines that do not parse (a future format, a torn write) are skipped, never fatal.
 */
internal object ScamSignalCodec {
    fun encodeRecords(records: List<ScamSignalRecord>): String =
        records.joinToString("\n") { record ->
            listOf(
                record.receivedAtMs.toString(),
                record.signals.joinToString(",") { it.name },
                if (record.hasLink) "1" else "0",
                record.threadId?.toString().orEmpty(),
            ).joinToString("|")
        }

    fun decodeRecords(text: String?): List<ScamSignalRecord> =
        text
            .orEmpty()
            .lineSequence()
            .mapNotNull(::decodeRecord)
            .toList()

    private fun decodeRecord(line: String): ScamSignalRecord? {
        val parts = line.split('|')
        if (parts.size != RECORD_FIELDS) return null
        val receivedAt = parts[0].toLongOrNull() ?: return null
        val signals =
            parts[1]
                .split(',')
                .mapNotNull { name -> SpamSignal.entries.firstOrNull { it.name == name } }
                .toSet()
        return ScamSignalRecord(receivedAt, signals, hasLink = parts[2] == "1", threadId = parts[3].toLongOrNull())
    }

    fun encodeCounts(counts: Map<Long, ScamCheckCounts>): String =
        counts.entries.joinToString("\n") { (day, value) -> "$day:${value.assessed}:${value.suspicious}" }

    fun decodeCounts(text: String?): Map<Long, ScamCheckCounts> =
        text
            .orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split(':')
                val day = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val assessed = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                val suspicious = parts.getOrNull(2)?.toIntOrNull() ?: return@mapNotNull null
                day to ScamCheckCounts(assessed, suspicious)
            }.toMap()

    private const val RECORD_FIELDS = 4
}
