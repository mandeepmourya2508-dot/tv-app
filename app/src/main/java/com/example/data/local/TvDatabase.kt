package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TvDeviceEntity::class, FavoriteChannelEntity::class],
    version = 2,
    exportSchema = false
)
abstract class TvDatabase : RoomDatabase() {
    abstract fun tvDeviceDao(): TvDeviceDao

    companion object {
        @Volatile
        private var instance: TvDatabase? = null

        fun getInstance(context: Context): TvDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TvDatabase::class.java,
                    "tv_remote_database"
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
