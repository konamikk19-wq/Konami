package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.models.CatalogMovie
import com.example.data.repository.Movie
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.PureBlack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    searchQuery: String,
    searchResults: List<Movie>,
    recentSearches: List<String>,
    topPicks: List<Movie>,
    onQueryChange: (String) -> Unit,
    onSearchTriggered: (String) -> Unit,
    onMovieClick: (String) -> Unit,
    onPlayClick: (String) -> Unit,
    onDeleteRecent: (String) -> Unit,
    onClearAllRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val genres = listOf("Action", "Sci-Fi", "Mystery", "Comedy", "Thriller", "Drama", "Teen")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .padding(top = 16.dp)
    ) {
        // 1. Sleek Search TextField Header
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { 
                onQueryChange(it)
                if (it.isNotBlank()) {
                    onSearchTriggered(it)
                }
            },
            placeholder = { Text("Search shows, movies, genres...", color = Color.White.copy(alpha = 0.5f)) },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = Color.LightGray) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search", tint = Color.LightGray)
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = NetflixRed,
                unfocusedBorderColor = Color.DarkGray,
                focusedContainerColor = Color(0xFF161616),
                unfocusedContainerColor = Color(0xFF161616)
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("search_text_input")
        )

        // 2. Horizontal Quick Filter Genre Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .testTag("genre_chips")
        ) {
            items(genres) { genre ->
                SuggestionChip(
                    onClick = {
                        onQueryChange(genre)
                        onSearchTriggered(genre)
                    },
                    label = { Text(genre, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = if (searchQuery == genre) NetflixRed else Color(0xFF1E1E1E),
                        labelColor = Color.White
                    ),
                    border = SuggestionChipDefaults.suggestionChipBorder(
                        enabled = true,
                        borderColor = if (searchQuery == genre) NetflixRed else Color.Transparent
                    )
                )
            }
        }

        // 3. Conditional Content Sections
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (searchQuery.isBlank()) {
                // --- SECTION: RECENT SEARCHES ---
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Searches",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Clear All",
                                color = NetflixRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable(onClick = onClearAllRecents)
                            )
                        }
                    }

                    items(recentSearches.take(5)) { query ->
                        RecentSearchRow(
                            query = query,
                            onClick = {
                                onQueryChange(query)
                                onSearchTriggered(query)
                            },
                            onDelete = { onDeleteRecent(query) }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }

                // --- SECTION: TOP SEARCHES (POPULAR PICKS) ---
                item {
                    Text(
                        text = "Top Searches Today",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 12.dp)
                    )
                }

                items(topPicks) { movie ->
                    PopularSearchItemRow(
                        movie = movie,
                        onRowClick = { onMovieClick(movie.catalog.id) },
                        onPlayClick = { onPlayClick(movie.catalog.id) }
                    )
                }

            } else {
                // --- SECTION: FILTERED RESULTS ---
                item {
                    Text(
                        text = "Movies & TV Shows",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 12.dp)
                    )
                }

                if (searchResults.isEmpty()) {
                    item {
                        EmptySearchResultsPlaceholder()
                    }
                } else {
                    items(searchResults) { movie ->
                        PopularSearchItemRow(
                            movie = movie,
                            onRowClick = { onMovieClick(movie.catalog.id) },
                            onPlayClick = { onPlayClick(movie.catalog.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecentSearchRow(
    query: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Search history",
            tint = Color.LightGray,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = query,
            color = Color.LightGray,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove search query",
                tint = Color.Gray,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun PopularSearchItemRow(
    movie: Movie,
    onRowClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("search_row_${movie.catalog.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail backdrop image
        Card(
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .width(110.dp)
                .height(65.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(movie.catalog.backdropUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "${movie.catalog.title} search thumbnail",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Title and Metadata segment
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = movie.catalog.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = movie.catalog.releaseYear.toString(),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "•",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp
                )
                Text(
                    text = movie.catalog.genres.firstOrNull() ?: "",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Large rounded play icon button (touch target >= 48dp)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(onClick = onPlayClick),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Immediate Play",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun EmptySearchResultsPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "Search empty",
            tint = Color.DarkGray,
            modifier = Modifier.size(54.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Oh, we don't have that title yet",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Try exploring general category gems like Action, Mystery, or Sci-Fi rows above!",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
