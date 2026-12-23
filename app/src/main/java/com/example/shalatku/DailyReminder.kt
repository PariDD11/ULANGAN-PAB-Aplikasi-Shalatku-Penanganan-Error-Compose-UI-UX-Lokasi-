package com.example.shalatku

import java.time.LocalDate

/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 *
 * Replaces the old network-fetched "reminder" (random jsonplaceholder test text,
 * only there to demo Retrofit) with a short, curated dhikr/tip that rotates daily.
 * No network call needed -- [dailyReminder] is pure and instant.
 */

/** Curated short dhikr and practical reminders shown on the Home screen, one per day. */
private val dailyReminders = listOf(
    "SubhanAllah, Alhamdulillah, Allahu Akbar -- say each 33 times after a prayer.",
    "\"Indeed, prayer prohibits immorality and wrongdoing.\" (QS. Al-'Ankabut: 45)",
    "Read at least one page of the Qur'an today.",
    "La ilaha illallah -- renew your intention before each prayer.",
    "Astaghfirullah -- a small habit of seeking forgiveness, said often through the day.",
    "Pray Subuh on time today; it is witnessed, as the Qur'an says (QS. Al-Isra: 78).",
    "Send a prayer of peace upon the Prophet \u26a1 (shalawat) at least once today.",
    "\"And whoever fears Allah, He will make for him a way out.\" (QS. At-Talaq: 2)",
    "Make du'a for your parents today, even briefly.",
    "Smile at someone today -- the Prophet \u26a1 called it a charity (sadaqah).",
    "Allahumma inni as'aluka al-'afiyah -- ask Allah for well-being today.",
    "\"Indeed, with hardship comes ease.\" (QS. Ash-Sharh: 6)",
    "Give something small in charity today, even if it is just a kind word.",
    "Perform your prayers in congregation when you can today.",
    "Reflect for a moment after each prayer before rushing to the next task.",
)

/**
 * Picks today's reminder deterministically from [dailyReminders] by day-of-year, so
 * the same reminder shows all day and a new one appears tomorrow -- no state, no
 * network, no randomness between recompositions.
 * @return today's reminder text.
 */
fun dailyReminder(): String =
    dailyReminders[LocalDate.now().dayOfYear % dailyReminders.size]
