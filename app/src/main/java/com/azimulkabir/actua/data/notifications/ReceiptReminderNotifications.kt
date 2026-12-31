package com.azimulkabir.actua.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.azimulkabir.actua.MainActivity
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.budget.ActualBudgetDatabase
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.preferences.BudgetDisplayFormats
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.withAppLanguage
import com.azimulkabir.actua.data.receipts.ReceiptDateStore
import com.azimulkabir.actua.data.receipts.ReceiptDates
import com.azimulkabir.actua.ui.components.DateDisplay
import com.azimulkabir.actua.ui.components.formatDate
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** Which date of a receipt a reminder is about, and how many days before it the reminder comes. */
enum class ReceiptDateKind(val leadDays: Long) {
    RETURN(3),
    WARRANTY(21),
    ;

    fun of(dates: ReceiptDates?): LocalDate? = when (this) {
        RETURN -> dates?.returnBy
        WARRANTY -> dates?.warrantyUntil
    }
}

data class ReceiptReminder(
    val budgetId: String,
    val transactionId: String,
    val kind: ReceiptDateKind,
    val date: LocalDate,
    val triggerAt: ZonedDateTime,
) {
    /** Names one date of one receipt, so it is reminded about once and a changed date starts over. */
    val key: String get() = key(budgetId, transactionId, kind, date)

    companion object {
        /** Budget and transaction ids never contain a slash. */
        fun key(budgetId: String, transactionId: String, kind: ReceiptDateKind, date: LocalDate) =
            "$budgetId/$transactionId/${kind.name}/$date"
    }
}

/** Launch contract for tapping a reminder: open the receipt's transaction, in its own budget. */
object ReceiptReminderLaunch {
    const val ACTION = "com.azimulkabir.actua.action.OPEN_RECEIPT"
    const val EXTRA_TARGET = "receipt"

    fun target(budgetId: String, transactionId: String) = "$budgetId/$transactionId"

    /** The budget and transaction ids of [target], or null when it isn't one. */
    fun parse(target: String?): Pair<String, String>? {
        val parts = target?.split('/') ?: return null
        return if (parts.size == 2 && parts.none(String::isEmpty)) parts[0] to parts[1] else null
    }
}

object ReceiptReminderPlanner {
    private const val REMINDER_HOUR = 9

    /**
     * One reminder for each coming date that isn't in [reminded] yet: at 9:00 on the lead day, or at the next
     * 9:00 when that has passed, as long as it is still on or before the date.
     */
    fun plan(
        receipts: Map<String, Map<String, ReceiptDates>>,
        reminded: Set<String>,
        now: ZonedDateTime,
    ): List<ReceiptReminder> = receipts.flatMap { (budgetId, dates) ->
        dates.flatMap { (transactionId, receipt) ->
            ReceiptDateKind.entries.mapNotNull { kind ->
                val date = kind.of(receipt) ?: return@mapNotNull null
                val nextMorning = at(now.toLocalDate(), now).let { if (it.isAfter(now)) it else at(now.toLocalDate().plusDays(1), now) }
                val trigger = maxOf(at(date.minusDays(kind.leadDays), now), nextMorning)
                ReceiptReminder(budgetId, transactionId, kind, date, trigger)
                    .takeIf { trigger.toLocalDate() <= date && it.key !in reminded }
            }
        }
    }

    /** Keys of every date there is, to tell which earlier reminders no longer have one. */
    fun keys(receipts: Map<String, Map<String, ReceiptDates>>): Set<String> = buildSet {
        receipts.forEach { (budgetId, dates) ->
            dates.forEach { (transactionId, receipt) ->
                ReceiptDateKind.entries.forEach { kind ->
                    kind.of(receipt)?.let { add(ReceiptReminder.key(budgetId, transactionId, kind, it)) }
                }
            }
        }
    }

    private fun at(day: LocalDate, now: ZonedDateTime) = day.atTime(REMINDER_HOUR, 0).atZone(now.zone)
}

/** What was planned and sent, on this device only. */
internal class ReceiptReminderStore(context: Context) {
    private val values = context.applicationContext.getSharedPreferences("receipt_reminders", Context.MODE_PRIVATE)

    var planned: Set<String>
        get() = values.getStringSet("planned", null).orEmpty().toSet()
        set(value) = values.edit { putStringSet("planned", value) }

    var reminded: Set<String>
        get() = values.getStringSet("reminded", null).orEmpty().toSet()
        set(value) = values.edit { putStringSet("reminded", value) }
}

