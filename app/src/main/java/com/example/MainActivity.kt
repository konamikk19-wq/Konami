package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.database.AppDatabase
import com.example.data.repository.MovieRepository
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.PureBlack
import com.example.ui.viewmodel.NetflixUiState
import com.example.ui.viewmodel.NetflixViewModel
import com.example.ui.viewmodel.Screen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Supports edge-to-edge drawing under system notch and gestures
        enableEdgeToEdge()

        // Room db and repository constructor dependencies (simple constructor injection)
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = MovieRepository(database.movieDao())

        setContent {
            // Instantiate the central ViewModel utilizing standard Factory setup
            val viewModel: NetflixViewModel = remember {
                ViewModelProvider(this, object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return NetflixViewModel(repository) as T
                    }
                })[NetflixViewModel::class.java]
            }

            val uiState by viewModel.uiState.collectAsState()

            MyApplicationTheme {
                MainContentCoordinator(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
fun MainContentCoordinator(
    uiState: NetflixUiState,
    viewModel: NetflixViewModel
) {
    val currentScreen = uiState.currentScreen

    // Handle system back gesture actions gracefully back down the screen stack
    BackHandler(enabled = uiState.navigationStack.size > 1) {
        viewModel.goBack()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Hide bottom rail for full screen detail and video streaming states
            if (currentScreen !is Screen.Details && currentScreen !is Screen.Player) {
                NetflixBottomBar(
                    currentScreen = currentScreen,
                    onNavigate = { screen ->
                        viewModel.navigateTo(screen)
                    }
                )
            }
        },
        containerColor = PureBlack
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack)
        ) {
            // Screen Coordinator with smooth transition animations
            when (currentScreen) {
                is Screen.Home -> {
                    HomeScreen(
                        movies = uiState.allMovies,
                        onMovieClick = { movieId -> viewModel.navigateTo(Screen.Details(movieId)) },
                        onPlayClick = { movieId -> viewModel.navigateTo(Screen.Player(movieId)) },
                        onToggleWatchlist = { movieId -> viewModel.toggleWatchlist(movieId) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    )
                }
                is Screen.Search -> {
                    // Collect up to 4 popular movies to list as top choices during empty search queries
                    val topChoices = uiState.allMovies.filter { it.catalog.isPopular }.take(4)

                    SearchScreen(
                        searchQuery = uiState.searchQuery,
                        searchResults = uiState.searchResults,
                        recentSearches = uiState.recentSearches,
                        topPicks = topChoices,
                        onQueryChange = { query -> viewModel.setQuery(query) },
                        onSearchTriggered = { query -> viewModel.addRecentSearch(query) },
                        onMovieClick = { movieId -> viewModel.navigateTo(Screen.Details(movieId)) },
                        onPlayClick = { movieId -> viewModel.navigateTo(Screen.Player(movieId)) },
                        onDeleteRecent = { query -> viewModel.deleteRecentSearch(query) },
                        onClearAllRecents = { viewModel.clearRecentSearches() },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    )
                }
                is Screen.AIOracle -> {
                    AIOracleScreen(
                        chatHistory = uiState.chatHistory,
                        chatLoading = uiState.chatLoading,
                        onSendMessage = { query -> viewModel.sendChatMessage(query) },
                        onClearChatHistory = { viewModel.clearChat() },
                        onMovieClick = { movieId -> viewModel.navigateTo(Screen.Details(movieId)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    )
                }
                is Screen.MyList -> {
                    val watchlist = uiState.allMovies.filter { it.isInWatchlist }

                    MyListScreen(
                        watchlistMovies = watchlist,
                        onMovieClick = { movieId -> viewModel.navigateTo(Screen.Details(movieId)) },
                        onRemoveFromWatchlist = { movieId -> viewModel.toggleWatchlist(movieId) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    )
                }
                is Screen.Details -> {
                    val matchingMovie = uiState.allMovies.find { it.catalog.id == currentScreen.movieId }
                    if (matchingMovie != null) {
                        DetailsScreen(
                            movie = matchingMovie,
                            allMovies = uiState.allMovies,
                            onBackClick = { viewModel.goBack() },
                            onPlayClick = { movieId -> viewModel.navigateTo(Screen.Player(movieId)) },
                            onToggleWatchlist = { movieId -> viewModel.toggleWatchlist(movieId) },
                            onLikeClick = { movieId, reaction -> viewModel.setReaction(movieId, reaction) },
                            onMovieClick = { movieId -> viewModel.navigateTo(Screen.Details(movieId)) },
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        )
                    } else {
                        // Fallback in case of invalid navigation state
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Movie not found", color = Color.White)
                        }
                    }
                }
                is Screen.Player -> {
                    val matchingMovie = uiState.allMovies.find { it.catalog.id == currentScreen.movieId }
                    if (matchingMovie != null) {
                        PlayerScreen(
                            movie = matchingMovie,
                            onClosePlayer = { finalProgress ->
                                viewModel.updateWatchProgress(matchingMovie.catalog.id, finalProgress)
                                viewModel.goBack()
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Movie catalog error", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NetflixBottomBar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit
) {
    NavigationBar(
        containerColor = Color(0xFF121212),
        contentColor = Color.LightGray,
        tonalElevation = 8.dp,
        windowInsets = WindowInsets.navigationBars,
        modifier = Modifier.testTag("netflix_navigation_bar")
    ) {
        // Tab 1: Home
        NavigationBarItem(
            selected = currentScreen is Screen.Home,
            onClick = { onNavigate(Screen.Home) },
            icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Home icon") },
            label = { Text("Home", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NetflixRed,
                selectedTextColor = NetflixRed,
                indicatorColor = Color.White.copy(alpha = 0.05f),
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            ),
            modifier = Modifier.testTag("nav_home_tab")
        )

        // Tab 2: Search
        NavigationBarItem(
            selected = currentScreen is Screen.Search,
            onClick = { onNavigate(Screen.Search) },
            icon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search icon") },
            label = { Text("Search", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NetflixRed,
                selectedTextColor = NetflixRed,
                indicatorColor = Color.White.copy(alpha = 0.05f),
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            ),
            modifier = Modifier.testTag("nav_search_tab")
        )

        // Tab 3: AI Oracle
        NavigationBarItem(
            selected = currentScreen is Screen.AIOracle,
            onClick = { onNavigate(Screen.AIOracle) },
            icon = { Icon(imageVector = Icons.Default.Star, contentDescription = "AI Oracle icon") },
            label = { Text("AI Oracle", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NetflixRed,
                selectedTextColor = NetflixRed,
                indicatorColor = Color.White.copy(alpha = 0.05f),
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            ),
            modifier = Modifier.testTag("nav_oracle_tab")
        )

        // Tab 4: My List
        NavigationBarItem(
            selected = currentScreen is Screen.MyList,
            onClick = { onNavigate(Screen.MyList) },
            icon = { Icon(imageVector = Icons.Default.List, contentDescription = "My List icon") },
            label = { Text("My List", fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NetflixRed,
                selectedTextColor = NetflixRed,
                indicatorColor = Color.White.copy(alpha = 0.05f),
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            ),
            modifier = Modifier.testTag("nav_watchlist_tab")
        )
    }
}
