package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AIOracleResponse(
    val recommendedMovieIds: List<String>,
    val explanationMessage: String
)

object GeminiClient {
    private const val TAG = "GeminiClient"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Sends the prompt to Gemini to get recommendations.
     * Instructs the model to output a strict JSON string.
     */
    suspend fun getRecommendations(userPrompt: String): AIOracleResponse = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is not configured.")
            return@withContext getLocalFallbackRecommendations(userPrompt, "Please configure your GEMINI_API_KEY in the Secrets panel in AI Studio to unlock full interactive AI, but here are some matching titles: ")
        }

        val systemInstruction = """
            You are "CineStream AI Search Oracle", a Netflix-branded movie recommendations bot. 
            Recommend movies from the following catalogue ONLY:
            - "stranger_things" (Stranger Things - Drama, Teen, Horror, Sci-Fi)
            - "squid_game" (Squid Game - Thriller, Suspense, Drama)
            - "wednesday" (Wednesday - Fantasy, Mystery, Comedy, Teen)
            - "black_mirror" (Black Mirror - Sci-Fi, Anthology, Satire, Drama)
            - "inception" (Inception - Action, Sci-Fi, Suspense)
            - "the_crown" (The Crown - Drama, Historical, Political)
            - "extraction" (Extraction 2 - Action, Suspense, Explosive)
            - "glass_onion" (Glass Onion: A Knives Out Mystery - Comedy, Mystery, Drama)
            - "avatar_the_last_airbender" (Avatar: The Last Airbender - Action, Fantasy, Sci-Fi, Adventure)
            - "narcos" (Narcos - Drama, Gritty, Suspense, Crime)
            
            Determine the user's intent, mood, style, or genre. Pick 1 to 3 relevant movies from above.
            You MUST return a JSON object with EXACTLY the following format:
            {
               "recommendations": ["id_1", "id_2"],
               "message": "Write a compelling, engaging CineStream-branded response explaining why these movies are the perfect fit."
            }
            Do NOT include markdown syntax (like ```json) in your actual response, or wrap it in anything. Keep it raw JSON text. If you can't match, return ["stranger_things", "inception"] with a polite message.
        """.trimIndent()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val rootObject = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", userPrompt)
                        })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemInstruction)
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.7)
            })
        }

        val requestBody = rootObject.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "Request failed: ${response.code} - $errBody")
                    throw Exception("API Error code ${response.code}")
                }

                val bodyStr = response.body?.string() ?: throw Exception("Empty response body")
                val responseJson = JSONObject(bodyStr)
                
                val candidates = responseJson.getJSONArray("candidates")
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.getJSONObject("content")
                val parts = content.getJSONArray("parts")
                val rawText = parts.getJSONObject(0).getString("text").trim()

                Log.d(TAG, "Raw Response: $rawText")

                val cleanJsonString = rawText.removePrefix("```json").removeSuffix("```").trim()
                val parsedResult = JSONObject(cleanJsonString)
                
                val recommendationsArray = parsedResult.getJSONArray("recommendations")
                val recs = mutableListOf<String>()
                for (i in 0 until recommendationsArray.length()) {
                    recs.add(recommendationsArray.getString(i))
                }
                
                val msg = parsedResult.optString("message", "Here are your custom recommended titles!")
                AIOracleResponse(recs, msg)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating content", e)
            getLocalFallbackRecommendations(userPrompt, "An error occurred fetching AI recommendations, but here are some matches we picked locally: ")
        }
    }

    private fun getLocalFallbackRecommendations(prompt: String, prefix: String): AIOracleResponse {
        val lower = prompt.lowercase()
        val recs = mutableListOf<String>()
        val explanation: String

        when {
            lower.contains("scifi") || lower.contains("sci-fi") || lower.contains("future") || lower.contains("space") -> {
                recs.addAll(listOf("stranger_things", "inception", "black_mirror"))
                explanation = "${prefix}Based on your interest in Sci-Fi and futuristic themes! 'Stranger Things' brings retro supernatural thrills, 'Inception' takes you deep into layers of subconscious, and 'Black Mirror' reveals technological warning signs."
            }
            lower.contains("action") || lower.contains("fight") || lower.contains("explosive") || lower.contains("kill") -> {
                recs.addAll(listOf("extraction", "squid_game", "avatar_the_last_airbender"))
                explanation = "${prefix}Adrenaline-fueled picks just for you! Experience non-stop tactical gunplay in 'Extraction 2', deadly high-stakes competition in 'Squid Game', or elements bending martial arts in 'Avatar'."
            }
            lower.contains("scary") || lower.contains("spooky") || lower.contains("creepy") || lower.contains("horror") -> {
                recs.addAll(listOf("stranger_things", "wednesday"))
                explanation = "${prefix}Spooky vibes heading your way! 'Stranger Things' and 'Wednesday' offer fantastic supernatural mysteries, creepy atmospheric worlds, and perfect teen investigations."
            }
            lower.contains("thrill") || lower.contains("crime") || lower.contains("drug") || lower.contains("suspense") -> {
                recs.addAll(listOf("narcos", "squid_game", "inception"))
                explanation = "${prefix}High-stakes suspense incoming. Watch the grit and drama of Cartels in 'Narcos', the deadly childhood games of 'Squid Game', or a mind-bending heist in 'Inception'."
            }
            lower.contains("drama") || lower.contains("history") || lower.contains("political") || lower.contains("royal") -> {
                recs.addAll(listOf("the_crown", "narcos", "stranger_things"))
                explanation = "${prefix}Deep dramatic narratives for your evening. Explore the monarch of 'The Crown', the dark histories of 'Narcos', or the beloved cast bonds in 'Stranger Things'."
            }
            else -> {
                // Return default trending picks
                recs.addAll(listOf("stranger_things", "squid_game", "wednesday"))
                explanation = "${prefix}Here are CineStream's absolute best recommendations! These fan-favorites include mystery, science fiction, and high-stakes games to keep you glued to your screen."
            }
        }

        return AIOracleResponse(recs, explanation)
    }
}
