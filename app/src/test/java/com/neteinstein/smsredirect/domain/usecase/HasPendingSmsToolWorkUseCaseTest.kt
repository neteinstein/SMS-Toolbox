package com.neteinstein.smsredirect.domain.usecase

import com.neteinstein.smsredirect.FakeRuleRepository
import com.neteinstein.smsredirect.FakeScheduledSmsRepository
import com.neteinstein.smsredirect.domain.model.AppFeatures
import com.neteinstein.smsredirect.domain.model.RepeatType
import com.neteinstein.smsredirect.domain.model.Rule
import com.neteinstein.smsredirect.domain.model.ScheduledSms
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HasPendingSmsToolWorkUseCaseTest {
    private val now = 1_700_000_000_000L
    private val validRule = Rule(id = 1, name = "Bank", phoneNumber = "+351912345678", targetNumber = "+351911111111")
    private val futureSchedule = ScheduledSms(id = 1, contactNumber = "+351912345678", message = "Hi", dateEpochMs = now + 60_000)
    private val pastOneOff = futureSchedule.copy(dateEpochMs = now - 60_000)

    private fun useCase(
        rules: List<Rule> = emptyList(),
        schedules: List<ScheduledSms> = emptyList(),
        features: AppFeatures = AppFeatures.PLAY,
    ) = HasPendingSmsToolWorkUseCase(features, FakeRuleRepository(rules), FakeScheduledSmsRepository(schedules)) { now }

    @Test
    fun `nothing set up means nothing pending`() =
        runTest {
            assertFalse(useCase()())
        }

    @Test
    fun `a valid rule is pending work`() =
        runTest {
            assertTrue(useCase(rules = listOf(validRule))())
        }

    @Test
    fun `an invalid rule is not pending work`() =
        runTest {
            assertFalse(useCase(rules = listOf(validRule.copy(targetNumber = "")))())
        }

    @Test
    fun `a future schedule is pending work`() =
        runTest {
            assertTrue(useCase(schedules = listOf(futureSchedule))())
        }

    @Test
    fun `a one-off schedule already sent is not pending work`() =
        runTest {
            assertFalse(useCase(schedules = listOf(pastOneOff))())
        }

    @Test
    fun `a repeating schedule that started in the past is pending work`() =
        runTest {
            assertTrue(useCase(schedules = listOf(pastOneOff.copy(repeatType = RepeatType.DAILY)))())
        }

    @Test
    fun `features not in the build are ignored`() =
        runTest {
            val none = AppFeatures.PLAY.copy(forwarding = false, scheduling = false)
            assertFalse(useCase(rules = listOf(validRule), schedules = listOf(futureSchedule), features = none)())
        }
}
