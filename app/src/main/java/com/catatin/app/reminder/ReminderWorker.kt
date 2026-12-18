package com.catatin.app.reminder

import android.Manifest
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
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.catatin.app.CatatinApp
import com.catatin.app.MainActivity
import com.catatin.app.R
import com.catatin.app.data.ContactType
import com.catatin.app.util.formatMoney
import com.catatin.app.util.today
import java.util.concurrent.TimeUnit

/**
 * Dijalankan sekali sehari. Memberi notifikasi untuk utang yang jatuh tempo hari ini atau besok:
 * pelanggan yang perlu ditagih dan pemasok yang perlu dibayar.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as CatatinApp
        val settings = app.prefs.current()
        if (!settings.remindersEnabled) return Result.success()

        val now = today()
        val due = app.repository.currentSummaries().filter {
            it.balance > 0 && it.nearestDue != null && it.nearestDue in now..now + 1
        }
        if (due.isEmpty()) return Result.success()

        val collect = due.filter { it.contact.type == ContactType.CUSTOMER }
        val pay = due.filter { it.contact.type == ContactType.SUPPLIER }
        val lines = buildList {
            if (collect.isNotEmpty()) add(
                "Tagih: " + collect.joinToString { "${it.contact.name} ${formatMoney(it.balance, settings.currencySymbol)}" },
            )
            if (pay.isNotEmpty()) add(
                "Bayar: " + pay.joinToString { "${it.contact.name} ${formatMoney(it.balance, settings.currencySymbol)}" },
            )
        }
        notify(applicationContext, "${due.size} catatan jatuh tempo hari ini atau besok", lines.joinToString("\n"))
        return Result.success()
    }

    companion object {
        private const val CHANNEL = "due_reminders"
        private const val WORK = "daily_due_reminder"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun createChannel(context: Context) {
            val ch = NotificationChannel(
                CHANNEL,
                context.getString(R.string.channel_reminder),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }

        private fun notify(context: Context, title: String, text: String) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) return

            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE,
            )
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(1001, n)
        }
    }
}
