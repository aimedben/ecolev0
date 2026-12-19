package com.example.absence

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.absence.AbsenceStatus
import com.example.data.local.entity.absence.SmsEventType
import com.example.data.local.entity.absence.SmsNotificationEntity
import com.example.data.local.entity.absence.SmsStatus
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

sealed interface SmsSendResult {
    data object Sent : SmsSendResult
    data class Failed(val reason: String) : SmsSendResult
    data class Cancelled(val reason: String) : SmsSendResult
}

/**
 * Real Android SMS dispatcher backed by SmsManager.
 * NEVER fakes or simulates SMS success: verifies runtime SEND_SMS permission,
 * telephony/SIM readiness, live DB student status before sending, and actual OS sent callback.
 */
class SmsDispatchManager(private val context: Context) {

    fun hasSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
            PackageManager.PERMISSION_GRANTED

    fun isTelephonyReady(): Pair<Boolean, String?> {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return false to "Téléphonie indisponible sur cet appareil."
        return when (tm.simState) {
            TelephonyManager.SIM_STATE_READY -> true to null
            TelephonyManager.SIM_STATE_ABSENT -> false to "Aucune carte SIM détectée."
            TelephonyManager.SIM_STATE_PIN_REQUIRED,
            TelephonyManager.SIM_STATE_PUK_REQUIRED,
            TelephonyManager.SIM_STATE_NETWORK_LOCKED -> false to "Carte SIM verrouillée."
            TelephonyManager.SIM_STATE_UNKNOWN -> {
                // Emulators/tablets may report UNKNOWN; allow SmsManager to return real OS error
                true to null
            }
            else -> false to "Carte SIM non prête (état ${tm.simState})."
        }
    }

