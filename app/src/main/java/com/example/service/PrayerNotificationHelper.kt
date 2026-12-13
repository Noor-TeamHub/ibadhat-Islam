package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppStrings
import com.example.data.NoorUserSettings

object PrayerNotificationHelper {

    private var previewPlayer: MediaPlayer? = null

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun channelIdFor(soundEnabled: Boolean, adhanEnabled: Boolean, vibrationEnabled: Boolean): String {
        val soundMode = when {
            !soundEnabled -> "silent"
            adhanEnabled -> "adhan"
            else -> "default"
        }
        val vibMode = if (vibrationEnabled) "vib" else "novib"
        return "noor_prayer_${soundMode}_${vibMode}_v1"
    }

    fun ensureNotificationChannel(context: Context, settings: NoorUserSettings): String {
        val channelId = channelIdFor(
            settings.notificationSoundEnabled,
            settings.adhanAudioEnabled,
            settings.notificationVibrationEnabled
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(channelId) != null) {
                return channelId
            }

            val channelName = when {
                !settings.notificationSoundEnabled -> context.getString(R.string.notification_channel_silent)
                settings.adhanAudioEnabled -> context.getString(R.string.notification_channel_adhan)
                else -> context.getString(R.string.notification_channel_chime)
            }

            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Prayer time alerts for IBADAT ISLAM"
                enableLights(true)
                lightColor = 0xFFD4AF37.toInt()
                enableVibration(settings.notificationVibrationEnabled)
                if (settings.notificationVibrationEnabled) {
                    vibrationPattern = longArrayOf(0, 350, 200, 350)
                }

                if (settings.notificationSoundEnabled) {
                    val soundUri = if (settings.adhanAudioEnabled) {
                        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.adhan_chime}")
                    } else {
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    }
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setSound(soundUri, attrs)
                } else {
                    setSound(null, null)
                }
            }
            nm.createNotificationChannel(channel)
        }
        return channelId
    }

    fun showPrayerNotification(
        context: Context,
        prayerKey: String,
        settings: NoorUserSettings,
        isTest: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return

        val strings = AppStrings.forCode(settings.languageCode)
        val channelId = ensureNotificationChannel(context, settings)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_route", "namaz")
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            200 + prayerKey.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = strings.notificationTitle
        val message = strings.notificationMessage(prayerKey)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(0xFF063B2E.toInt())
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        // Pre-Oreo sound & vibration settings
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            if (settings.notificationSoundEnabled) {
                val soundUri = if (settings.adhanAudioEnabled) {
                    Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.adhan_chime}")
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
                builder.setSound(soundUri)
            }
            if (settings.notificationVibrationEnabled) {
                builder.setVibrate(longArrayOf(0, 350, 200, 350))
            }
        }

        val notifId = if (isTest) 9901 else when (prayerKey) {
            "Fajr" -> 3001
            "Dhuhr" -> 3002
            "Asr" -> 3003
            "Maghrib" -> 3004
            "Isha" -> 3005
            else -> 3099
        }

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun previewSound(context: Context, adhanAudio: Boolean) {
        stopPreview()
        try {
            if (adhanAudio) {
                previewPlayer = MediaPlayer.create(context, R.raw.adhan_chime)?.apply {
                    setOnCompletionListener {
                        it.release()
                        previewPlayer = null
                    }
                    start()
                }
            } else {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.play()
            }
        } catch (_: Exception) {
        }
    }

    fun stopPreview() {
        try {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            previewPlayer = null
        }
    }
}
