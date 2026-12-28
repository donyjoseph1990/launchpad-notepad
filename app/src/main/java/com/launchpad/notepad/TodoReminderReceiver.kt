package com.launchpad.notepad

import android.app.*
import android.content.*
import androidx.core.app.NotificationCompat

class TodoReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: TodoMetaStore.getListTitle(context)
        val remaining = LpStore.loadTodos(context).count { !it.done }
        TodoMetaStore.saveReminderAt(context, 0L)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CH_ID, "To-Do Reminders", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Alerts for Launchpad To-Do reminders" }
        )
        val openPi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = if (remaining > 0) "$remaining item(s) remaining in Launchpad" else "Check your Launchpad list"
        val notif = NotificationCompat.Builder(context, CH_ID)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle(title).setContentText(body)
            .setAutoCancel(true).setContentIntent(openPi)
            .setPriority(NotificationCompat.PRIORITY_HIGH).build()
        try { nm.notify(NOTIF_ID, notif) } catch (_: SecurityException) {}
    }

    companion object {
        private const val CH_ID = "launchpad_todo_reminders"
        private const val EXTRA_TITLE = "todo_title"
        private const val REQ_ID = 502
        private const val NOTIF_ID = 503

        fun schedule(context: Context, listTitle: String, triggerAtMs: Long) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val i = Intent(context, TodoReminderReceiver::class.java).putExtra(EXTRA_TITLE, listTitle)
            val pi = PendingIntent.getBroadcast(context, REQ_ID, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val whenMs = triggerAtMs.coerceAtLeast(System.currentTimeMillis() + 5_000L)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
            TodoMetaStore.saveReminderAt(context, whenMs)
        }

        fun cancel(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(context, REQ_ID, Intent(context, TodoReminderReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.cancel(pi)
            TodoMetaStore.saveReminderAt(context, 0L)
        }
    }
}