    suspend fun dispatchOneWithVerification(
        db: AppDatabase,
        sms: SmsNotificationEntity
    ): SmsSendResult {
        val absenceDao = db.absenceDao()
        val schoolDao = db.schoolDao()

        // 1. Live re-check of student phone & existence
        val student = schoolDao.getStudentById(sms.studentId)
        val effectivePhone = student?.normalizedParentPhone?.takeIf { it.isNotBlank() }
            ?: StudentEntity.normalizePhoneNumber(sms.parentPhone)
        if (!StudentEntity.isValidParentPhone(effectivePhone)) {
            val err = "Numéro de parent manquant ou invalide."
            absenceDao.updateSmsDeliveryState(sms.id, SmsStatus.FAILED, err, null, sms.attempts + 1)
            return SmsSendResult.Failed(err)
        }

        // 2. Anti-error live status re-verification: cancel if student is now PRESENT or JUSTIFIED!
        val sessionIds = sms.sessionIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
        if (sms.eventType != SmsEventType.LATE && sessionIds.isNotEmpty()) {
            val recordsToday = absenceDao.getRecordsForStudentOnDate(sms.studentId, sms.dateKey)
            val relevant = recordsToday.filter { it.sessionId in sessionIds }
            val stillAbsent = relevant.any { it.status == AbsenceStatus.ABSENT }
            if (relevant.isNotEmpty() && !stillAbsent) {
                val reason = "Annulé automatiquement : l'élève n'est plus absent (statut mis à jour)."
                absenceDao.updateSmsDeliveryState(sms.id, SmsStatus.CANCELLED, reason, null, sms.attempts)
                return SmsSendResult.Cancelled(reason)
            }
        }

        // 3. Check real Android runtime permission
        if (!hasSmsPermission()) {
            val err = "Permission SEND_SMS non accordée."
            absenceDao.updateSmsDeliveryState(sms.id, SmsStatus.FAILED, err, null, sms.attempts + 1)
            return SmsSendResult.Failed(err)
        }

        // 4. Check real SIM/telephony state
        val (simOk, simErr) = isTelephonyReady()
        if (!simOk) {
            val err = simErr ?: "Réseau mobile/SIM indisponible."
            absenceDao.updateSmsDeliveryState(sms.id, SmsStatus.FAILED, err, null, sms.attempts + 1)
            return SmsSendResult.Failed(err)
        }

        // 5. Real SmsManager send with sentIntent callback
        val sendOutcome = sendRawSms(effectivePhone, sms.messageBody, sms.id)
        return when (sendOutcome) {
            is SmsSendResult.Sent -> {
                absenceDao.updateSmsDeliveryState(
                    id = sms.id,
                    status = SmsStatus.SENT,
                    errorMessage = "",
                    sentAtMillis = System.currentTimeMillis(),
                    attempts = sms.attempts + 1
                )
                SmsSendResult.Sent
            }
            is SmsSendResult.Failed -> {
                absenceDao.updateSmsDeliveryState(
                    id = sms.id,
                    status = SmsStatus.FAILED,
                    errorMessage = sendOutcome.reason,
                    sentAtMillis = null,
                    attempts = sms.attempts + 1
                )
                sendOutcome
            }
            is SmsSendResult.Cancelled -> sendOutcome
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun sendRawSms(
        phoneNumber: String,
        message: String,
        smsEntityId: Int
    ): SmsSendResult {
        val smsManager = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            }
        } catch (t: Throwable) {
            return SmsSendResult.Failed("Service SMS indisponible : ${t.message ?: "erreur"}")
        } ?: return SmsSendResult.Failed("Service SMS introuvable sur cet appareil.")

        val parts = try {
            smsManager.divideMessage(message)
        } catch (t: Throwable) {
            return SmsSendResult.Failed("Impossible de découper le message : ${t.message}")
        }

        val action = "${context.packageName}.ACTION_SMS_SENT_$smsEntityId"
        val sentPendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val result = withTimeoutOrNull(18_000L) {
            suspendCancellableCoroutine<SmsSendResult> { cont ->
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        runCatching { context.unregisterReceiver(this) }
                        if (!cont.isActive) return
                        when (resultCode) {
                            Activity.RESULT_OK -> cont.resume(SmsSendResult.Sent)
                            SmsManager.RESULT_ERROR_NO_SERVICE -> cont.resume(SmsSendResult.Failed("Aucun service réseau mobile."))
                            SmsManager.RESULT_ERROR_RADIO_OFF -> cont.resume(SmsSendResult.Failed("Radio mobile désactivée (mode avion)."))
                            SmsManager.RESULT_ERROR_NULL_PDU -> cont.resume(SmsSendResult.Failed("Erreur PDU SMS."))
                            SmsManager.RESULT_ERROR_LIMIT_EXCEEDED -> cont.resume(SmsSendResult.Failed("Limite d'envoi SMS dépassée."))
                            else -> cont.resume(SmsSendResult.Failed("Échec d'envoi SMS (code OS $resultCode)."))
                        }
                    }
                }

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        context.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_NOT_EXPORTED)
                    } else {
                        ContextCompat.registerReceiver(
                            context,
                            receiver,
                            IntentFilter(action),
                            ContextCompat.RECEIVER_NOT_EXPORTED
                        )
                    }
                    cont.invokeOnCancellation { runCatching { context.unregisterReceiver(receiver) } }

                    val sentIntent = PendingIntent.getBroadcast(
                        context,
                        smsEntityId,
                        Intent(action).setPackage(context.packageName),
                        sentPendingFlags
                    )
                    if (parts.size > 1) {
                        val sentIntents = ArrayList<PendingIntent>(parts.size)
                        repeat(parts.size) { idx ->
                            sentIntents.add(if (idx == parts.lastIndex) sentIntent else sentIntent)
                        }
                        smsManager.sendMultipartTextMessage(phoneNumber, null, parts, sentIntents, null)
                    } else {
                        smsManager.sendTextMessage(phoneNumber, null, message, sentIntent, null)
                    }
                } catch (se: SecurityException) {
                    runCatching { context.unregisterReceiver(receiver) }
                    if (cont.isActive) cont.resume(SmsSendResult.Failed("Permission SMS refusée : ${se.message}"))
                } catch (t: Throwable) {
                    runCatching { context.unregisterReceiver(receiver) }
                    if (cont.isActive) cont.resume(SmsSendResult.Failed("Erreur d'envoi SMS : ${t.message ?: t.javaClass.simpleName}"))
                }
            }
        }
        return result ?: SmsSendResult.Failed("Délai d'attente opérateur dépassé (aucune confirmation d'envoi).")
    }

    fun scheduleDelayedDispatch(delayMinutes: Int, uniqueWorkKey: String) {
        val safeDelay = delayMinutes.coerceAtLeast(1).toLong()
        val request = OneTimeWorkRequestBuilder<SmsDispatchWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MINUTES)
            .setInputData(Data.Builder().putString(SmsDispatchWorker.KEY_MODE, "DUE_ONLY").build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkKey,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

class SmsDispatchWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.absenceDao()
        val dispatcher = SmsDispatchManager(applicationContext)
        val due = dao.getScheduledDueSms(System.currentTimeMillis())
        for (sms in due) {
            dispatcher.dispatchOneWithVerification(db, sms)
        }
        return Result.success()
    }

    companion object {
        const val KEY_MODE = "sms_worker_mode"
    }
}
