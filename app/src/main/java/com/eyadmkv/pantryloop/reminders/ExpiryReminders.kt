package com.eyadmkv.pantryloop.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.eyadmkv.pantryloop.MainActivity
import com.eyadmkv.pantryloop.ui.itemLink
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.domain.InventoryEntry
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Per-item expiry reminders.
 *
 * One WorkManager job per lot, named after the lot, firing at 09:00 on the day the
 * item enters the warning window. Scheduling is idempotent: adding or editing an
 * item replaces its job, deleting it cancels the job. Opt-in: nothing is scheduled
 * until the user turns reminders on.
 */
object ExpiryReminders {

    private const val TAG = "expiry-item"
    const val CHANNEL_ID = "expiry_reminders"
    private const val NOTIFICATION_ID_BASE = 5000
    private const val PREFIX = "expiry-item-"

    /** When the reminder for an expiry date should fire, given the warning window. */
    fun fireAt(expiryDate: LocalDate, windowDays: Int, now: LocalDateTime): LocalDateTime {
        val day = expiryDate.minusDays(windowDays.toLong())
        val at = LocalDateTime.of(day, LocalTime.of(9, 0))
        return if (at.isAfter(now)) at else now.plusHours(1).withMinute(0).withSecond(0).withNano(0)
    }

    fun schedule(
        context: Context,
        lotId: String,
        name: String,
        expiryDate: LocalDate?,
        windowDays: Int,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        val expiry = expiryDate ?: run {
            cancel(context, lotId)
            return
        }
        val fireAt = fireAt(expiry, windowDays, now)
        val delay = Duration.between(now, fireAt)
        val data = Data.Builder()
            .putString(ItemReminderWorker.KEY_LOT_ID, lotId)
            .putString(ItemReminderWorker.KEY_NAME, name)
            .putString(ItemReminderWorker.KEY_DATE, expiry.toString())
            .putInt(ItemReminderWorker.KEY_WINDOW, windowDays)
            .build()
        val request = OneTimeWorkRequestBuilder<ItemReminderWorker>()
            .setInitialDelay(delay.toMillis().coerceAtLeast(0L), java.util.concurrent.TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag(TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(PREFIX + lotId, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, lotId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(PREFIX + lotId)
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG)
    }

    /**
     * One job per lot, each with the window that applies to its place rather than
     * the one in settings (DEC-042). A freezer lot is brought up a fortnight out and
     * a fridge lot three days out, from the same pass.
     */
    fun scheduleAll(context: Context, entries: List<InventoryEntry>, windowDays: Int) {
        entries.forEach {
            schedule(context, it.lotId, it.name, it.expiryDate, it.effectiveWindow(windowDays))
        }
    }

    fun notificationId(lotId: String): Int = NOTIFICATION_ID_BASE + (lotId.hashCode() and 0xFFF)
}

/**
 * Posts one notification for one item. Reads nothing from the database: the item's
 * name and date travel with the job, so a deleted item's notification cannot fire
 * with stale content (the job is cancelled on delete).
 */
class ItemReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val name = inputData.getString(KEY_NAME) ?: return Result.success()
        val lotId = inputData.getString(KEY_LOT_ID) ?: return Result.success()
        val date = inputData.getString(KEY_DATE) ?: return Result.success()
        val window = inputData.getInt(KEY_WINDOW, 3)
        notify(context, lotId, name, date, window)
        return Result.success()
    }

    private fun notify(context: Context, lotId: String, name: String, date: String, window: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(
                    ExpiryReminders.CHANNEL_ID,
                    context.getString(R.string.reminders_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
        // The tap opens the item the notification is about, not Home (DEC-046).
        val intent = PendingIntent.getActivity(
            context,
            ExpiryReminders.notificationId(lotId),
            itemIntent(context, lotId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val expired = LocalDate.parse(date).isBefore(LocalDate.now())
        val title = if (expired) {
            context.getString(R.string.reminder_title_expired, name)
        } else {
            context.getString(R.string.reminder_title_soon, name)
        }
        val body = context.getString(R.string.reminder_body, date, window)
        val notification = NotificationCompat.Builder(context, ExpiryReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        manager.notify(ExpiryReminders.notificationId(lotId), notification)
    }

    companion object {
        /**
         * The intent a tap sends: the app, opened on this lot. Built here rather
         * than inline so a test can read the uri off it without posting anything.
         */
        fun itemIntent(context: Context, lotId: String): Intent =
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = android.net.Uri.parse(itemLink(lotId))
            }

        const val KEY_LOT_ID = "lot_id"
        const val KEY_NAME = "name"
        const val KEY_DATE = "date"
        const val KEY_WINDOW = "window"
    }
}
