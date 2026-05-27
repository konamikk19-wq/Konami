package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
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

@Composable
fun HomeScreen(
    movies: List<Movie>,
    onMovieClick: (String) -> Unit,
    onPlayClick: (String) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Pick first trending movie for the Spotlight Hero Banner
    val heroMovie = movies.firstOrNull { it.catalog.id == "stranger_things" } ?: movies.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        // 1. Hero Spotlight Banner
        if (heroMovie != null) {
            item {
                SpotlightHeroBanner(
                    movie = heroMovie,
                    onInfoClick = { onMovieClick(heroMovie.catalog.id) },
                    onPlayClick = { onPlayClick(heroMovie.catalog.id) },
                    onToggleWatchlist = { onToggleWatchlist(heroMovie.catalog.id) }
                )
            }
        }

        // 2. Continue Watching (Conditional)
        val continueWatchingList = movies.filter { it.watchProgress > 0f && it.watchProgress < 0.98f }
        if (continueWatchingList.isNotEmpty()) {
            item {
                CategoryHeader(title = "Continue Watching")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(continueWatchingList) { movie ->
                        ContinueWatchingCard(
                            movie = movie,
                            onCardClick = { onMovieClick(movie.catalog.id) },
                            onResumeClick = { onPlayClick(movie.catalog.id) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 3. Trending Now List
        val trendingMovies = movies.filter { it.catalog.isTrending }
        if (trendingMovies.isNotEmpty()) {
            item {
                CategoryHeader(title = "Trending Now")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trendingMovies) { movie ->
                        StandardMovieCard(
                            movie = movie,
                            onCardClick = { onMovieClick(movie.catalog.id) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 4. Top 10 in Your Country List with large ranked badges
        val topTenMovies = movies.filter { it.catalog.topTenRank != null }.sortedBy { it.catalog.topTenRank }
        if (topTenMovies.isNotEmpty()) {
            item {
                CategoryHeader(title = "Top 10 in Your Country Today")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(topTenMovies) { movie ->
                        TopTenMovieCard(
                            movie = movie,
                            onCardClick = { onMovieClick(movie.catalog.id) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 5. Sci-Fi & Adventure or Custom genre rows
        val sciFiMovies = movies.filter { it.catalog.genres.contains("Sci-Fi") }
        if (sciFiMovies.isNotEmpty()) {
            item {
                CategoryHeader(title = "Mind-Bending Science Fiction")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sciFiMovies) { movie ->
                        StandardMovieCard(
                            movie = movie,
                            onCardClick = { onMovieClick(movie.catalog.id) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 6. Popular on CineStream
        val popularMovies = movies.filter { it.catalog.isPopular }
        if (popularMovies.isNotEmpty()) {
            item {
                CategoryHeader(title = "Award-Winning Fan Favorites")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(popularMovies) { movie ->
                        StandardMovieCard(
                            movie = movie,
                            onCardClick = { onMovieClick(movie.catalog.id) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun SpotlightHeroBanner(
    movie: Movie,
    onInfoClick: () -> Unit,
    onPlayClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(490.dp)
    ) {
        // Spotlight Poster Backdrop
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(movie.catalog.backdropUrl)
                .crossfade(true)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .build(),
            contentDescription = "Spotlight movie backdrop",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Gradient Vignette Overlays to blend with pure black and make elements legible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.1f),
                            PureBlack
                        ),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                )
        )

        // Title and Control contents
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Signature Original Badge
            if (movie.catalog.isOriginal) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = "N",
                        color = NetflixRed,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Text(
                        text = "O R I G I N A L",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }
            }

            // Big Bold Cinematic Display Title with Shadow
            Text(
                text = movie.catalog.title,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                lineHeight = 36.sp,
                style = MaterialTheme.typography.headlineLarge.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.9f),
                        offset = Offset(2f, 4f),
                        blurRadius = 8f
                    )
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Genre Dots Row
            Text(
                text = movie.catalog.genres.joinToString("  •  "),
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Dynamic Action Button row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. My List Toggle
                IconButtonWithLabel(
                    icon = if (movie.isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                    label = "My List",
                    onClick = onToggleWatchlist,
                    tint = if (movie.isInWatchlist) NetflixRed else Color.White,
                    modifier = Modifier.testTag("watchlist_hero_toggle")
                )

                // 2. Play Button (Action pill)
                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = PureBlack
                    ),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("play_hero_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Play",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                // 3. Info Trigger Component
                IconButtonWithLabel(
                    icon = Icons.Default.Info,
                    label = "Info",
                    onClick = onInfoClick,
                    modifier = Modifier.testTag("info_hero_button")
                )
            }
        }
    }
}

@Composable
fun CategoryHeader(title: String) {
    Text(
        text = title,
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .padding(start = 16.dp, top = 20.dp, bottom = 10.dp)
            .fillMaxWidth()
    )
}

@Composable
fun StandardMovieCard(
    movie: Movie,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.DarkGray),
        modifier = modifier
            .width(110.dp)
            .height(165.dp)
            .clickable(onClick = onCardClick)
            .testTag("movie_card_${movie.catalog.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(movie.catalog.posterUrl)
                    .crossfade(true)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .build(),
                contentDescription = "${movie.catalog.title} poster",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Subtle Netflix Original Red Tag In Corner
            if (movie.catalog.isOriginal) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(18.dp)
                        .background(Color.Black.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "N",
                        color = NetflixRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun TopTenMovieCard(
    movie: Movie,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rank = movie.catalog.topTenRank ?: 1
    Box(
        modifier = modifier
            .width(140.dp)
            .height(165.dp)
            .clickable(onClick = onCardClick)
            .testTag("topten_card_${movie.catalog.id}")
    ) {
        // Background Movie Poster Card (offset to the right)
        Card(
            shape = RoundedCornerShape(6.dp),
            colors = CardDefaults.cardColors(containerColor = Color.DarkGray),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(105.dp)
                .fillMaxHeight()
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(movie.catalog.posterUrl)
                    .crossfade(true)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .build(),
                contentDescription = "${movie.catalog.title} poster",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        // Extremely massive styled number badge on the custom left overlay
        Text(
            text = rank.toString(),
            color = PureBlack,
            fontSize = 100.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(y = 12.dp),
            // Draw a stroke using standard shadows
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 110.sp,
                fontWeight = FontWeight.Black,
                color = PureBlack,
                shadow = Shadow(
                    color = Color.White,
                    offset = Offset(0f, 0f),
                    blurRadius = 15f
                )
            )
        )
    }
}

@Composable
fun ContinueWatchingCard(
    movie: Movie,
    onCardClick: () -> Unit,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1F1F)),
        modifier = modifier
            .width(180.dp)
            .height(145.dp)
            .testTag("continue_card_${movie.catalog.id}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Video Thumbnail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(105.dp)
                    .clickable(onClick = onCardClick)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(movie.catalog.backdropUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "${movie.catalog.title} progress thumbnail",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Large Play button in center
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(42.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        .clickable(onClick = onResumeClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Resume play",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Netflix Red progress bar along thumbnail bottom boundary
                LinearProgressIndicator(
                    progress = { movie.watchProgress },
                    color = NetflixRed,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }

            // Bottom metadata bar (Title and Actions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = movie.catalog.title,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${(movie.watchProgress * 100).toInt()}% watched",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Show details",
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onCardClick)
                )
            }
        }
    }
}

@Composable
fun IconButtonWithLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
