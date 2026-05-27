package com.example.data.repository

import com.example.data.database.MovieDao
import com.example.data.database.MovieStateEntity
import com.example.data.database.SearchQueryEntity
import com.example.data.models.CatalogMovie
import com.example.data.models.MovieCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Movie(
    val catalog: CatalogMovie,
    val isInWatchlist: Boolean = false,
    val watchProgress: Float = 0f, // 0 to 1.0f
    val lastWatchedTime: Long = 0L,
    val isLiked: Boolean? = null
)

class MovieRepository(private val movieDao: MovieDao) {

    val allMoviesFlow: Flow<List<Movie>> = movieDao.getAllMovieStates().map { databaseStates ->
        val stateMap = databaseStates.associateBy { it.id }
        MovieCatalog.movies.map { catalogMovie ->
            val liveState = stateMap[catalogMovie.id]
            Movie(
                catalog = catalogMovie,
                isInWatchlist = liveState?.isInWatchlist ?: false,
                watchProgress = liveState?.watchProgress ?: 0f,
                lastWatchedTime = liveState?.lastWatchedTime ?: 0L,
                isLiked = liveState?.isLiked
            )
        }
    }

    suspend fun getMovieState(movieId: String): MovieStateEntity {
        return movieDao.getMovieState(movieId) ?: MovieStateEntity(id = movieId)
    }

    suspend fun toggleWatchlist(movieId: String) {
        val currentState = getMovieState(movieId)
        val updated = currentState.copy(isInWatchlist = !currentState.isInWatchlist)
        movieDao.insertMovieState(updated)
    }

    suspend fun updateWatchProgress(movieId: String, progress: Float) {
        val currentState = getMovieState(movieId)
        val updated = currentState.copy(
            watchProgress = progress,
            lastWatchedTime = if (progress > 0) System.currentTimeMillis() else currentState.lastWatchedTime
        )
        movieDao.insertMovieState(updated)
    }

    suspend fun setReaction(movieId: String, isLiked: Boolean?) {
        val currentState = getMovieState(movieId)
        val updated = currentState.copy(isLiked = isLiked)
        movieDao.insertMovieState(updated)
    }

    fun getRecentSearches(): Flow<List<String>> {
        return movieDao.getRecentSearches().map { entities ->
            entities.map { it.query }
        }
    }

    suspend fun addSearchQuery(query: String) {
        if (query.isNotBlank()) {
            movieDao.insertSearchQuery(SearchQueryEntity(query = query.trim()))
        }
    }

    suspend fun deleteSearchQuery(query: String) {
        movieDao.deleteSearchQuery(query)
    }

    suspend fun clearSearchHistory() {
        movieDao.clearAllRecentSearches()
    }
}
