package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.CatalogMovie
import com.example.data.repository.Movie
import com.example.ui.theme.NetflixRed
import com.example.ui.theme.PureBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun PlayerScreen(
    movie: Movie,
    onClosePlayer: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(true) }
    var progress by remember { mutableStateOf(movie.watchProgress) }
    val playSpeed = remember { mutableStateOf(1.0f) }
    var showControls by remember { mutableStateOf(true) }
    var skipIndicator by remember { mutableStateOf("") } // "+10s" or "-10s"
    var scaleRatio by remember { mutableStateOf("16:9") } // 16:9, Zoom, Solid

    // Track simulated movie ticks
    val coroutineScope = rememberCoroutineScope()

    // Control auto-hide after 4 seconds of idle
    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(4000)
            showControls = false
        }
    }

    // Ticking logic to increment watch progress while playing
    LaunchedEffect(isPlaying, playSpeed.value) {
        while (isPlaying) {
            delay(1000)
            val increment = 0.003f * playSpeed.value
            progress = (progress + increment).coerceAtMost(1.0f)
            if (progress >= 1.0f) {
                isPlaying = false
            }
        }
    }

    // Trigger floating skip indicators fading
    LaunchedEffect(skipIndicator) {
        if (skipIndicator.isNotEmpty()) {
            delay(800)
            skipIndicator = ""
        }
    }

    // Generate subtitle scripts based on video progression
    val subtitleText = remember(progress) {
        getSimulatedSubtitle(movie.catalog.id, progress)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { showControls = !showControls }
            )
            .testTag("player_canvas_wrapper")
    ) {
        // 1. IMMERSIVE CUSTOM ANIMATED CANVAS PLAYING SIMULATION
        // Animates stars/vectors dynamically depending on isPlaying
        val movieTheme = movie.catalog.simulatedVideoType
        var frameTrigger by remember { mutableStateOf(0) }
        
        // Timer to force canvas redraws for rendering fluid streaming assets
        LaunchedEffect(isPlaying) {
            while (isPlaying) {
                delay(50)
                frameTrigger++
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val rnd = Random(frameTrigger)

            // Dynamic color palette based on movie theme category
            val pulseColor = when (movieTheme) {
                "SciFi" -> Color(0xFF00E5FF) // Electric blue portal
                "Action" -> NetflixRed // Fiery explosive sparks
                "Mystery" -> Color(0xFF9C27B0) // Eerie purple shadows
                else -> Color(0xFFFFD54F) // Classic dramatic golden sparkles
            }

            // Draw rotating dimensional nebulae layers
            drawCircle(
                color = pulseColor.copy(alpha = 0.08f),
                radius = (size.width / 4) + (rnd.nextInt(20) - 10),
                center = center
            )

            // Draw stream of active particle streaks or star dusts
            val count = if (isPlaying) 15 else 5
            for (i in 0 until count) {
                val pRnd = Random((i + 1) * 31 + frameTrigger / (i + 1).coerceAtLeast(1))
                val angle = pRnd.nextFloat() * 2 * Math.PI
                val speedFactor = if (isPlaying) (progress * 0.4f + 0.5f) else 0.1f
                val radiusOffset = (frameTrigger * 4) % (size.width / 2)
                val distance = (radiusOffset + pRnd.nextInt(100)) * speedFactor

                val x = center.x + Math.cos(angle).toFloat() * distance
                val y = center.y + Math.sin(angle).toFloat() * distance

                drawCircle(
                    color = pulseColor.copy(alpha = pRnd.nextFloat() * 0.7f + 0.1f),
                    radius = pRnd.nextFloat() * 10f + 2f,
                    center = Offset(x, y)
                )
            }

            // Draw an elegant pulsing playback progress center core ring
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = 120f,
                center = center
            )
        }

        // --- SUBTITLE TRACK DISPLAY BAR (Centered bottom segment) ---
        if (subtitleText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (showControls) 120.dp else 40.dp)
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = subtitleText,
                    color = Color.Yellow,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        // --- FLASHING SKIP TEXT INDICATORS (Center of screen pops) ---
        AnimatedVisibility(
            visible = skipIndicator.isNotEmpty(),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    .padding(24.dp)
            ) {
                Text(
                    text = skipIndicator,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // 2. OVERLAY CONTROLS (Fade overlay based on showControls)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
            ) {
                // --- TOP CONTROLS SECTION ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Back and Title metadata specs
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onClosePlayer(progress) },
                            modifier = Modifier.testTag("player_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Close player",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = movie.catalog.title,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Simulated Cinema • ${movie.catalog.simulatedVideoType} Mode",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Right: Speed, Casting, Aspect multipliers
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Cast icon
                        IconButton(onClick = {}) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Chromecast connection",
                                tint = Color.White
                            )
                        }

                        // Playback speed pill selection
                        TextButton(
                            onClick = {
                                val nextSpeed = when (playSpeed.value) {
                                    1.0f -> 1.25f
                                    1.25f -> 1.5f
                                    1.5f -> 2.0f
                                    else -> 1.0f
                                }
                                playSpeed.value = nextSpeed
                            }
                        ) {
                            Text(
                                text = "Speed: ${playSpeed.value}x",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Aspect ratio cropping tags
                        TextButton(
                            onClick = {
                                scaleRatio = when (scaleRatio) {
                                    "16:9" -> "4:3"
                                    "4:3" -> "Zoom"
                                    else -> "16:9"
                                }
                            }
                        ) {
                            Text(
                                text = "Ratio: $scaleRatio",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // --- CENTER CONTROLS SECTION (Skip-Back, Play/Pause, Skip-Forward) ---
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Skip 10s backward
                    IconButton(
                        onClick = {
                            progress = (progress - 0.05f).coerceAtLeast(0f)
                            skipIndicator = "-10s"
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("player_rewind_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Rewind 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    // Main Playing state trigger toggle
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .clickable { isPlaying = !isPlaying }
                            .testTag("player_play_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPlaying) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.height(28.dp).wrapContentWidth()
                            ) {
                                Box(modifier = Modifier.width(6.dp).fillMaxHeight().background(Color.White))
                                Box(modifier = Modifier.width(6.dp).fillMaxHeight().background(Color.White))
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play toggle",
                                tint = Color.White,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }

                    // Skip 10s forward
                    IconButton(
                        onClick = {
                            progress = (progress + 0.05f).coerceAtMost(1.0f)
                            skipIndicator = "+10s"
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("player_forward_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Fast forward 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                // --- BOTTOM CONTROLS SECTION (Timeline seek slider and Duration tracker) ---
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 24.dp)
                ) {
                    // Timeline tracker slider
                    Slider(
                        value = progress,
                        onValueChange = { progress = it },
                        colors = SliderDefaults.colors(
                            thumbColor = NetflixRed,
                            activeTrackColor = NetflixRed,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_timeline_slider")
                    )

                    // Timer tracker texts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val minutesWatched = (progress * 120).toInt()
                        Text(
                            text = "${minutesWatched / 60}h ${minutesWatched % 60}m",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Remaining: ${((1.0f - progress) * 120).toInt()}m",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Returns customized thematic dialogue scripts matching progression
 */
private fun getSimulatedSubtitle(id: String, progress: Float): String {
    if (progress < 0.02f) return "[Loud cinematic intro notes playing]"
    if (progress > 0.96f) return "[Credits rolling safely]"

    return when (id) {
        "stranger_things" -> when {
            progress < 0.2f -> "Dustin: 'But guys, what if it's the Demogorgon?!'"
            progress < 0.4f -> "[Heavy, dark breathing echoing in the Upside Down]"
            progress < 0.6f -> "Eleven (staring intensely): 'Mike...'"
            progress < 0.8f -> "Steve (swinging spiked bat): 'Get behind me, kids!'"
            else -> "Lucas: 'We have to seal the gate! Now!'"
        }
        "squid_game" -> when {
            progress < 0.2f -> "[Giant robotic doll starts chant: Mugunghwa kkochi pieot seumnida]"
            progress < 0.4f -> "Gi-hun (sweating heavily): 'Hold on, just freeze when she turns!'"
            progress < 0.6f -> "[Crowds gasping as count ticks down]"
            progress < 0.8f -> "Frontman (speaking in radio): 'Prepare the final arena game.'"
            else -> "Gi-hun: 'I will find out who is running this. I promise.'"
        }
        "wednesday" -> when {
            progress < 0.2f -> "Wednesday (monotone): 'Social media has proved to be a black hole of validation.'"
            progress < 0.4f -> "Thing (frantically gesturing hands near suitcase)"
            progress < 0.6f -> "[Wooky harpsichord sounds filling the chamber]"
            progress < 0.8f -> "Enid: 'Come on Roomie, let's decorate! More pink!'"
            else -> "Wednesday: 'This mystery is thicker than any gothic novel.'"
        }
        "inception" -> when {
            progress < 0.2f -> "Cobb: 'You need to build a dream maze within a dream.'"
            progress < 0.4f -> "[Distant brass horn note sounding: BWAAAMMMM]"
            progress < 0.6f -> "Arthur: 'We are about to hit kick limits. Wake up!'"
            progress < 0.8f -> "[Hotel hallway gravity shifting dynamically]"
            else -> "Cobb (watching tiny spinning top): 'Is this reality or...?'"
        }
        "black_mirror" -> when {
            progress < 0.2f -> "Anchor: 'Welcome to your daily rating dashboard review.'"
            progress < 0.5f -> "[Tonal computer chime indicating -0.5 points restriction]"
            else -> "Customer: 'I just want to close this account, get me out of here!'"
        }
        else -> when {
            progress < 0.3f -> "[Cinematic ambient score continuing]"
            progress < 0.7f -> "[Dramatic dialogues happening]"
            else -> "[Music swelling into final climax]"
        }
    }
}
