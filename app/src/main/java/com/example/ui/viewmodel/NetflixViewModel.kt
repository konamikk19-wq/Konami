package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiClient
import com.example.data.database.AppDatabase
import com.example.data.repository.Movie
import com.example.data.repository.MovieRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class Screen {
    object Home : Screen()
    object Search : Screen()
    object AIOracle : Screen()
    object MyList : Screen()
    data class Details(val movieId: String) : Screen()
    data class Player(val movieId: String) : Screen()
}

/**
 * Message history model for our interactive AI recommendations screen.
 */
data class ChatMessage(
    val message: String,
    val isUser: Boolean,
    val recommendedMovies: List<Movie> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

data class NetflixUiState(
    val allMovies: List<Movie> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<Movie> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val currentScreen: Screen = Screen.Home,
    val navigationStack: List<Screen> = listOf(Screen.Home),
    val chatHistory: List<ChatMessage> = listOf(
        ChatMessage(
            message = "Welcome to CineStream AI Oracle! Ask me anything like: 'I want a mind-bending thriller' or 'Spooky show with teenagers'",
            isUser = false
        )
    ),
    val chatLoading: Boolean = false
)

class NetflixViewModel(private val repository: MovieRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    private val _navigationStack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                message = "Welcome to CineStream AI Oracle Special! Describe your mood, tell me what genres you like, and I will recommend actual streaming blockbusters.",
                isUser = false
            )
        )
    )
    private val _chatLoading = MutableStateFlow(false)

    // Merge streams into one unified UI state
    val uiState: StateFlow<NetflixUiState> = combine(
        repository.allMoviesFlow,
        _searchQuery,
        repository.getRecentSearches(),
        _currentScreen,
        _navigationStack,
        _chatHistory,
        _chatLoading
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val movies = flows[0] as List<Movie>
        val query = flows[1] as String
        @Suppress("UNCHECKED_CAST")
        val recent = flows[2] as List<String>
        val screen = flows[3] as Screen
        @Suppress("UNCHECKED_CAST")
        val stack = flows[4] as List<Screen>
        @Suppress("UNCHECKED_CAST")
        val chat = flows[5] as List<ChatMessage>
        val chatLoading = flows[6] as Boolean

        val filtered = if (query.isBlank()) {
            emptyList()
        } else {
            movies.filter { movie ->
                movie.catalog.title.lowercase().contains(query.lowercase()) ||
                movie.catalog.genres.any { it.lowercase().contains(query.lowercase()) } ||
                movie.catalog.description.lowercase().contains(query.lowercase())
            }
        }

        NetflixUiState(
            allMovies = movies,
            searchQuery = query,
            searchResults = filtered,
            recentSearches = recent,
            currentScreen = screen,
            navigationStack = stack,
            chatHistory = chat,
            chatLoading = chatLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NetflixUiState()
    )

    // Navigation Methods
    fun navigateTo(screen: Screen) {
        val currentStack = _navigationStack.value.toMutableList()
        // Prevent duplicate consecutive entries to keep stack clean
        if (currentStack.lastOrNull() != screen) {
            currentStack.add(screen)
            _navigationStack.value = currentStack
            _currentScreen.value = screen
        }
    }

    fun goBack() {
        val currentStack = _navigationStack.value.toMutableList()
        if (currentStack.size > 1) {
            currentStack.removeAt(currentStack.size - 1)
            _navigationStack.value = currentStack
            _currentScreen.value = currentStack.last()
        }
    }

    fun setQuery(query: String) {
        _searchQuery.value = query
    }

    // Media Logic Calls
    fun toggleWatchlist(movieId: String) {
        viewModelScope.launch {
            repository.toggleWatchlist(movieId)
        }
    }

    fun updateWatchProgress(movieId: String, progress: Float) {
        viewModelScope.launch {
            repository.updateWatchProgress(movieId, progress)
        }
    }

    fun setReaction(movieId: String, isLiked: Boolean?) {
        viewModelScope.launch {
            repository.setReaction(movieId, isLiked)
        }
    }

    fun addRecentSearch(query: String) {
        viewModelScope.launch {
            repository.addSearchQuery(query)
        }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch {
            repository.deleteSearchQuery(query)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            repository.clearSearchHistory()
        }
    }

    // Interactive AI chat methods
    fun sendChatMessage(prompt: String) {
        if (prompt.isBlank()) return

        // Append user's chat message
        val userMsg = ChatMessage(message = prompt, isUser = true)
        _chatHistory.value = _chatHistory.value + userMsg
        _chatLoading.value = true

        viewModelScope.launch {
            try {
                // Fetch recommended IDs and dynamic descriptive response from Gemini API helper
                val apiResponse = GeminiClient.getRecommendations(prompt)
                
                // Save recent search history from keywords too if relevant to populate DB
                repository.addSearchQuery("AI Option: $prompt")

                // Match recommended titles from our running movies list
                val allMoviesList = uiState.value.allMovies
                val matchingMovies = allMoviesList.filter { movie ->
                    apiResponse.recommendedMovieIds.contains(movie.catalog.id)
                }

                // Append assistant recommendation response
                val assistantMsg = ChatMessage(
                    message = apiResponse.explanationMessage,
                    isUser = false,
                    recommendedMovies = matchingMovies
                )
                _chatHistory.value = _chatHistory.value + assistantMsg
            } catch (e: Exception) {
                _chatHistory.value = _chatHistory.value + ChatMessage(
                    message = "I hit a snag searching CineStream catalogs. Let's try specifying different styles!",
                    isUser = false
                )
            } finally {
                _chatLoading.value = false
            }
        }
    }

    fun clearChat() {
        _chatHistory.value = listOf(
            ChatMessage(
                message = "History cleared. Describe what genres, atmospheres, or plot lines you're hunting for and I'll find them within CineStream database!",
                isUser = false
            )
        )
    }
}
