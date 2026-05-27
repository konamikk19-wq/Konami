package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
fun DetailsScreen(
    movie: Movie,
    allMovies: List<Movie>,
    onBackClick: () -> Unit,
    onPlayClick: (String) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onLikeClick: (String, Boolean?) -> Unit,
    onMovieClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Collect 4 similar recommended titles based on matching genres for the discovery panel
    val similarMovies = allMovies
        .filter { it.catalog.id != movie.catalog.id }
        .filter { other ->
            other.catalog.genres.any { movie.catalog.genres.contains(it) }
        }
        .take(4)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
    ) {
        // 1. Backing Poster backdrop with floating header controls
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(movie.catalog.backdropUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "Movie details backdrop",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Dynamic vignette brushing
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.6f),
                                Color.Transparent,
                                PureBlack.copy(alpha = 0.85f),
                                PureBlack
                            )
                        )
                    )
                )

            // Back Arrow Button
            IconButton(
                onClick = onBackClick,
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .testTag("details_back")
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }

        // 2. Primary Metadata Details Column
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // N Series Indicator Badge
            if (movie.catalog.isOriginal) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "N",
                        color = NetflixRed,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Text(
                        text = "F I L M" ,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }
            }

            // Big Bold Movie Title
            Text(
                text = movie.catalog.title,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // Match percent, Release Year, Maturity, Duration specs
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                // Thumbs % Match Score (glowing green!)
                Text(
                    text = "${movie.catalog.matchPercentage}% Match",
                    color = Color(0xFF46D369),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = movie.catalog.releaseYear.toString(),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                // Rating Badge
                BadgeRating(rating = movie.catalog.maturityRating)

                Text(
                    text = movie.catalog.duration,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                // High Definition Tag
                Box(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "HD",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // --- MAIN ACTION PILL CONTROLS ---

            // Play Button (Super vibrant Netflix Red)
            Button(
                onClick = { onPlayClick(movie.catalog.id) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NetflixRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(bottom = 8.dp)
                    .testTag("details_play_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play icon",
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (movie.watchProgress > 0f) "Resume" else "Play",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            // Progress Slider Indicator if movie was watched
            if (movie.watchProgress > 0f) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Text(
                        text = "Resume where you left off (${(movie.watchProgress * 100).toInt()}% watched)",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    LinearProgressIndicator(
                        progress = { movie.watchProgress },
                        color = NetflixRed,
                        trackColor = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                    )
                }
            }

            // Description overview block
            Text(
                text = movie.catalog.description,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Cast members listing text
            Text(
                text = "Cast: " + movie.catalog.cast.joinToString(", "),
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Interaction Icon Bars: Add Watchlist, Thumbs Up, Thumbs Down
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .background(Color(0xFF161616), RoundedCornerShape(8.dp))
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Watchlist interaction
                DetailsActionButton(
                    icon = if (movie.isInWatchlist) Icons.Default.Check else Icons.Default.Add,
                    label = "My List",
                    color = if (movie.isInWatchlist) NetflixRed else Color.White,
                    onClick = { onToggleWatchlist(movie.catalog.id) },
                    modifier = Modifier.testTag("details_watchlist_toggle")
                )

                // Thumbs Up reaction
                DetailsActionButton(
                    icon = if (movie.isLiked == true) Icons.Default.ThumbUp else Icons.Default.ThumbUp,
                    label = "Like",
                    color = if (movie.isLiked == true) NetflixRed else Color.White,
                    onClick = {
                        val next = if (movie.isLiked == true) null else true
                        onLikeClick(movie.catalog.id, next)
                    },
                    modifier = Modifier.testTag("details_like_btn")
                )

                // Thumbs Down reaction
                DetailsActionButton(
                    icon = Icons.Default.Close,
                    label = "Dislike",
                    color = if (movie.isLiked == false) NetflixRed else Color.White,
                    onClick = {
                        val next = if (movie.isLiked == false) null else false
                        onLikeClick(movie.catalog.id, next)
                    },
                    modifier = Modifier.testTag("details_dislike_btn")
                )
            }

            // Divider separator line
            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = Color(0xFF262626), thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // 3. You Might Also Like discovery section
            if (similarMovies.isNotEmpty()) {
                Text(
                    text = "More Like This",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Grid layout with rounded poster cards representing similar shows
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val chunked = similarMovies.chunked(2)
                    chunked.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { itemMovie ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onMovieClick(itemMovie.catalog.id) }
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(itemMovie.catalog.posterUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Similar movie poster",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )

                                    // Small title overlay for ease of comprehension
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                                )
                                            )
                                            .align(Alignment.BottomCenter)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = itemMovie.catalog.title,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (rowItems.size < 2) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
fun BadgeRating(rating: String) {
    Box(
        modifier = Modifier
            .background(Color(0xFF2E2E2E), RoundedCornerShape(2.dp))
            .border(0.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(2.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(
            text = rating,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DetailsActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
