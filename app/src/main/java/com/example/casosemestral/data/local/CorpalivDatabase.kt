package com.example.casosemestral.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [RegistrationEntity::class], version = 1, exportSchema = false)
abstract class CorpalivDatabase : RoomDatabase() {
    abstract fun registrationDao(): RegistrationDao

    companion object {
        @Volatile
        private var instance: CorpalivDatabase? = null

        fun getInstance(context: Context): CorpalivDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CorpalivDatabase::class.java,
                    "corpaliv.db"
                ).build().also { instance = it }
            }
        }
    }
}
