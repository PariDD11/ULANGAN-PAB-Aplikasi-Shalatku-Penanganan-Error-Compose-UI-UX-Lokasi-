/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

// Real prayer-schedule + Qibla direction via the free AlAdhan API (no key required).
/** Wrapper for AlAdhan's timings response envelope. */
data class TimingsResponse(val data: TimingsData)
/** Prayer timings for a single day, keyed by prayer name (Fajr, Dhuhr, Asr, Maghrib, Isha, ...). */
data class TimingsData(val timings: Map<String, String>) // keys: Fajr, Dhuhr, Asr, Maghrib, Isha, ...

/** Wrapper for AlAdhan's Qibla response envelope. */
data class QiblaResponse(val data: QiblaData)
/** Qibla direction result: the queried coordinates plus the computed bearing. */
data class QiblaData(val latitude: Double, val longitude: Double, val direction: Double)

/**
 * Retrofit endpoints for the free AlAdhan API, used for prayer timings and
 * Qibla direction lookups. Requires no API key.
 */
interface PrayerScheduleApiService {
    /**
     * Fetches prayer timings for a given date and location.
     *
     * @param date date to calculate timings for, formatted DD-MM-YYYY.
     * @param latitude location latitude.
     * @param longitude location longitude.
     * @param method AlAdhan calculation method code (default 2 = ISNA); see
     * SettingsScreen for the full list.
     * @param school Asr juristic school (0 = Shafii/Maliki/Hanbali, 1 = Hanafi).
     * @return the day's timings wrapped in AlAdhan's response envelope.
     */
    @GET("v1/timings/{date}")
    suspend fun getTimings(
        @Path("date") date: String, // DD-MM-YYYY
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 2, // 2 = ISNA; see SettingsScreen for the full list
        @Query("school") school: Int = 0 // 0 = Shafii/Maliki/Hanbali, 1 = Hanafi (Asr timing)
    ): TimingsResponse

    /**
     * Fetches the Qibla bearing for a given location.
     *
     * @param latitude location latitude.
     * @param longitude location longitude.
     * @return the Qibla bearing wrapped in AlAdhan's response envelope.
     */
    @GET("v1/qibla/{latitude}/{longitude}")
    suspend fun getQibla(
        @Path("latitude") latitude: Double,
        @Path("longitude") longitude: Double
    ): QiblaResponse
}
