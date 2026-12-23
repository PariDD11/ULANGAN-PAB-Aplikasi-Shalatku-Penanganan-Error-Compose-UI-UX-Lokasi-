/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import android.content.Context
import androidx.room.Room

// Singleton pattern: one Database instance per process.
/**
 * Provides a single, process-wide [ShalatkuDatabase] instance, built lazily
 * on first use.
 */
object DatabaseProvider {
    @Volatile private var INSTANCE: ShalatkuDatabase? = null

    /**
     * Returns the shared database instance, creating it on first call.
     *
     * @param context used to resolve the application context for Room.
     * @return the singleton [ShalatkuDatabase].
     */
    fun getDatabase(context: Context): ShalatkuDatabase =
        INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                ShalatkuDatabase::class.java,
                "shalatku-db"
            ).build().also { INSTANCE = it }
        }
}
