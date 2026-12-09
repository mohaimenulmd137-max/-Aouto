package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.domain.model.TrendingStyle
import com.example.domain.model.VideoScene
import com.example.firebase.FirebaseInitManager
import com.example.firebase.FirebaseInitState
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiScenePlanner"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class FirebaseNotConfiguredException(
    val initState: FirebaseInitState
) : IllegalStateException(
    when (initState) {
        is FirebaseInitState.MissingConfig -> initState.reason
        is FirebaseInitState.Failed -> "${initState.reason} (${initState.technicalDetail})"
        FirebaseInitState.Checking -> "Firebase এখনও ইনিশিয়ালাইজ হচ্ছে।"
        is FirebaseInitState.Ready -> ""
    }
)

class GeminiScenePlannerRepository(
    context: Context
) : ScenePlannerAiRepository {
    private val appContext: Context = context.applicationContext ?: context

    private val scenePlanSchema = Schema.obj(
        properties = mapOf(
            "summaryNote" to Schema.string(
                description = "Short 1-sentence Bengali summary of the visual direction"
            ),
            "scenes" to Schema.array(
                description = "Ordered list of visual video scenes without voiceover",
                items = Schema.obj(
                    properties = mapOf(
                        "sceneTitle" to Schema.string(
                            description = "Concise Bengali scene title with phase label"
                        ),
                        "searchQuery" to Schema.string(
                            description = "2 to 4 word English search query optimized for public domain stock footage libraries like NASA, Internet Archive, and Wikimedia Commons"
                        ),
                        "durationSeconds" to Schema.integer(
                            description = "Scene duration in seconds matching the requested style pacing"
                        )
                    )
                )
            )
        )
    )

    private val sharedSystemInstruction = content {
        text(
            "You are an expert visual video director for a voiceover-free stock video creator app. " +
                "Given a user prompt (often in Bengali or English), a trending editing style, and a target duration in seconds, " +
                "plan a cohesive sequence of visual scenes. " +
                "Each scene must include a short Bengali sceneTitle, a crisp 2-4 word English searchQuery suitable for free public-domain archives (nature, space, city, night, ocean, clouds, rain, forest, mountains, architecture, people walking), " +
                "and durationSeconds matching the requested pacing. Never require voiceover."
        )
    }

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scenePlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override suspend fun planScenes(
        prompt: String,
        style: TrendingStyle,
        targetDurationSeconds: Int,
        variationSeed: Int
    ): ScenePlanResult {
        val initState = FirebaseInitManager.ensureReady(appContext)
        if (initState !is FirebaseInitState.Ready) {
            throw FirebaseNotConfiguredException(initState)
        }
        val desiredSceneCount = when {
            targetDurationSeconds <= 60 -> (targetDurationSeconds / style.minClipSeconds).coerceIn(5, 14)
            targetDurationSeconds <= 300 -> 14
            else -> 18
        }

        val userInstruction = """
            User Prompt: "$prompt"
            Trending Style: ${style.displayNameEn} (${style.taglineBn})
            Target Total Duration: $targetDurationSeconds seconds
            Recommended Scene Count: $desiredSceneCount scenes
            Clip Pacing Range: ${style.minClipSeconds}-${style.maxClipSeconds} seconds for short videos, or 8-20 seconds per scene for long 5-20 minute videos.
            Variation Seed: $variationSeed (if > 0, propose fresh visual angles and different search queries than usual).
            Ensure all scenes together represent a compelling visual story from Hook -> Build-up -> Climax -> Outro.
        """.trimIndent()

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(userInstruction).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        require(jsonString.isNotBlank()) {
            "Gemini AI থেকে কোনো দৃশ্য পরিকল্পনা পাওয়া যায়নি।"
        }

        val json = JSONObject(jsonString)
        val summaryNote = json.optString("summaryNote", "").trim()
        val scenesArray = json.getJSONArray("scenes")

        val rawScenes = mutableListOf<VideoScene>()
        for (i in 0 until scenesArray.length()) {
            val obj = scenesArray.getJSONObject(i)
            val sceneTitle = obj.optString("sceneTitle", "দৃশ্য ${i + 1}").trim()
            val searchQuery = obj.optString("searchQuery", "nature landscape").trim()
                .ifBlank { "nature landscape" }
            val dur = obj.optInt("durationSeconds", style.minClipSeconds).coerceIn(2, 30)
            rawScenes.add(
                VideoScene(
                    id = UUID.randomUUID().toString(),
                    index = i + 1,
                    sceneTitle = sceneTitle,
                    searchQuery = searchQuery,
                    durationSeconds = dur
                )
            )
        }

        require(rawScenes.isNotEmpty()) {
            "Gemini AI কোনো বৈধ দৃশ্য তৈরি করেনি। অনুগ্রহ করে আবার চেষ্টা করুন।"
        }

        // Normalize scene durations or expand cleanly for longer 5-20 min targets
        val finalScenes = normalizeToTargetDuration(rawScenes, targetDurationSeconds)

        return ScenePlanResult(
            scenes = finalScenes,
            isSampleFallback = false,
            aiNotice = if (summaryNote.isNotBlank()) "Gemini AI: $summaryNote" else ""
        )
    }

    private fun normalizeToTargetDuration(
        baseScenes: List<VideoScene>,
        targetDurationSeconds: Int
    ): List<VideoScene> {
        val currentTotal = baseScenes.sumOf { it.durationSeconds }.coerceAtLeast(1)
        if (kotlin.math.abs(currentTotal - targetDurationSeconds) <= 6) {
            return baseScenes
        }

        // For longer videos (5-20 min), expand up to 36 segments if needed so pacing stays dynamic
        val expanded = if (targetDurationSeconds >= 300 && baseScenes.size < 24) {
            val targetCount = (targetDurationSeconds / 15).coerceIn(baseScenes.size, 36)
            List(targetCount) { idx ->
                val template = baseScenes[idx % baseScenes.size]
                template.copy(
                    id = UUID.randomUUID().toString(),
                    index = idx + 1
                )
            }
        } else {
            baseScenes
        }

        var remaining = targetDurationSeconds
        return expanded.mapIndexed { idx, scene ->
            val left = expanded.size - idx
            val dur = if (left == 1) {
                remaining.coerceIn(2, 60)
            } else {
                (remaining / left).coerceIn(2, 45)
            }
            remaining = (remaining - dur).coerceAtLeast(0)
            scene.copy(index = idx + 1, durationSeconds = dur)
        }
    }
}
