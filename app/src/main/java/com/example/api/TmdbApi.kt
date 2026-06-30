package com.aistudio.kurdiptv.kpqmz.api

import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

// Free TMDB API Integration for rich movie/series metadata directly on-device
interface TmdbApi {
    @GET("3/search/multi")
    suspend fun searchContent(
        @Query("query") title: String,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbSearchResponse

    companion object {
        private const val BASE_URL = "https://api.themoviedb.org/"

        fun create(): TmdbApi {
            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
            return retrofit.create(TmdbApi::class.java)
        }
    }
}

data class TmdbSearchResponse(
    val page: Int,
    val results: List<TmdbResult>
)

data class TmdbResult(
    val id: Int,
    val title: String?,
    val name: String?,
    val poster_path: String?,
    val backdrop_path: String?,
    val overview: String?,
    val media_type: String
) {
    fun getPosterUrl(size: String = "w500"): String? {
        return poster_path?.let { "https://image.tmdb.org/t/p/$size$it" }
    }
}
