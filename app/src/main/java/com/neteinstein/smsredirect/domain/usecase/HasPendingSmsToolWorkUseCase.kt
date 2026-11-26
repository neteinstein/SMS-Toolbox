package com.neteinstein.smsredirect.domain.usecase

import com.neteinstein.smsredirect.domain.model.AppFeatures
import com.neteinstein.smsredirect.domain.repository.RuleRepository
import com.neteinstein.smsredirect.domain.repository.ScheduledSmsRepository
import com.neteinstein.smsredirect.domain.scheduling.RecurrenceCalculator

/**
 * Whether the user has automations or scheduled messages that still need SMS access to run: at
 * least one valid rule, or one schedule with a send still to come. Used to warn the user when the
 * app stops being the default SMS app and Android takes back the SMS permissions the role granted.
 */
class HasPendingSmsToolWorkUseCase(
    private val features: AppFeatures,
    private val ruleRepository: RuleRepository,
    private val scheduledSmsRepository: ScheduledSmsRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(): Boolean {
        if (features.forwarding && ruleRepository.getRulesSnapshot().any { it.isValid() }) return true
        if (!features.scheduling) return false
        val currentTime = now()
        return scheduledSmsRepository.getScheduledSmsSnapshot().any {
            RecurrenceCalculator.upcomingSend(it, currentTime) != null
        }
    }
}
