package com.example.aicontactassistant.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Room database singleton. Provided via Hilt in AppModule.
 */
@Database(
    entities = [NicknameEntity::class],
    version  = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun nicknameDao(): NicknameDao

    companion object {
        const val DATABASE_NAME = "ai_contact_assistant_db"
    }
}
