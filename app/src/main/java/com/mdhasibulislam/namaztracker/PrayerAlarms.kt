package com.mdhasibulislam.namaztracker

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.*

/** Prayer times calculated from location (solar position). Works offline.
 *  Fajr 18°, Isha 17°, Asr Hanafi (shadow factor 2). */
object PrayerTimes {
    var lastSunrise: Double = 6.5
    var fajrAngle = 18.0
    var ishaAngle = 17.0
    var asrFactor = 2.0
    var ishaMinutesAfterMaghrib = 0
    fun sunriseTime(date: LocalDate, lat: Double, lng: Double): LocalTime {
        forDate(date, lat, lng)
        val mins = (fixHour(lastSunrise) * 60).roundToInt()
        return LocalTime.of((mins / 60) % 24, mins % 60)
    }
    fun forDate(date: LocalDate, lat: Double, lng: Double): List<LocalTime> {
        val tz = ZoneId.systemDefault().rules.getOffset(LocalDateTime.of(date, LocalTime.NOON)).totalSeconds / 3600.0
        val d = julian(date) - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l))) * 180 / PI / 15)
        val decl = asin(sin(rad(e)) * sin(rad(l))) * 180 / PI
        val eqt = q / 15 - ra
        val noon = fixHour(12 + tz - lng / 15 - eqt)
        fun hourAngle(angle: Double): Double {
            val cosH = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) /
                (cos(rad(decl)) * cos(rad(lat)))
            return acos(cosH.coerceIn(-1.0, 1.0)) * 180 / PI / 15
        }
        val fajr = noon - hourAngle(fajrAngle)
        val sunrise = noon - hourAngle(0.833)
        val dhuhr = noon + 2.0 / 60
        val asrAngle = atan(1.0 / (asrFactor + tan(rad(abs(lat - decl))))) * 180 / PI
        val asr = noon + hourAngle(-asrAngle)
        val maghrib = noon + hourAngle(0.833)
        val isha = if (ishaMinutesAfterMaghrib > 0) maghrib + ishaMinutesAfterMaghrib / 60.0 else noon + hourAngle(ishaAngle)
        lastSunrise = sunrise
        return listOf(fajr, dhuhr, asr, maghrib, isha).map { h ->
            val mins = (fixHour(h) * 60).roundToInt()
            LocalTime.of((mins / 60) % 24, mins % 60)
        }
    }
    private fun julian(date: LocalDate): Double {
        var y = date.year; var m = date.monthValue
        if (m <= 2) { y -= 1; m += 12 }
        val a = y / 100; val b = 2 - a + a / 4
        return (365.25 * (y + 4716)).toInt() + (30.6001 * (m + 1)).toInt() + date.dayOfMonth + b - 1524.5
    }
    private fun rad(d: Double) = d * PI / 180
    private fun fixAngle(a: Double) = a - 360 * floor(a / 360)
    private fun fixHour(a: Double) = a - 24 * floor(a / 24)
}

