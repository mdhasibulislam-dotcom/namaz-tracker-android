package com.mdhasibulislam.namaztracker

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import java.time.LocalDateTime
import java.time.ZoneId

/** Offline local notifications: alarms are scheduled on-device, no internet needed. */
object PrayerAlarms {
    fun scheduleAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = LocalDateTime.now()
        WAQTS.forEachIndexed { i, w ->
            var next = now.toLocalDate().atTime(w.hour, w.minute)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
                .putExtra("waqt", w.name)
            val pending = PendingIntent.getBroadcast(
                context, 100 + i, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } catch (e: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val waqt = intent.getStringExtra("waqt") ?: "নামাজ"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel("prayer", "নামাজের সময়", NotificationManager.IMPORTANCE_HIGH)
        )
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, "prayer")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("$waqt-এর সময় হয়েছে")
            .setContentText("নামাজ পড়ে app-এ tick দিয়ে দাও")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(waqt.hashCode(), notification)
        PrayerAlarms.scheduleAll(context) // schedule tomorrow's alarms
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) PrayerAlarms.scheduleAll(context)
    }
}
