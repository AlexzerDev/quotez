package com.example.quotesoffline.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.quotesoffline.MainActivity
import com.example.quotesoffline.R
import com.example.quotesoffline.data.QuoteEntity
import com.example.quotesoffline.data.QuotesDatabase
import com.example.quotesoffline.data.ReminderSettings
import java.util.concurrent.TimeUnit
import kotlin.random.Random

private const val CHANNEL_ID = "random_quotes"
private const val NOTIFICATION_ID = 1001
private const val WORK_NAME = "random_quote_reminder"

/** Runs on each interval: picks a random quote by index and posts it. */
class QuoteWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!canPostNotifications(applicationContext)) return Result.success()

        val dao = QuotesDatabase.get(applicationContext).quoteDao()
        val count = dao.count()
        if (count == 0) return Result.success()

        val quote = dao.getAt(Random.nextInt(count)) ?: return Result.success()
        showQuoteNotification(applicationContext, quote)
        return Result.success()
    }
}

fun canPostNotifications(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
fun showQuoteNotification(context: Context, quote: QuoteEntity) {
    ensureChannel(context)

    val openApp = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        ),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    val attribution = listOf(quote.author, quote.source)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_quote)
        .setContentTitle(attribution.ifBlank { "Quote" })
        .setContentText(quote.text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(quote.text))
        .setContentIntent(openApp)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
}

private fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(NotificationManager::class.java)
    if (manager.getNotificationChannel(CHANNEL_ID) != null) return
    manager.createNotificationChannel(
        NotificationChannel(CHANNEL_ID, "Random quotes", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = "A random quote from your collection" }
    )
}

/** Schedules or cancels the recurring notification with WorkManager. */
object QuoteScheduler {
    fun reschedule(context: Context, settings: ReminderSettings) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        // WorkManager's minimum period is 15 minutes, which matches the shortest option.
        val request = PeriodicWorkRequestBuilder<QuoteWorker>(
            settings.interval.minutes,
            TimeUnit.MINUTES,
        ).build()
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun sendNow(context: Context) {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<QuoteWorker>().build())
    }
}
