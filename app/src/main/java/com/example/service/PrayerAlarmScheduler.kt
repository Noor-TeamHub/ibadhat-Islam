package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import com.example.data.NoorPreferencesRepository
import com.example.data.NoorUserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

object PrayerAlarmScheduler {

    const val ACTION_PRAYER_ALARM = "com.example.ACTION_PRAYER_ALARM"
    const val ACTION_MIDNIGHT_RESCHEDULE = "com.example.ACTION_MIDNIGHT_RESCHEDULE"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_DATE_KEY = "extra_date_key"

    private val PRAYER_REQUEST_CODES = mapOf(
        "Fajr" to 1001,
        "Dhuhr" to 1002,
        "Asr" to 1003,
        "Maghrib" to 1004,
        "Isha" to 1005
    )
    private const val MIDNIGHT_REQUEST_CODE = 1099

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }

    suspend fun rescheduleFromStoredSettings(context: Context) = withContext(Dispatchers.IO) {
        val repo = NoorPreferencesRepository(context.applicationContext)
        val settings = repo.getCurrentSettings()
        scheduleAllPrayerAlarms(context.applicationContext, settings)
    }

    fun scheduleAllPrayerAlarms(context: Context, settings: NoorUserSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        PrayerNotificationHelper.ensureNotificationChannel(context, settings)

        val location = resolveLocation(settings)
        val targetTz = PrayerTimeCalculator.resolveTimeZone(location)
        val method = CalculationMethod.fromId(settings.calculationMethodId)
        val juristic = AsrJuristicMethod.fromId(settings.juristicMethodId)

        val now = Calendar.getInstance(targetTz)
        val todayTimes = PrayerTimeCalculator.calculateForDate(location, now, method, juristic)
        val tomorrowCal = Calendar.getInstance(targetTz).apply {
            timeInMillis = now.timeInMillis
            add(Calendar.DAY_OF_MONTH, 1)
        }
        val tomorrowTimes = PrayerTimeCalculator.calculateForDate(location, tomorrowCal, method, juristic)

        val nowMillis = now.timeInMillis

        PRAYER_REQUEST_CODES.forEach { (prayerKey, requestCode) ->
            val enabled = settings.isPrayerNotifyEnabled(prayerKey)
            val cancelIntent = createPrayerPendingIntent(context, prayerKey, "", requestCode)
            alarmManager.cancel(cancelIntent)

            if (enabled) {
                val todaySlot = todayTimes.getSlot(prayerKey)
                val tomorrowSlot = tomorrowTimes.getSlot(prayerKey)

                // Choose today's trigger if it is still > 5s in the future, otherwise tomorrow's
                val (triggerMillis, targetCal) = if (todaySlot != null && todaySlot.triggerEpochMillis > nowMillis + 5_000L) {
                    todaySlot.triggerEpochMillis to now
                } else if (tomorrowSlot != null) {
                    tomorrowSlot.triggerEpochMillis to tomorrowCal
                } else {
                    return@forEach
                }

                val dateKey = formatDateKey(targetCal)
                val pi = createPrayerPendingIntent(context, prayerKey, dateKey, requestCode)
                scheduleAlarmCompat(alarmManager, triggerMillis, pi)
            }
        }

        // Schedule a daily 00:05 AM refresh alarm in target timezone so next-day prayers always remain up to date
        val midnightCal = Calendar.getInstance(targetTz).apply {
            timeInMillis = now.timeInMillis
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val midnightIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_MIDNIGHT_RESCHEDULE
        }
        val midnightPi = PendingIntent.getBroadcast(
            context,
            MIDNIGHT_REQUEST_CODE,
            midnightIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(midnightPi)
        scheduleAlarmCompat(alarmManager, midnightCal.timeInMillis, midnightPi)
    }

    private fun scheduleAlarmCompat(alarmManager: AlarmManager, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun createPrayerPendingIntent(
        context: Context,
        prayerKey: String,
        dateKey: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra(EXTRA_PRAYER_KEY, prayerKey)
            putExtra(EXTRA_DATE_KEY, dateKey)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun resolveLocation(settings: NoorUserSettings): AppLocation {
        return if (settings.useGpsLocation) {
            val isIndiaBounds = settings.gpsLatitude in 6.0..38.0 && settings.gpsLongitude in 68.0..98.0
            val tzId = if (isIndiaBounds) {
                PrayerTimeCalculator.DEFAULT_TIMEZONE_ID
            } else {
                Calendar.getInstance().timeZone.id
            }
            val tz = java.util.TimeZone.getTimeZone(tzId)
            AppLocation(
                id = "gps",
                cityEnglish = settings.gpsCityName,
                cityUrdu = settings.gpsCityName,
                cityHindi = settings.gpsCityName,
                cityArabic = settings.gpsCityName,
                state = if (isIndiaBounds) "India" else "",
                country = if (isIndiaBounds) "India" else "",
                latitude = settings.gpsLatitude,
                longitude = settings.gpsLongitude,
                timeZoneOffsetHours = tz.getOffset(System.currentTimeMillis()) / 3_600_000.0,
                timeZoneId = tzId,
                isGps = true
            )
        } else {
            PrayerTimeCalculator.findCityById(settings.selectedCityId)
        }
    }

    fun formatDateKey(cal: Calendar): String {
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
    }
}
