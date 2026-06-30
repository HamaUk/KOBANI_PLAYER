package com.aistudio.kurdiptv.kpqmz.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.kurdiptv.kpqmz.data.Channel
import com.aistudio.kurdiptv.kpqmz.data.IptvRepository
import com.aistudio.kurdiptv.kpqmz.data.Playlist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.InputStream
import android.content.SharedPreferences
import com.aistudio.kurdiptv.kpqmz.data.SpeedTestTool

class MainViewModel(
    private val repository: IptvRepository,
    private val prefs: SharedPreferences
) : ViewModel() {

    val playlists = repository.allPlaylists.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val favorites = repository.favorites.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val recentWatchHistory = repository.getRecentWatchHistory(15).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    
    val recentChannels = combine(recentWatchHistory, repository.allPlaylists) { history, _ -> 
        // Small hack: just trigger update when history changes. 
        // Fetch channels sequentially.
        history.mapNotNull { repository.getChannelById(it.channelId) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedPlaylistId = MutableStateFlow<Int?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<String?>(null)
    
    // New filtering states
    private val _selectedType = MutableStateFlow<String?>(null) // "All", "Live", "Movies", "Series"
    private val _sortOrder = MutableStateFlow("Default") // "Default", "A-Z", "Z-A"

    val selectedPlaylistId: StateFlow<Int?> = _selectedPlaylistId
    val searchQuery: StateFlow<String> = _searchQuery
    val selectedCategory: StateFlow<String?> = _selectedCategory
    val selectedType: StateFlow<String?> = _selectedType
    val sortOrder: StateFlow<String> = _sortOrder

    // Settings States
    val bufferSize = MutableStateFlow(32) // Default 32MB
    
    val currentTheme = MutableStateFlow(com.example.ui.theme.ThemeType.DEFAULT_DARK)
    
    fun updateTheme(themeType: com.example.ui.theme.ThemeType) {
        currentTheme.value = themeType
    }
    val networkSpeedMbps = MutableStateFlow<Double?>(null)
    val isTestingSpeed = MutableStateFlow(false)

    private val _channels = MutableStateFlow<List<Channel>>(emptyList())
    
    val filteredChannels = combine(_channels, _searchQuery, _selectedCategory, _selectedType, _sortOrder) { channels, query, category, type, sort ->
        val filtered = channels.filter { channel ->
            val matchesQuery = channel.name.contains(query, ignoreCase = true) || (channel.groupTitle?.contains(query, ignoreCase = true) == true)
            val matchesCategory = category == null || channel.groupTitle == category
            val matchesType = when (type) {
                "Movies" -> channel.isMovie
                "Series" -> channel.isSeries
                "Live" -> !channel.isMovie && !channel.isSeries
                else -> true
            }
            matchesQuery && matchesCategory && matchesType
        }
        
        when (sort) {
            "A-Z" -> filtered.sortedBy { it.name.lowercase() }
            "Z-A" -> filtered.sortedByDescending { it.name.lowercase() }
            else -> filtered
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories = MutableStateFlow<List<String>>(emptyList())
    
    val isLoading = MutableStateFlow(false)
    val errorMessage = MutableStateFlow<String?>(null)

    fun runSpeedTest() {
        if (isTestingSpeed.value) return
        viewModelScope.launch {
            isTestingSpeed.value = true
            val speed = SpeedTestTool.testSpeedMbps()
            networkSpeedMbps.value = speed
            isTestingSpeed.value = false
        }
    }

    fun setBufferSize(sizeMb: Int) {
        bufferSize.value = sizeMb
    }

    fun selectPlaylist(id: Int?) {
        _selectedPlaylistId.value = id
        _selectedCategory.value = null
        if (id != null) {
            viewModelScope.launch {
                repository.getChannelsForPlaylist(id).collect {
                    _channels.value = it
                }
            }
            viewModelScope.launch {
                repository.getCategoriesForPlaylist(id).collect {
                    categories.value = it
                }
            }
        } else {
            _channels.value = emptyList()
            categories.value = emptyList()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun selectType(type: String?) {
        _selectedType.value = type
    }
    
    fun setSortOrder(order: String) {
        _sortOrder.value = order
    }

    fun addPlaylistUrl(name: String, url: String) {
        viewModelScope.launch {
            isLoading.value = true
            val result = repository.addPlaylistFromUrl(name, url)
            isLoading.value = false
            if (result.isFailure) {
                errorMessage.value = result.exceptionOrNull()?.message ?: "هەڵە ڕوویدا"
            }
        }
    }

    fun addPlaylistFile(name: String, uri: android.net.Uri, context: android.content.Context) {
        viewModelScope.launch {
            isLoading.value = true
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                if (inputStream != null) {
                    val result = repository.addPlaylistFromStream(name, inputStream)
                    if (result.isFailure) {
                        errorMessage.value = result.exceptionOrNull()?.message ?: "هەڵە ڕوویدا"
                    }
                } else {
                    errorMessage.value = "Failed to open file"
                }
            } catch (e: Exception) {
                errorMessage.value = e.message ?: "Error opening file"
            } finally {
                isLoading.value = false
            }
        }
    }

    fun deletePlaylist(id: Int) {
        viewModelScope.launch {
            repository.deletePlaylist(id)
            if (_selectedPlaylistId.value == id) {
                selectPlaylist(null)
            }
        }
    }

    fun toggleFavorite(channel: Channel) {
        viewModelScope.launch {
            repository.toggleFavorite(channel.id, !channel.isFavorite)
        }
    }

    suspend fun getChannelById(id: Int): Channel? {
        return repository.getChannelById(id)
    }
    
    fun getChannelsForPlaylist(playlistId: Int): Flow<List<Channel>> {
        return repository.getChannelsForPlaylist(playlistId)
    }
    
    fun addWatchHistory(channelId: Int) {
        viewModelScope.launch {
            val history = com.aistudio.kurdiptv.kpqmz.data.WatchHistory(channelId = channelId)
            repository.addWatchHistory(history)
        }
    }

    // Parental Controls
    val parentalPin = MutableStateFlow(prefs.getString("parental_pin", null))
    
    fun setParentalPin(pin: String?) {
        prefs.edit().putString("parental_pin", pin).apply()
        parentalPin.value = pin
    }

    fun isAdultChannel(channel: com.aistudio.kurdiptv.kpqmz.data.Channel): Boolean {
        val name = channel.name.lowercase()
        val group = channel.groupTitle?.lowercase() ?: ""
        return name.contains("adult") || name.contains("18+") || name.contains("xxx") ||
               group.contains("adult") || group.contains("18+") || group.contains("xxx")
    }

    fun clearError() {
        errorMessage.value = null
    }
}
