package com.neteinstein.smsredirect.domain.usecase

import com.neteinstein.smsredirect.FakeDefaultSmsAppChecker
import com.neteinstein.smsredirect.FakeScamSignalShareRepository
import com.neteinstein.smsredirect.domain.messaging.SpamAssessment
import com.neteinstein.smsredirect.domain.messaging.SpamSignal
import com.neteinstein.smsredirect.domain.model.ScamCheckCounts
import com.neteinstein.smsredirect.domain.model.ScamSignalRecord
import com.neteinstein.smsredirect.domain.partner.ScamSignalsContract
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ScamSignalSharingUseCasesTest {
    private val now =
        LocalDate
            .of(2026, 11, 26)
            .atTime(10, 0)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
    private val today = LocalDate.of(2026, 11, 26).toEpochDay()
    private val utc: () -> ZoneId = { ZoneOffset.UTC }
    private val scam = SpamAssessment(setOf(SpamSignal.SHORTENED_LINK, SpamSignal.DELIVERY_OR_FEE), suspicious = true)

    @Test
    fun `nothing is recorded while sharing is off`() =
        runTest {
            // Given
            val repository = FakeScamSignalShareRepository(enabled = false)

            // When
            RecordScamCheckUseCase(repository, { now }, utc)(scam, "Pay the fee at https://bit.ly/x", threadId = 7)

            // Then
            assertTrue(repository.records.isEmpty())
            assertTrue(repository.counts.isEmpty())
        }

    @Test
    fun `a suspicious message keeps only its time, signals, link flag and thread`() =
        runTest {
            val repository = FakeScamSignalShareRepository(enabled = true)
            val record = RecordScamCheckUseCase(repository, { now }, utc)

            record(scam, "Your parcel is held, pay at https://bit.ly/x", threadId = 7)
            record(SpamAssessment.SAFE, "See you at 8", threadId = 3)
            record(SpamAssessment(setOf(SpamSignal.URGENCY), suspicious = true), "URGENT: your account is suspended", threadId = 0)

            assertEquals(
                listOf(
                    ScamSignalRecord(now, scam.signals, hasLink = true, threadId = 7),
                    ScamSignalRecord(now, setOf(SpamSignal.URGENCY), hasLink = false, threadId = null),
                ),
                repository.records,
            )
            assertEquals(ScamCheckCounts(assessed = 3, suspicious = 2), repository.counts[today])
            assertEquals(now - 30 * 24 * 60 * 60 * 1_000L to today - 30, repository.deletedBefore)
        }

    @Test
    fun `the partner sees status always but signals only while sharing is on`() =
        runTest {
            val repository = FakeScamSignalShareRepository(enabled = false)
            val partner = GetScamSignalsForPartnerUseCase(repository, FakeDefaultSmsAppChecker(isDefault = true), { now }, utc)
            repository.records += ScamSignalRecord(now - 1_000, scam.signals, hasLink = true, threadId = 7)
            repository.counts[today] = ScamCheckCounts(5, 1)

            val off = partner.status()
            assertEquals(ScamSignalsContract.CONTRACT_VERSION, off.contractVersion)
            assertFalse(off.sharingEnabled)
            assertTrue(off.isDefaultSmsApp)
            assertEquals(ScamCheckCounts.NONE, off.today)
            assertTrue(partner.signals(sinceMs = 0).isEmpty())

            repository.enabled.value = true
            assertEquals(ScamCheckCounts(5, 1), partner.status().today)
            assertEquals(1, partner.signals(sinceMs = 0).size)
            assertTrue("only newer than since", partner.signals(sinceMs = now).isEmpty())
        }

    @Test
    fun `turning sharing off deletes what was shared`() =
        runTest {
            val repository = FakeScamSignalShareRepository(enabled = true)
            repository.records += ScamSignalRecord(now, scam.signals, hasLink = true, threadId = 7)

            SetScamSignalSharingUseCase(repository)(false)

            assertFalse(ObserveScamSignalSharingUseCase(repository)().first())
            assertTrue(repository.records.isEmpty())
        }

    @Test
    fun `contract names follow the provider package`() {
        assertEquals("com.neteinstein.smsredirect.scamsignals", ScamSignalsContract.authority(ScamSignalsContract.PROVIDER_PACKAGE))
        assertEquals(
            "com.neteinstein.smsredirect.test.permission.READ_SCAM_SIGNALS",
            ScamSignalsContract.permission(ScamSignalsContract.DEBUG_PROVIDER_PACKAGE),
        )
        assertTrue(ScamSignalsContract.CONNECT_DEEP_LINK.contains(ScamSignalsContract.CONNECT_PATH))
    }
}
