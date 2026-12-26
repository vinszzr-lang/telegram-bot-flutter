package com.muslimapk.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import java.util.Locale

object PrayerAlarmScheduler {
    fun cancel(context: Context) {
        val prefs = context.getSharedPreferences("muslimapk_prefs", Context.MODE_PRIVATE)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        prefs.getStringSet("prayer_alarm_request_codes", null)?.forEach { raw ->
            val code = raw.toIntOrNull() ?: return@forEach
            val oldIntent = Intent(context, PrayerNotificationReceiver::class.java).apply { action = "com.muslimapk.app.PRAYER_REMINDER" }
            PendingIntent.getBroadcast(context, code, oldIntent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
                am.cancel(it)
                it.cancel()
            }
        }
        prefs.edit().remove("prayer_alarm_request_codes").apply()
    }

    fun schedule(context: Context) {
        val prefs = context.getSharedPreferences("muslimapk_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("prayer_city_configured", false)) return
        val lat = prefs.getString("prayer_lat", null)?.toDoubleOrNull() ?: return
        val lon = prefs.getString("prayer_lon", null)?.toDoubleOrNull() ?: return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Remove previously queued reminders so changing the selected region cannot
        // leave stale alarms behind.
        cancel(context)
        val scheduledCodes = mutableSetOf<String>()
        val names = listOf("Subuh" to "subuh", "Dzuhur" to "dzuhur", "Ashar" to "ashar", "Maghrib" to "maghrib", "Isya" to "isya")
        val now = System.currentTimeMillis()
        for (dayOffset in 0..2) {
            val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val times = PrayerTimesCalculator.calculate(lat, lon, day)
            names.forEach { (name,key) ->
                val pieces = times[key]!!.split(":")
                val prayer = (day.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, pieces[0].toInt())
                    set(Calendar.MINUTE, pieces[1].toInt())
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                listOf(10 to "10 menit lagi waktu $name", 0 to "Waktu $name telah tiba. Silakan menunaikan ibadah sholat $name.").forEach reminderLoop@{ (offset,message) ->
                    val trigger = prayer.timeInMillis - offset*60_000L
                    if (trigger <= now) return@reminderLoop
                    val dateKey = "%04d%02d%02d".format(Locale.ROOT, day.get(Calendar.YEAR), day.get(Calendar.MONTH)+1, day.get(Calendar.DAY_OF_MONTH))
                    val req = (dateKey + key + offset).hashCode()
                    val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
                        action = "com.muslimapk.app.PRAYER_REMINDER"
                        putExtra("title", if(offset==10) "Persiapan sholat $name" else "Waktu sholat $name")
                        putExtra("message", message)
                    }
                    val pi = PendingIntent.getBroadcast(context, req, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    scheduledCodes.add(req.toString())
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms())
                            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                        else am.setExact(AlarmManager.RTC_WAKEUP, trigger, pi)
                    } catch (_: SecurityException) {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                    }
                }
            }
        }
        prefs.edit().putStringSet("prayer_alarm_request_codes", scheduledCodes).apply()
    }
}
