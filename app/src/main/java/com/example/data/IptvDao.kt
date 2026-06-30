package com.aistudio.kurdiptv.kpqmz.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDao {
    @Query("SELECT * FROM playlists ORDER BY dateAdded DESC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<Channel>)

    @Query("SELECT * FROM channels WHERE id = :id")
    suspend fun getChannelById(id: Int): Channel?

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId")
    fun getChannelsForPlaylist(playlistId: Int): Flow<List<Channel>>
    
    @Query("SELECT DISTINCT groupTitle FROM channels WHERE playlistId = :playlistId AND groupTitle IS NOT NULL")
    fun getCategoriesForPlaylist(playlistId: Int): Flow<List<String>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1")
    fun getFavorites(): Flow<List<Channel>>

    @Update
    suspend fun updateChannel(channel: Channel)

    @Query("UPDATE channels SET isFavorite = :isFav WHERE id = :id")
    suspend fun updateFavoriteStatus(id: Int, isFav: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchHistory(history: WatchHistory)

    @Query("SELECT * FROM watch_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentWatchHistory(limit: Int): Flow<List<WatchHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgrammes(programmes: List<Programme>)

    @Query("SELECT * FROM programmes WHERE channelName = :channelName AND endTime > :currentTime ORDER BY startTime ASC")
    fun getProgrammesForChannel(channelName: String, currentTime: Long): Flow<List<Programme>>

    @Query("DELETE FROM programmes")
    suspend fun clearProgrammes()
}
