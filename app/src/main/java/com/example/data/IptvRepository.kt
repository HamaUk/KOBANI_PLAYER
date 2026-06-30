package com.aistudio.kurdiptv.kpqmz.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.InputStream

class IptvRepository(
    private val dao: IptvDao,
    private val client: OkHttpClient = OkHttpClient()
) {
    val allPlaylists = dao.getAllPlaylists()
    val favorites = dao.getFavorites()

    suspend fun getChannelById(id: Int): Channel? = withContext(Dispatchers.IO) {
        dao.getChannelById(id)
    }

    suspend fun addPlaylistFromUrl(name: String, url: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val playlistId = dao.insertPlaylist(Playlist(name = name, url = url)).toInt()
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) throw Exception("Network error")
            
            val inputStream = response.body?.byteStream() ?: throw Exception("Empty body")
            val channels = M3uParser.parse(inputStream, playlistId)
            dao.insertChannels(channels)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addPlaylistFromStream(name: String, inputStream: InputStream): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val playlistId = dao.insertPlaylist(Playlist(name = name, filePath = "local")).toInt()
            val channels = inputStream.use { M3uParser.parse(it, playlistId) }
            dao.insertChannels(channels)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun deletePlaylist(id: Int) = withContext(Dispatchers.IO) {
        dao.deletePlaylist(id)
    }

    fun getChannelsForPlaylist(id: Int): Flow<List<Channel>> = dao.getChannelsForPlaylist(id)
    
    fun getCategoriesForPlaylist(id: Int): Flow<List<String>> = dao.getCategoriesForPlaylist(id)

    suspend fun toggleFavorite(id: Int, isFav: Boolean) = withContext(Dispatchers.IO) {
        dao.updateFavoriteStatus(id, isFav)
    }

    suspend fun addWatchHistory(history: WatchHistory) = withContext(Dispatchers.IO) {
        dao.insertWatchHistory(history)
    }

    fun getRecentWatchHistory(limit: Int = 20): Flow<List<WatchHistory>> = dao.getRecentWatchHistory(limit)

    suspend fun parseAndSaveXmltv(inputStream: InputStream): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val parser = XmltvParser()
            val programmes = parser.parse(inputStream)
            dao.clearProgrammes()
            dao.insertProgrammes(programmes)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getProgrammesForChannel(channelName: String): Flow<List<Programme>> {
        val currentMs = System.currentTimeMillis()
        return dao.getProgrammesForChannel(channelName, currentMs)
    }
}
