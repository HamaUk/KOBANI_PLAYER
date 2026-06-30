package com.aistudio.kurdiptv.kpqmz.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val url: String? = null,
    val filePath: String? = null,
    val dateAdded: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "channels",
    foreignKeys = [
        ForeignKey(
            entity = Playlist::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class Channel(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playlistId: Int,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val groupTitle: String? = null,
    val epgId: String? = null,
    val isFavorite: Boolean = false,
    val isMovie: Boolean = false,
    val isSeries: Boolean = false
)

@Entity(
    tableName = "watch_history",
    foreignKeys = [
        ForeignKey(
            entity = Channel::class,
            parentColumns = ["id"],
            childColumns = ["channelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("channelId")]
)
data class WatchHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val channelId: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val progressMs: Long = 0,
    val durationMs: Long = 0
)

@Entity(
    tableName = "programmes",
    indices = [Index("channelName")]
)
data class Programme(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val channelName: String, // tvg-id or display name
    val title: String,
    val description: String? = null,
    val startTime: Long,
    val endTime: Long,
    val category: String? = null
)
