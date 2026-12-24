package ua.kpi.practical_18.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import ua.kpi.practical_18.MainActivity
import ua.kpi.practical_18.R

/** Інтерфейс показу сповіщень (Android-реалізація і заглушка для тестів). */
interface Notifier {
    fun hasPermission(): Boolean
    fun show(n: AppNotification)
    fun schedule(n: AppNotification, delayMs: Long)
    fun cancel(id: Int)
}

/** Тестова реалізація: лише оновлює сховище. */
class FakeNotifier : Notifier {
    override fun hasPermission() = true
    override fun show(n: AppNotification) = NotificationStore.upsert(n.copy(status = NotifStatus.SHOWN))
    override fun schedule(n: AppNotification, delayMs: Long) = NotificationStore.upsert(n.copy(status = NotifStatus.SCHEDULED))
    override fun cancel(id: Int) = Unit
}

/**
 * Реалізація на NotificationManager + WorkManager.
 * Канали створюються один раз (Android 8+); заплановані сповіщення передаються
 * у WorkManager, який покаже їх навіть після закриття застосунку.
 */
class AndroidNotifier(private val context: Context) : Notifier {
    companion object {
        const val ACTION_CONFIRM = "ua.kpi.practical_18.CONFIRM"
        const val ACTION_SNOOZE = "ua.kpi.practical_18.SNOOZE"
        const val EXTRA_ID = "id"
        const val EXTRA_OPEN_ID = "open_id"

        fun createChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(NotificationManager::class.java)
            Category.entries.forEach { c ->
                val importance = if (c.important) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
                nm.createNotificationChannel(NotificationChannel(c.channelId, c.title, importance).apply { description = c.description })
            }
        }

        /** Побудова і показ сповіщення (використовується також з Worker і Receiver). */
        fun post(context: Context, n: AppNotification) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            // Натискання на сповіщення відкриває застосунок і позначає його переглянутим
            val open = PendingIntent.getActivity(context, n.id,
                Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_ID, n.id).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val builder = NotificationCompat.Builder(context, n.category.channelId)
                .setSmallIcon(R.drawable.ic_stat_wind)
                .setContentTitle(n.title)
                .setContentText(n.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(n.text))
                .setPriority(if (n.category.important) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(open)
                .setAutoCancel(true)
            if (n.interactive) {
                // Кнопки дій — обробляються ActionReceiver без відкриття застосунку
                builder.addAction(0, "Підтвердити", actionIntent(context, ACTION_CONFIRM, n.id))
                builder.addAction(0, "Відкласти", actionIntent(context, ACTION_SNOOZE, n.id))
                builder.addAction(0, "Деталі", open)
            }
            NotificationManagerCompat.from(context).notify(n.id, builder.build())
            NotificationStore.upsert(n.copy(status = NotifStatus.SHOWN, timeMs = System.currentTimeMillis()))
        }

        private fun actionIntent(context: Context, action: String, id: Int) = PendingIntent.getBroadcast(
            context, id * 10 + action.length, Intent(context, ActionReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    override fun hasPermission(): Boolean = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    override fun show(n: AppNotification) = post(context, n)

    override fun schedule(n: AppNotification, delayMs: Long) {
        NotificationStore.upsert(n.copy(status = NotifStatus.SCHEDULED))
        val data = Data.Builder()
            .putInt("id", n.id).putString("category", n.category.name)
            .putString("title", n.title).putString("text", n.text).putBoolean("interactive", n.interactive)
            .build()
        val request = OneTimeWorkRequestBuilder<NotifyWorker>().setInitialDelay(delayMs, TimeUnit.MILLISECONDS).setInputData(data).build()
        WorkManager.getInstance(context).enqueue(request)
    }

    override fun cancel(id: Int) = NotificationManagerCompat.from(context).cancel(id)
}

/** Фонова задача WorkManager: показує заплановане сповіщення в потрібний час. */
class NotifyWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val d = inputData
        AndroidNotifier.post(applicationContext, AppNotification(
            id = d.getInt("id", 0),
            category = Category.valueOf(d.getString("category") ?: Category.POWER.name),
            title = d.getString("title").orEmpty(),
            text = d.getString("text").orEmpty(),
            status = NotifStatus.SHOWN,
            timeMs = System.currentTimeMillis(),
            interactive = d.getBoolean("interactive", false)
        ))
        return Result.success()
    }
}

/**
 * Обробник кнопок у сповіщенні. «Підтвердити» — закриває сповіщення і змінює статус;
 * «Відкласти» — повторно планує його через 1 хвилину. Статус одразу видно в UI.
 */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AndroidNotifier.EXTRA_ID, -1)
        NotificationManagerCompat.from(context).cancel(id)
        when (intent.action) {
            AndroidNotifier.ACTION_CONFIRM -> NotificationStore.setStatus(id, NotifStatus.CONFIRMED)
            AndroidNotifier.ACTION_SNOOZE -> {
                NotificationStore.setStatus(id, NotifStatus.SNOOZED)
                NotificationStore.find(id)?.let { AndroidNotifier(context).schedule(it.copy(status = NotifStatus.SNOOZED), 60_000) }
                NotificationStore.setStatus(id, NotifStatus.SNOOZED)
            }
        }
    }
}
