/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import com.example.shalatku.Prayer
import com.example.shalatku.samplePrayers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Central data-access point for prayer times, Qibla direction and the daily
 * reminder text. Wraps the network clients ([AladhanClient], [RetrofitClient])
 * behind plain suspend functions so callers (e.g. the ViewModel) don't need to
 * know about Retrofit or which API backs each feature.
 */
class PrayerRepository {

    // Real reminder text from the free jsonplaceholder test API.
    /**
     * Fetches a single reminder's title from the jsonplaceholder test API.
     *
     * @return the reminder title text.
     */
    suspend fun getReminder(): String =
        withContext(Dispatchers.IO) {
            try {
                RetrofitClient.api.getReminder(1).title
            } catch (e: IOException) {
                throw e // caller's try/catch(IOException) handles this
            }
        }

    // Real prayer schedule (replaces samplePrayers) from the free AlAdhan API.
    // method/school are user-configurable via the Settings screen (see
    // PrayerCalculationSettingsRepository); defaults match the old hardcoded values.
    /**
     * Fetches today's prayer schedule from the AlAdhan API for the given
     * coordinates and maps it onto the app's [Prayer] model.
     *
     * @param latitude device/fallback latitude used for the calculation.
     * @param longitude device/fallback longitude used for the calculation.
     * @param method AlAdhan calculation method code (default 2 = ISNA).
     * @param school Asr juristic school code (0 = Shafii/Maliki/Hanbali, 1 = Hanafi).
     * @return the five daily prayers with their times, in display order.
     */
    suspend fun getPrayersFromApi(
        latitude: Double,
        longitude: Double,
        method: Int = 2,
        school: Int = 0
    ): List<Prayer> =
        withContext(Dispatchers.IO) {
            val today = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
            val response = AladhanClient.api.getTimings(today, latitude, longitude, method, school)
            val t = response.data.timings
            listOf(
                Prayer(name = "Subuh", time = t["Fajr"] ?: "--:--"),
                Prayer(name = "Dzuhur", time = t["Dhuhr"] ?: "--:--"),
                Prayer(name = "Ashar", time = t["Asr"] ?: "--:--"),
                Prayer(name = "Maghrib", time = t["Maghrib"] ?: "--:--"),
                Prayer(name = "Isya", time = t["Isha"] ?: "--:--"),
            )
        }

    // Fallback used when location/network isn't available yet.
    /**
     * Returns the bundled sample prayer times, used when location or network
     * access isn't available yet.
     *
     * @return the static fallback prayer list.
     */
    fun getFallbackPrayers(): List<Prayer> = samplePrayers

    // Qibla bearing in degrees from true North, from AlAdhan's free Qibla API.
    /**
     * Fetches the Qibla bearing for the given coordinates.
     *
     * @param latitude device/fallback latitude.
     * @param longitude device/fallback longitude.
     * @return bearing in degrees from true North.
     */
    suspend fun getQiblaDirection(latitude: Double, longitude: Double): Double =
        withContext(Dispatchers.IO) {
            AladhanClient.api.getQibla(latitude, longitude).data.direction
        }
}