/** Reminds before a kept receipt's return window or warranty ends (#2472). */
object ReceiptReminderScheduler {
    fun notificationsOn(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Replans the reminders of every budget on this device. Called off the main thread after a date changes and
     * after syncs and edits. WorkManager keeps planned work across restarts and app updates.
     */
    @Synchronized
    fun refresh(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
        val app = context.applicationContext
        val dates = ReceiptDateStore(app)
        val store = ReceiptReminderStore(app)
        val receipts = dates.budgetIds().associateWith(dates::all)
        if (receipts.isEmpty() && store.planned.isEmpty() && store.reminded.isEmpty()) return

        val gone = store.reminded - ReceiptReminderPlanner.keys(receipts)
        gone.forEach { NotificationManagerCompat.from(app).cancel(notificationId(it)) }
        if (gone.isNotEmpty()) store.reminded -= gone

        val manager = WorkManager.getInstance(app)
        val reminders = ReceiptReminderPlanner.plan(receipts, store.reminded, now)
        val planned = reminders.mapTo(mutableSetOf()) { it.key }
        (store.planned - planned).forEach { manager.cancelUniqueWork(workName(it)) }
        reminders.forEach { reminder ->
            val request = OneTimeWorkRequestBuilder<ReceiptReminderWorker>()
                .setInitialDelay(maxOf(0, Duration.between(now, reminder.triggerAt).toMillis()), TimeUnit.MILLISECONDS)
                .setInputData(
                    Data.Builder()
                        .putString(ReceiptReminderWorker.BUDGET_ID, reminder.budgetId)
                        .putString(ReceiptReminderWorker.TRANSACTION_ID, reminder.transactionId)
                        .putString(ReceiptReminderWorker.KIND, reminder.kind.name)
                        .putString(ReceiptReminderWorker.DATE, reminder.date.toString())
                        .build(),
                )
                .build()
            manager.enqueueUniqueWork(workName(reminder.key), ExistingWorkPolicy.KEEP, request)
        }
        store.planned = planned
    }

    @Synchronized
    internal fun markReminded(context: Context, key: String) {
        val store = ReceiptReminderStore(context)
        store.reminded += key
    }

    internal fun notificationId(key: String) = "receipt-reminder:$key".hashCode()

    private fun workName(key: String) = "actua-receipt-reminder-$key"
}

class ReceiptReminderWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val budgetId = inputData.getString(BUDGET_ID) ?: return Result.failure()
        val transactionId = inputData.getString(TRANSACTION_ID) ?: return Result.failure()
        val kind = ReceiptDateKind.entries.firstOrNull { it.name == inputData.getString(KIND) } ?: return Result.failure()
        // The date may have been changed or removed, with or without its photo, since this was planned.
        val date = kind.of(ReceiptDateStore(applicationContext).dates(budgetId, transactionId))
        if (date == null || date.toString() != inputData.getString(DATE) || date < LocalDate.now()) return Result.success()
        val key = ReceiptReminder.key(budgetId, transactionId, kind, date)
        if (key in ReceiptReminderStore(applicationContext).reminded) return Result.success()

        var formats = BudgetDisplayFormats()
        // The budget may not be the open one, so its file is read directly.
        val transaction = runCatching {
            ActualBudgetDatabase.open(BudgetFileManager(applicationContext).databaseFile(budgetId), readOnly = true).use { database ->
                formats = BudgetDisplayFormats.from(database.fetchPreferences(BudgetDisplayFormats.KEYS))
                database.fetchTransaction(transactionId)
            }
        }.getOrNull()
        if (transaction == null || transaction.tombstone) return Result.success()
        if (post(applicationContext.withAppLanguage(), budgetId, transactionId, transaction.payeeName, kind, date, formats, key)) {
            ReceiptReminderScheduler.markReminded(applicationContext, key)
        }
        return Result.success()
    }

    /** False when notifications aren't permitted. The notification never names an amount. */
    private fun post(
        context: Context, budgetId: String, transactionId: String, payee: String?, kind: ReceiptDateKind, date: LocalDate,
        formats: BudgetDisplayFormats, key: String,
    ): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED) return false
        val channelName = context.getString(R.string.receipt_dates_channel)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, channelName, NotificationManager.IMPORTANCE_DEFAULT),
        )
        val title = context.getString(
            when (kind) {
                ReceiptDateKind.RETURN -> R.string.receipt_dates_return_by
                ReceiptDateKind.WARRANTY -> R.string.receipt_dates_warranty_until
            },
            dateText(context, date, formats),
        )
        val open = Intent(context, MainActivity::class.java).setAction(ReceiptReminderLaunch.ACTION)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(ReceiptReminderLaunch.EXTRA_TARGET, ReceiptReminderLaunch.target(budgetId, transactionId))
        val id = ReceiptReminderScheduler.notificationId(key)
        // A lock screen that hides sensitive content shows no payee or date.
        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_actua)
            .setContentTitle(channelName)
            .build()
        NotificationManagerCompat.from(context).notify(
            id,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_actua)
                .setLargeIcon(context.notificationLargeIcon())
                .setContentTitle(title)
                .setContentText(payee?.takeIf(String::isNotBlank) ?: context.getString(R.string.receipt_dates_open_receipt))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(PendingIntent.getActivity(
                    context, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ))
                .setAutoCancel(true)
                .build(),
        )
        return true
    }

    /** [date] in the receipt's own budget's format. The format on screen may be another budget's, so it is put back. */
    private fun dateText(context: Context, date: LocalDate, formats: BudgetDisplayFormats): String {
        val shown = DateDisplay.format
        return try {
            DateDisplay.format = DisplayPreferences(context).resolve(formats).dateFormat
            formatDate(date)
        } finally {
            DateDisplay.format = shown
        }
    }

    companion object {
        const val BUDGET_ID = "budgetId"
        const val TRANSACTION_ID = "transactionId"
        const val KIND = "kind"
        const val DATE = "date"
        private const val CHANNEL_ID = "receipt-dates"
    }
}
