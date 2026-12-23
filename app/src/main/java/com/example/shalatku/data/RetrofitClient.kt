/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// The free, no-signup public test API used for the Reminder feature.
/**
 * Singleton Retrofit client for the jsonplaceholder test API, used to back
 * the daily worship reminder feature.
 */
object RetrofitClient {
    private const val BASE_URL = "https://jsonplaceholder.typicode.com/"
    val api: ReminderApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ReminderApiService::class.java)
}
