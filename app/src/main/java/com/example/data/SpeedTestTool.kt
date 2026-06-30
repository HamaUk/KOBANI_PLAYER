package com.aistudio.kurdiptv.kpqmz.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.system.measureTimeMillis

object SpeedTestTool {
    private val client = OkHttpClient()
    // A reliable URL with decent size to measure speed (e.g. 5MB-10MB payload)
    private const val TEST_URL = "https://speed.hetzner.de/100MB.bin" 

    suspend fun testSpeedMbps(): Double = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(TEST_URL).build()
            var bytesDownloaded = 0L
            val timeInMillis = measureTimeMillis {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw Exception("Failed")
                    val source = response.body?.source() ?: throw Exception("Empty")
                    val buffer = okio.Buffer()
                    // Download up to ~2MB to estimate speed without waiting too long
                    while (bytesDownloaded < 2_000_000) {
                        val read = source.read(buffer, 8192)
                        if (read == -1L) break
                        bytesDownloaded += read
                        buffer.clear()
                    }
                }
            }
            if (timeInMillis == 0L || bytesDownloaded == 0L) return@withContext 0.0
            
            // speed in Mbps = (bytes * 8) / (time_ms * 1000) = (bytes * 8) / (time_s * 1000000)
            val timeInSeconds = timeInMillis / 1000.0
            val bits = bytesDownloaded * 8
            val mbps = (bits / timeInSeconds) / 1_000_000.0
            mbps
        } catch (e: Exception) {
            -1.0
        }
    }
}
