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

/**
 * Retrofit endpoints for the jsonplaceholder test API, used to back the
 * daily worship reminder feature.
 */
interface ReminderApiService {
    /**
     * Fetches the full list of reminders (todos) from the test API.
     *
     * @return all available reminders.
     */
    @GET("todos")
    suspend fun getReminders(): List<Reminder>

    /**
     * Fetches a single reminder by id.
     *
     * @param id the reminder's identifier.
     * @return the matching reminder.
     */
    @GET("todos/{id}")
    suspend fun getReminder(@Path("id") id: Int): Reminder
}
