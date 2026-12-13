package com.texmerch.os.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.texmerch.os.MainActivity
import com.texmerch.os.R
import com.texmerch.os.data.AppDatabase
import com.texmerch.os.domain.Summaries
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** One digest a day. WorkManager may deliver it somewhat after the chosen hour. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= 33
        ) return Result.success()

        val today = LocalDate.now().toEpochDay()
        val records = AppDatabase.get(context).records().all().map { it.toRecord() }
        val due = Summaries.deadlines(records, today, 2)
        if (due.isEmpty()) return Result.success()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("deadlines", "Deadlines", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val lines = due.take(6).joinToString("\n") { "${Summaries.relative(it.due, today)}: ${it.title}" }
        manager.notify(
            1,
            NotificationCompat.Builder(context, "deadlines")
                .setSmallIcon(R.drawable.ic_calendar)
                .setContentTitle("${due.size} deadline(s) need attention")
                .setContentText(lines.substringBefore('\n'))
                .setStyle(NotificationCompat.BigTextStyle().bigText(lines))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
        return Result.success()
    }
}

object Reminders {
    fun schedule(context: Context, enabled: Boolean, hour: Int) {
        val work = WorkManager.getInstance(context)
        if (!enabled) {
            work.cancelUniqueWork("deadlines")
            return
        }
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(hour, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        work.enqueueUniquePeriodicWork("deadlines", ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }
}
