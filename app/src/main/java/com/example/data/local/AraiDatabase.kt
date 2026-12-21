package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AraiDatabase : RoomDatabase() {
    abstract fun araiDao(): AraiDao

    companion object {
        @Volatile
        private var INSTANCE: AraiDatabase? = null

        fun getInstance(context: Context): AraiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AraiDatabase::class.java,
                    "arai_plus_plus.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
