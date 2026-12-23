/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

// Mirrors jsonplaceholder.typicode.com/todos' JSON shape, reframed as a
// "daily worship reminder" instead of a generic to-do item.
/**
 * A single daily worship reminder, shaped to match the jsonplaceholder
 * test API's todo-item JSON response.
 *
 * @property userId owning user's id, as returned by the test API.
 * @property id reminder's unique identifier.
 * @property title the reminder text shown to the user.
 * @property completed whether the reminder has been marked done.
 */
data class Reminder(
    val userId: Int,
    val id: Int,
    val title: String,
    val completed: Boolean
)
