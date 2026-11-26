package com.neteinstein.smsredirect

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.neteinstein.smsredirect.domain.partner.ScamSignalsContract
import com.neteinstein.smsredirect.domain.usecase.GetScamSignalsForPartnerUseCase
import kotlinx.coroutines.runBlocking

/**
 * Read-only scam-warning metadata for Perfsentient (see [ScamSignalsContract]). Guarded by the
 * `READ_SCAM_SIGNALS` permission (signature|knownSigner) in the manifest, and by the user's
 * opt-in: with sharing off, `status` says so and `signals` is empty. The logic is in
 * [GetScamSignalsForPartnerUseCase]; this class only turns it into cursors.
 */
class ScamSignalsProvider : ContentProvider() {
    private lateinit var matcher: UriMatcher

    override fun onCreate(): Boolean {
        // The authority follows the applicationId, so debug (".test") and release builds can coexist.
        val authority = ScamSignalsContract.authority(context?.packageName ?: ScamSignalsContract.PROVIDER_PACKAGE)
        matcher =
            UriMatcher(UriMatcher.NO_MATCH).apply {
                addURI(authority, ScamSignalsContract.PATH_STATUS, STATUS)
                addURI(authority, ScamSignalsContract.PATH_SIGNALS, SIGNALS)
            }
        return true
    }

    private val partner: GetScamSignalsForPartnerUseCase?
        get() = (context?.applicationContext as? SmsRedirectApplication)?.appContainer?.getScamSignalsForPartnerUseCase

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val useCase = partner ?: return null
        // Binder thread: blocking here is the ContentProvider contract.
        return runBlocking {
            when (matcher.match(uri)) {
                STATUS -> {
                    val status = useCase.status()
                    MatrixCursor(ScamSignalsContract.Status.COLUMNS).apply {
                        addRow(
                            arrayOf<Any>(
                                status.contractVersion,
                                if (status.sharingEnabled) 1 else 0,
                                if (status.isDefaultSmsApp) 1 else 0,
                                status.today.assessed,
                                status.today.suspicious,
                            ),
                        )
                    }
                }

                SIGNALS -> {
                    val since = uri.getQueryParameter(ScamSignalsContract.PARAM_SINCE)?.toLongOrNull() ?: 0L
                    MatrixCursor(ScamSignalsContract.Signals.COLUMNS).apply {
                        useCase.signals(since).forEach { record ->
                            addRow(
                                arrayOf<Any?>(
                                    record.receivedAtMs,
                                    record.signals.joinToString(",") { it.name },
                                    if (record.hasLink) 1 else 0,
                                    record.threadId,
                                ),
                            )
                        }
                    }
                }

                else -> {
                    null
                }
            }
        }
    }

    override fun getType(uri: Uri): String? =
        when (matcher.match(uri)) {
            STATUS -> "vnd.android.cursor.item/vnd.${uri.authority}.status"
            SIGNALS -> "vnd.android.cursor.dir/vnd.${uri.authority}.signal"
            else -> null
        }

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri = throw UnsupportedOperationException("Read-only")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("Read-only")

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("Read-only")

    private companion object {
        const val STATUS = 1
        const val SIGNALS = 2
    }
}