/** Offline local notifications with Done / Skip actions. Done auto-ticks in the app. */
object PrayerAlarms {
    private fun exact(alarmManager: AlarmManager, triggerAt: Long, pending: PendingIntent) {
        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } catch (e: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun scheduleAll(context: Context) {
        val store = Store(context)
        store.applyPrayerSettings()
        val (lat, lng) = store.location()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = LocalDateTime.now()
        val todayTimes = PrayerTimes.forDate(now.toLocalDate(), lat, lng)
        val tomorrowTimes = PrayerTimes.forDate(now.toLocalDate().plusDays(1), lat, lng)
        val todayEnds = waqtEnds(now.toLocalDate(), lat, lng, todayTimes)
        val tomorrowEnds = waqtEnds(now.toLocalDate().plusDays(1), lat, lng, tomorrowTimes)
        WAQTS.forEachIndexed { i, w ->
            val baseIntent = Intent(context, PrayerAlarmReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context, 100 + i, baseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val remindPending = PendingIntent.getBroadcast(
                context, 400 + i, baseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (!store.notificationsOn) {
                alarmManager.cancel(pending); alarmManager.cancel(remindPending)
                return@forEachIndexed
            }
            var next = LocalDateTime.of(now.toLocalDate(), todayTimes[i])
            var end = todayEnds[i]
            if (!next.isAfter(now)) {
                next = LocalDateTime.of(now.toLocalDate().plusDays(1), tomorrowTimes[i])
                end = tomorrowEnds[i]
            }
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
                .putExtra("key", w.key).putExtra("name", w.name)
                .putExtra("time", formatTime(next.toLocalTime()))
                .putExtra("date", next.toLocalDate().toString())
                .putExtra("startMs", next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .putExtra("endMs", end.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
            val alarmPending = PendingIntent.getBroadcast(
                context, 100 + i, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            exact(alarmManager, triggerAt, alarmPending)
            if (store.remindBefore) {
                val remindAt = triggerAt - 10 * 60 * 1000L
                if (remindAt > System.currentTimeMillis()) {
                    val remindIntent = Intent(intent).putExtra("remind", true)
                    val rp = PendingIntent.getBroadcast(
                        context, 400 + i, remindIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    exact(alarmManager, remindAt, rp)
                } else alarmManager.cancel(remindPending)
            } else alarmManager.cancel(remindPending)
        }
        // Monthly report: independent of prayer notification toggle
        val reportPending = PendingIntent.getBroadcast(
            context, 900, Intent(context, ReportReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (store.reportNotification) {
            val first = now.toLocalDate().withDayOfMonth(1).plusMonths(1).atTime(9, 0)
            exact(
                alarmManager,
                first.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                reportPending
            )
        } else alarmManager.cancel(reportPending)
    }
}

class ReportReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Store(context).reportNotification) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel("report", "Monthly report", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val openApp = PendingIntent.getActivity(
            context, 901, Intent(context, MainActivity::class.java).putExtra("openTab", 2),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, "report")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Monthly report is ready")
            .setContentText("Open Noor to see last month's prayer report")
            .setContentIntent(openApp)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(900, notification)
        PrayerAlarms.scheduleAll(context)
    }
}

fun formatTime(t: LocalTime): String {
    val h = if (t.hour % 12 == 0) 12 else t.hour % 12
    val ampm = if (t.hour < 12) "AM" else "PM"
    return String.format(java.util.Locale.US, "%d:%02d %s", h, t.minute, ampm)
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra("key") ?: return
        val name = intent.getStringExtra("name") ?: "Prayer"
        val time = intent.getStringExtra("time") ?: ""
        val remind = intent.getBooleanExtra("remind", false)
        val store = Store(context)
        if (!store.notificationsOn) return
        if (remind && !store.remindBefore) return
        val date = intent.getStringExtra("date") ?: LocalDate.now().toString()
        val startMs = intent.getLongExtra("startMs", 0L)
        val endMs = intent.getLongExtra("endMs", 0L)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel("prayer", "Prayer times", NotificationManager.IMPORTANCE_HIGH)
        )
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        fun action(actionName: String, code: Int): PendingIntent {
            val i = Intent(context, NotificationActionReceiver::class.java)
                .setAction(actionName).putExtra("key", key)
                .putExtra("date", date).putExtra("startMs", startMs).putExtra("endMs", endMs)
            return PendingIntent.getBroadcast(
                context, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val notification = NotificationCompat.Builder(context, "prayer")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(if (remind) "$name in 10 minutes" else "$name time")
            .setContentText(if (remind) "$name prayer starts at $time" else "It's $time — time for $name prayer")
            .setContentIntent(openApp)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .apply { if (!remind) addAction(0, "✓ Done", action("ACTION_DONE", 200 + key.hashCode())) }
            .addAction(0, "Dismiss", action("ACTION_SKIP", 300 + key.hashCode()))
            .setAutoCancel(true)
            .build()
        manager.notify(key.hashCode(), notification)
        PrayerAlarms.scheduleAll(context)
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra("key") ?: return
        if (intent.action == "ACTION_DONE") {
            val date = try {
                LocalDate.parse(intent.getStringExtra("date"))
            } catch (e: Exception) { LocalDate.now() }
            val startMs = intent.getLongExtra("startMs", 0L)
            val endMs = intent.getLongExtra("endMs", 0L)
            val nowMs = System.currentTimeMillis()
            if (startMs == 0L || nowMs in startMs..endMs) {
                Store(context).setDone(date, key, true)
            }
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(key.hashCode())
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED ->
                PrayerAlarms.scheduleAll(context)
        }
    }
}
