package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.data.repository.Movie
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.PureBlack
import com.example.ui.viewmodel.ChatMessage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIOracleScreen(
    chatHistory: List<ChatMessage>,
    chatLoading: Boolean,
    onSendMessage: (String) -> Unit,
    onClearChatHistory: () -> Unit,
    onMovieClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var rawInputText by remember { mutableStateOf("") }
    val chatScrollState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Auto scroll chat list to the bottom whenever a new message is posted or when loading starts
    LaunchedEffect(chatHistory.size, chatLoading) {
        if (chatHistory.isNotEmpty()) {
            chatScrollState.animateScrollToItem(chatHistory.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        // 1. CineStream AI Search Header (glowing custom banner)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF2B0205), Color.Transparent)
                    ),
                    RoundedCornerShape(8.dp)
                )
                .border(0.5.dp, NetflixRed.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(NetflixRed, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Oracle Brain",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "AI Search Oracle",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Powered by Gemini 3.5 Flash",
                        color = Color(0xFF46D369),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Clear Conversation Sweep Button
            IconButton(
                onClick = onClearChatHistory,
                modifier = Modifier.testTag("oracle_clear_chat")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Clear Chat History",
                    tint = Color.LightGray,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 2. Chat Feed lazy list stream
        LazyColumn(
            state = chatScrollState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("oracle_chat_feed")
        ) {
            items(chatHistory) { msg ->
                ChatBubbleRow(
                    message = msg,
                    onMovieClick = onMovieClick
                )
            }

            // Pulsing analyzing loader card shown during API requests
            if (chatLoading) {
                item {
                    OracleLoadingBubble()
                }
            }
        }

        // 3. Message Input Box Footer bar with keyboard triggers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .background(Color(0xFF121212))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = rawInputText,
                onValueChange = { rawInputText = it },
                placeholder = { Text("Search by mood, e.g. 'high stakes games'", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NetflixRed,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedContainerColor = Color(0xFF1E1E1E),
                    unfocusedContainerColor = Color(0xFF1E1E1E)
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("oracle_input_field")
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Large rounded send FAB (touch target >= 48dp)
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (rawInputText.isNotBlank()) NetflixRed else Color.DarkGray)
                    .clickable(
                        enabled = rawInputText.isNotBlank(),
                        onClick = {
                            onSendMessage(rawInputText)
                            rawInputText = ""
                        }
                    )
                    .testTag("oracle_send_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send message to Gemini",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ChatBubbleRow(
    message: ChatMessage,
    onMovieClick: (String) -> Unit
) {
    val horizontalAlign = if (message.isUser) Alignment.End else Alignment.Start
    val bubbleBg = if (message.isUser) Color(0xFF404040) else Color(0xFF1E1E1E)
    val textPadding = if (message.isUser) PaddingValues(horizontal = 14.dp, vertical = 10.dp) else PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    val fontColor = Color.White

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = horizontalAlign
    ) {
        // Message Title (e.g. User vs Oracle Search AI)
        Text(
            text = if (message.isUser) "You" else "CineStream Search Bot",
            color = if (message.isUser) Color.LightGray else NetflixRed,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 2.dp, start = 4.dp, end = 4.dp)
        )

        // Core custom bubble Card container
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.isUser) 16.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(containerColor = bubbleBg),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column {
                Text(
                    text = message.message,
                    color = fontColor,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(textPadding)
                )

                // If assistant message includes parsed movie objects, show horizontal cards!
                if (!message.isUser && message.recommendedMovies.isNotEmpty()) {
                    Divider(color = Color(0xFF2E2E2E), thickness = 0.5.dp)
                    CategoryHeaderSmall(title = "Tailored Blockbusters:")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(message.recommendedMovies) { movie ->
                            OracleMovieCardItem(
                                movie = movie,
                                onItemClick = { onMovieClick(movie.catalog.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryHeaderSmall(title: String) {
    Text(
        text = title,
        color = Color.LightGray,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 2.dp)
    )
}

@Composable
fun OracleMovieCardItem(
    movie: Movie,
    onItemClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        modifier = Modifier
            .width(85.dp)
            .height(130.dp)
            .clickable(onClick = onItemClick)
            .testTag("oracle_item_${movie.catalog.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(movie.catalog.posterUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "${movie.catalog.title} poster",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Small match score slider tag
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.8f))
                    .padding(vertical = 2.dp, horizontal = 4.dp)
            ) {
                Text(
                    text = "${movie.catalog.matchPercentage}% M",
                    color = Color(0xFF46D369),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun OracleLoadingBubble() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "CineStream Search Bot",
            color = NetflixRed,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 2.dp, start = 4.dp)
        )

        Card(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
            modifier = Modifier.widthIn(max = 240.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = NetflixRed,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Searching catalogs...",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
