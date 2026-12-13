package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_settings")

data class NoorUserSettings(
    val languageCode: String = "en", // en, hi, ur
    val isDarkMode: Boolean = false,
    val selectedCityId: String = "merta_city",
    val useGpsLocation: Boolean = false,
    val gpsLatitude: Double = 26.6476,
    val gpsLongitude: Double = 74.0338,
    val gpsCityName: String = "Merta City, Rajasthan",
    val calculationMethodId: String = "KARACHI",
    val juristicMethodId: String = "HANAFI",
    val hijriAdjustmentDays: Int = 0,
    val fajrNotify: Boolean = true,
    val dhuhrNotify: Boolean = true,
    val asrNotify: Boolean = true,
    val maghribNotify: Boolean = true,
    val ishaNotify: Boolean = true,
    val notificationSoundEnabled: Boolean = true,
    val adhanAudioEnabled: Boolean = true,
    val notificationVibrationEnabled: Boolean = true,
    val tasbeehVibrationEnabled: Boolean = true,
    val tasbeehSoundEnabled: Boolean = true
) {
    fun isPrayerNotifyEnabled(prayerKey: String): Boolean = when (prayerKey) {
        "Fajr" -> fajrNotify
        "Dhuhr" -> dhuhrNotify
        "Asr" -> asrNotify
        "Maghrib" -> maghribNotify
        "Isha" -> ishaNotify
        else -> false
    }

    fun toNotifyMap(): Map<String, Boolean> = mapOf(
        "Fajr" to fajrNotify,
        "Dhuhr" to dhuhrNotify,
        "Asr" to asrNotify,
        "Maghrib" to maghribNotify,
        "Isha" to ishaNotify
    )
}

class NoorPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val GPS_LAT = doublePreferencesKey("gps_lat")
        val GPS_LNG = doublePreferencesKey("gps_lng")
        val GPS_CITY = stringPreferencesKey("gps_city")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val JURISTIC_METHOD = stringPreferencesKey("juristic_method")
        val HIJRI_ADJUST = intPreferencesKey("hijri_adjust")
        val NOTIFY_FAJR = booleanPreferencesKey("notify_fajr")
        val NOTIFY_DHUHR = booleanPreferencesKey("notify_dhuhr")
        val NOTIFY_ASR = booleanPreferencesKey("notify_asr")
        val NOTIFY_MAGHRIB = booleanPreferencesKey("notify_maghrib")
        val NOTIFY_ISHA = booleanPreferencesKey("notify_isha")
        val NOTIFY_SOUND = booleanPreferencesKey("notify_sound")
        val ADHAN_AUDIO = booleanPreferencesKey("adhan_audio")
        val NOTIFY_VIBRATION = booleanPreferencesKey("notify_vibration")
        val TASBEEH_VIBRATION = booleanPreferencesKey("tasbeeh_vibration")
        val TASBEEH_SOUND = booleanPreferencesKey("tasbeeh_sound")
    }

    val settingsFlow: Flow<NoorUserSettings> = context.noorDataStore.data.map { prefs ->
        val rawLang = prefs[Keys.LANGUAGE] ?: "en"
        val supportedLang = if (rawLang in setOf("en", "hi", "ur")) rawLang else "en"
        NoorUserSettings(
            languageCode = supportedLang,
            isDarkMode = prefs[Keys.DARK_MODE] ?: false,
            selectedCityId = prefs[Keys.SELECTED_CITY_ID] ?: "merta_city",
            useGpsLocation = prefs[Keys.USE_GPS] ?: false,
            gpsLatitude = prefs[Keys.GPS_LAT] ?: 26.6476,
            gpsLongitude = prefs[Keys.GPS_LNG] ?: 74.0338,
            gpsCityName = prefs[Keys.GPS_CITY] ?: "Merta City, Rajasthan",
            calculationMethodId = prefs[Keys.CALC_METHOD] ?: "KARACHI",
            juristicMethodId = prefs[Keys.JURISTIC_METHOD] ?: "HANAFI",
            hijriAdjustmentDays = prefs[Keys.HIJRI_ADJUST] ?: 0,
            fajrNotify = prefs[Keys.NOTIFY_FAJR] ?: true,
            dhuhrNotify = prefs[Keys.NOTIFY_DHUHR] ?: true,
            asrNotify = prefs[Keys.NOTIFY_ASR] ?: true,
            maghribNotify = prefs[Keys.NOTIFY_MAGHRIB] ?: true,
            ishaNotify = prefs[Keys.NOTIFY_ISHA] ?: true,
            notificationSoundEnabled = prefs[Keys.NOTIFY_SOUND] ?: true,
            adhanAudioEnabled = prefs[Keys.ADHAN_AUDIO] ?: true,
            notificationVibrationEnabled = prefs[Keys.NOTIFY_VIBRATION] ?: true,
            tasbeehVibrationEnabled = prefs[Keys.TASBEEH_VIBRATION] ?: true,
            tasbeehSoundEnabled = prefs[Keys.TASBEEH_SOUND] ?: true
        )
    }

    suspend fun getCurrentSettings(): NoorUserSettings = settingsFlow.first()

    suspend fun setLanguage(code: String) {
        val validCode = if (code in setOf("en", "hi", "ur")) code else "en"
        context.noorDataStore.edit { it[Keys.LANGUAGE] = validCode }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setSelectedCity(cityId: String) {
        context.noorDataStore.edit {
            it[Keys.SELECTED_CITY_ID] = cityId
            it[Keys.USE_GPS] = false
        }
    }

    suspend fun setGpsLocation(lat: Double, lng: Double, label: String) {
        context.noorDataStore.edit {
            it[Keys.USE_GPS] = true
            it[Keys.GPS_LAT] = lat
            it[Keys.GPS_LNG] = lng
            it[Keys.GPS_CITY] = label
        }
    }

    suspend fun setUseGps(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.USE_GPS] = enabled }
    }

    suspend fun setCalculationMethod(methodId: String) {
        context.noorDataStore.edit { it[Keys.CALC_METHOD] = methodId }
    }

    suspend fun setJuristicMethod(methodId: String) {
        context.noorDataStore.edit { it[Keys.JURISTIC_METHOD] = methodId }
    }

    suspend fun setHijriAdjustment(days: Int) {
        context.noorDataStore.edit { it[Keys.HIJRI_ADJUST] = days.coerceIn(-2, 2) }
    }

    suspend fun setPrayerNotify(prayerKey: String, enabled: Boolean) {
        context.noorDataStore.edit { prefs ->
            when (prayerKey) {
                "Fajr" -> prefs[Keys.NOTIFY_FAJR] = enabled
                "Dhuhr" -> prefs[Keys.NOTIFY_DHUHR] = enabled
                "Asr" -> prefs[Keys.NOTIFY_ASR] = enabled
                "Maghrib" -> prefs[Keys.NOTIFY_MAGHRIB] = enabled
                "Isha" -> prefs[Keys.NOTIFY_ISHA] = enabled
            }
        }
    }

    suspend fun setNotificationSound(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.NOTIFY_SOUND] = enabled }
    }

    suspend fun setAdhanAudio(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.ADHAN_AUDIO] = enabled }
    }

    suspend fun setNotificationVibration(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.NOTIFY_VIBRATION] = enabled }
    }

    suspend fun setTasbeehVibration(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.TASBEEH_VIBRATION] = enabled }
    }

    suspend fun setTasbeehSound(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.TASBEEH_SOUND] = enabled }
    }
}
