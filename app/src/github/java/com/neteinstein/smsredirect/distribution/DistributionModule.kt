package com.neteinstein.smsredirect.distribution

import android.content.Context
import com.neteinstein.smsredirect.data.update.AppUpdateServices
import com.neteinstein.smsredirect.domain.model.AppFeatures

/**
 * GitHub build: every feature, and Automate, Schedule and Backup ask for their SMS permissions
 * without offering the default SMS role first. No self-update: like the Play build, it contains
 * no update code at all, so it can also be uploaded to Play's internal track for testers.
 */
object DistributionModule {
    val features: AppFeatures = AppFeatures.GITHUB

    @Suppress("UNUSED_PARAMETER")
    fun createAppUpdateServices(context: Context): AppUpdateServices? = null
}
