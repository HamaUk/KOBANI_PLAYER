package com.aistudio.kurdiptv.kpqmz.data

import java.io.InputStream
import java.io.BufferedReader
import java.io.InputStreamReader

object M3uParser {
    fun parse(inputStream: InputStream, playlistId: Int): List<Channel> {
        val channels = mutableListOf<Channel>()
        val reader = BufferedReader(InputStreamReader(inputStream))
        var line = reader.readLine()
        
        var currentName = "Unknown Channel"
        var currentLogo: String? = null
        var currentGroup: String? = null
        var currentEpgId: String? = null
        
        while (line != null) {
            line = line.trim()
            if (line.startsWith("#EXTINF:")) {
                // Parse properties
                if (line.contains("tvg-name=\"")) {
                    currentName = extractAttribute(line, "tvg-name=\"") ?: currentName
                }
                if (line.contains("tvg-logo=\"")) {
                    currentLogo = extractAttribute(line, "tvg-logo=\"")
                }
                if (line.contains("group-title=\"")) {
                    currentGroup = extractAttribute(line, "group-title=\"")
                }
                if (line.contains("tvg-id=\"")) {
                    currentEpgId = extractAttribute(line, "tvg-id=\"")
                }
                
                // Fallback for name if tvg-name is missing but comma is present
                val commaIndex = line.lastIndexOf(',')
                if (commaIndex != -1 && commaIndex < line.length - 1) {
                    val fallbackName = line.substring(commaIndex + 1).trim()
                    if (fallbackName.isNotEmpty() && !line.contains("tvg-name=\"")) {
                        currentName = fallbackName
                    }
                }
            } else if (line.isNotEmpty() && !line.startsWith("#")) {
                // It's a URL
                val isMovie = currentGroup?.contains("movie", ignoreCase = true) ?: false || currentName.contains("movie", ignoreCase = true)
                val isSeries = currentGroup?.contains("series", ignoreCase = true) ?: false || currentName.contains("series", ignoreCase = true)
                
                channels.add(
                    Channel(
                        playlistId = playlistId,
                        name = currentName,
                        streamUrl = line,
                        logoUrl = currentLogo,
                        groupTitle = currentGroup,
                        epgId = currentEpgId,
                        isMovie = isMovie,
                        isSeries = isSeries
                    )
                )
                // Reset
                currentName = "Unknown Channel"
                currentLogo = null
                currentGroup = null
                currentEpgId = null
            }
            line = reader.readLine()
        }
        reader.close()
        
        // Smart Deduplication and Grouping
        val uniqueChannels = mutableMapOf<String, Channel>()
        for (channel in channels) {
            var refinedGroup = channel.groupTitle
            if (refinedGroup.isNullOrBlank()) {
                val nameLower = channel.name.lowercase()
                refinedGroup = when {
                    nameLower.contains("sport") || nameLower.contains("espn") || nameLower.contains("bein") -> "Sports"
                    nameLower.contains("news") || nameLower.contains("cnn") || nameLower.contains("bbc") || nameLower.contains("al jazeera") -> "News"
                    nameLower.contains("kids") || nameLower.contains("cartoon") || nameLower.contains("disney") -> "Kids"
                    channel.isMovie -> "Movies"
                    channel.isSeries -> "Series"
                    else -> "General"
                }
            }
            // Deduplicate by stream URL to remove redundant entries
            if (!uniqueChannels.containsKey(channel.streamUrl)) {
                uniqueChannels[channel.streamUrl] = channel.copy(groupTitle = refinedGroup)
            }
        }
        
        return uniqueChannels.values.toList()
    }

    private fun extractAttribute(line: String, attr: String): String? {
        val startIndex = line.indexOf(attr)
        if (startIndex == -1) return null
        val startQuote = startIndex + attr.length
        val endQuote = line.indexOf("\"", startQuote)
        if (endQuote == -1) return null
        return line.substring(startQuote, endQuote)
    }
}
