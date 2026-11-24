package com.neteinstein.smsredirect

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/*
 * Keeps Automate and Schedule running after SMS Toolbox stops being the default SMS app.
 *
 * Redirects, phone actions and scheduled sends do not need the role: they run off SMS_RECEIVED and
 * SmsManager. They do need RECEIVE_SMS / READ_SMS / SEND_SMS, and when those were granted by the
 * role, Android revokes them as soon as the user picks another default SMS app. Everything the
 * user set up would then stop without a word. So when the role is lost, and rules or schedules are
 * still waiting to run, the user is told and offered the SMS permissions on their own (or the role
 * back) from MainActivity.
 */

/** The SMS permissions Automate, Schedule and Backup run on (MainActivity's `toolSmsPermissions`). */
internal val SMS_TOOL_PERMISSIONS =
    arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS)

internal fun hasSmsToolPermissions(context: Context): Boolean =
    SMS_TOOL_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

/**
 * Sent by Android to the previous and the new default SMS app whenever the default changes.
 * Explicitly addressed, so a manifest receiver gets it.
 */
class DefaultSmsAppChangedReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != Telephony.Sms.Intents.ACTION_DEFAULT_SMS_PACKAGE_CHANGED) return
        val isDefault = intent.getBooleanExtra(Telephony.Sms.Intents.EXTRA_IS_DEFAULT_SMS_APP, false)
        Log.i(TAG, "Default SMS app changed — isDefault=$isDefault")
        if (isDefault) SmsToolsAccessNotifications.cancel(context)
        // WorkManager persists the request asynchronously; wait for it before letting Android
        // reclaim the process, or the check (and the user's warning) could be lost.
        val pending = goAsync()
        receiverScope.launch {
            try {
                val workManager = WorkManager.getInstance(context)
                if (isDefault) {
                    workManager.cancelUniqueWork(SmsToolsAccessCheckWorker.UNIQUE_WORK_NAME).await()
                } else {
                    // Checked a little later, from WorkManager: the permissions the role granted
                    // are revoked around this broadcast, and revoking them kills this process.
                    SmsToolsAccessCheckWorker.enqueue(context).await()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not update the SMS access check: ${e.javaClass.simpleName}")
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "DefaultSmsAppChanged"
        val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

/** Warns the user when SMS access is gone while rules or schedules still need it. */
class SmsToolsAccessCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as SmsRedirectApplication).appContainer
        when {
            container.defaultSmsAppChecker.isDefaultSmsApp() -> {
                SmsToolsAccessNotifications.cancel(applicationContext)
            }

            hasSmsToolPermissions(applicationContext) -> {
                Log.i(TAG, "SMS access kept without the role")
            }

            container.hasPendingSmsToolWorkUseCase() -> {
                Log.i(TAG, "SMS access lost with rules or schedules pending — notifying")
                SmsToolsAccessNotifications.show(applicationContext)
            }

            else -> {
                Log.i(TAG, "SMS access lost, nothing pending")
            }
        }
        return Result.success()
    }

    companion object {
        private const val TAG = "SmsToolsAccessCheck"
        const val UNIQUE_WORK_NAME = "sms_tools_access_check"
        private const val DELAY_SECONDS = 10L

        fun enqueue(context: Context): Operation {
            val request =
                OneTimeWorkRequestBuilder<SmsToolsAccessCheckWorker>()
                    .setInitialDelay(DELAY_SECONDS, TimeUnit.SECONDS)
                    .build()
            return WorkManager
                .getInstance(context)
                .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }
}

/** "Your automations and scheduled messages stopped". Silent no-op without POST_NOTIFICATIONS. */
object SmsToolsAccessNotifications {
    private const val CHANNEL_ID = "sms_tools_access"
    private const val NOTIFICATION_ID = 4201
    private const val NOTIFICATION_TAG = "sms_tools_access"

    /** Marks the launch intent so [MainActivity] offers SMS access (or the role) straight away. */
    const val EXTRA_RESTORE_SMS_ACCESS = "com.neteinstein.smsredirect.extra.RESTORE_SMS_ACCESS"

    fun show(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.sms_tools_paused_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.sms_tools_paused_channel_description)
            },
        )
        val launch =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_RESTORE_SMS_ACCESS, true)
            }
        val pendingIntent =
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val text = context.getString(R.string.sms_tools_paused_notification_text)
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_error)
                .setContentTitle(context.getString(R.string.sms_tools_paused_title))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
        manager.notify(NOTIFICATION_TAG, NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(NOTIFICATION_TAG, NOTIFICATION_ID)
    }
}
