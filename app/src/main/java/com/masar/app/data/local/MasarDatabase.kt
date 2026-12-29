package com.masar.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TvChannelEntity::class,
        RadioStationEntity::class,
        PodcastShowEntity::class,
        PodcastEpisodeEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class MasarDatabase : RoomDatabase() {
    abstract fun masarDao(): MasarDao

    companion object {
        private const val DB_NAME = "masar_media.db"

        fun create(context: Context): MasarDatabase =
            Room.databaseBuilder(context.applicationContext, MasarDatabase::class.java, DB_NAME)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
