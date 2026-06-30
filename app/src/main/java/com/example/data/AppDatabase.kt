package com.aistudio.kurdiptv.kpqmz.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Playlist::class, Channel::class, WatchHistory::class, Programme::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun iptvDao(): IptvDao
}
