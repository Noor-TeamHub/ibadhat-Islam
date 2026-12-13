package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.NoorPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = NoorPreferencesRepository(appContext)
                val settings = repo.getCurrentSettings()

                if (intent.action == PrayerAlarmScheduler.ACTION_PRAYER_ALARM) {
                    val prayerKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY)
                    val dateKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY)
                        ?: PrayerAlarmScheduler.formatDateKey(Calendar.getInstance())

                    if (!prayerKey.isNullOrBlank() && settings.isPrayerNotifyEnabled(prayerKey)) {
                        val dedupPrefs = appContext.getSharedPreferences("noor_alarm_dedup", Context.MODE_PRIVATE)
                        val dedupKey = "${dateKey}_$prayerKey"
                        if (!dedupPrefs.getBoolean(dedupKey, false)) {
                            dedupPrefs.edit().putBoolean(dedupKey, true).apply()
                            PrayerNotificationHelper.showPrayerNotification(
                                context = appContext,
                                prayerKey = prayerKey,
                                settings = settings,
                                isTest = false
                            )
                        }
                    }
                }

                // Always schedule next day's upcoming prayers reliably
                PrayerAlarmScheduler.scheduleAllPrayerAlarms(appContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
