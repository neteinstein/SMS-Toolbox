package com.neteinstein.smsredirect.data.repository

import com.neteinstein.smsredirect.domain.messaging.SpamSignal
import com.neteinstein.smsredirect.domain.model.ScamCheckCounts
import com.neteinstein.smsredirect.domain.model.ScamSignalRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScamSignalCodecTest {
    @Test
    fun `records survive a round trip`() {
        val records =
            listOf(
                ScamSignalRecord(1_000, setOf(SpamSignal.SHORTENED_LINK, SpamSignal.DELIVERY_OR_FEE), hasLink = true, threadId = 7),
                ScamSignalRecord(2_000, emptySet(), hasLink = false, threadId = null),
            )

        assertEquals(records, ScamSignalCodec.decodeRecords(ScamSignalCodec.encodeRecords(records)))
    }

    @Test
    fun `unknown signals and broken lines are skipped`() {
        val decoded = ScamSignalCodec.decodeRecords("1000|URGENCY,FROM_THE_FUTURE|1|5\ngarbage\n|||\n2000|URGENCY|0|")

        assertEquals(
            listOf(
                ScamSignalRecord(1_000, setOf(SpamSignal.URGENCY), hasLink = true, threadId = 5),
                ScamSignalRecord(2_000, setOf(SpamSignal.URGENCY), hasLink = false, threadId = null),
            ),
            decoded,
        )
        assertTrue(ScamSignalCodec.decodeRecords(null).isEmpty())
    }

    @Test
    fun `daily counts survive a round trip and tolerate junk`() {
        val counts = mapOf(20_000L to ScamCheckCounts(12, 2), 20_001L to ScamCheckCounts(3, 0))

        assertEquals(counts, ScamSignalCodec.decodeCounts(ScamSignalCodec.encodeCounts(counts) + "\nnot:a:count"))
        assertTrue(ScamSignalCodec.decodeCounts("").isEmpty())
    }
}
