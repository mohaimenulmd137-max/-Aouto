package com.example.data.ai

import com.example.domain.model.TrendingStyle
import com.example.domain.model.VideoScene
import java.util.UUID

data class ScenePlanResult(
    val scenes: List<VideoScene>,
    val isSampleFallback: Boolean,
    val aiNotice: String
)

interface ScenePlannerAiRepository {
    suspend fun planScenes(
        prompt: String,
        style: TrendingStyle,
        targetDurationSeconds: Int,
        variationSeed: Int = 0
    ): ScenePlanResult
}

/**
 * Sample offline scene planner used when Firebase AI Logic is not enabled.
 * Parses Bengali & English visual prompts into structured scenes and stock search queries.
 */
class OfflineSampleScenePlannerRepository : ScenePlannerAiRepository {

    private val bnToEnVisualMap = mapOf(
        "বৃষ্টি" to "rain storm drops",
        "রাত" to "night city lights",
        "রাতের" to "night dark street",
        "শহর" to "city skyline traffic",
        "সূর্য" to "sunrise golden hour",
        "ভোর" to "sunrise morning clouds",
        "সকাল" to "morning sunlight nature",
        "সমুদ্র" to "ocean waves sea",
        "সাগর" to "ocean aerial waves",
        "নদী" to "river flowing water",
        "পাহাড়" to "mountain landscape clouds",
        "পাহাড়" to "mountain landscape clouds",
        "আকাশ" to "sky clouds timelapse",
        "মেঘ" to "dramatic clouds sky",
        "তারা" to "stars night sky",
        "চাঁদ" to "moon night sky",
        "মহাকাশ" to "space galaxy earth",
        "জঙ্গল" to "forest trees mist",
        "বন" to "deep forest nature",
        "গাছ" to "trees wind forest",
        "ফুল" to "flowers blooming nature",
        "আগুন" to "fire flames embers",
        "আলো" to "neon light bokeh",
        "মানুষ" to "people walking street",
        "একা" to "silhouette lone person",
        "হাঁটা" to "walking street silhouette",
        "গাড়ি" to "car driving highway",
        "ট্রেন" to "train railway journey",
        "পাখি" to "birds flying sky",
        "প্রকৃতি" to "nature scenic landscape",
        "রহস্য" to "dark fog forest mystery",
        "অনুসন্ধান" to "dark moody investigation",
        "ভয়" to "dark storm fog",
        "আবেগ" to "sunset silhouette peaceful",
        "দুঃখ" to "rain window moody",
        "খুশি" to "sunlight celebration nature",
        "সাফল্য" to "mountain summit sunrise",
        "বাংলাদেশ" to "river green landscape boats",
        "ঢাকা" to "city traffic night lights",
        "গ্রাম" to "green village river sunrise",
        "ইতিহাস" to "ancient architecture monument",
        "বিজ্ঞান" to "science space technology"
    )

    override suspend fun planScenes(
        prompt: String,
        style: TrendingStyle,
        targetDurationSeconds: Int,
        variationSeed: Int
    ): ScenePlanResult {
        val avgClip = ((style.minClipSeconds + style.maxClipSeconds) / 2).coerceAtLeast(2)
        // Keep unique search chapters manageable (4 to 14) so stock search completes swiftly
        val totalRawScenes = (targetDurationSeconds / avgClip).coerceIn(4, 180)
        val uniqueChapterCount = when {
            totalRawScenes <= 12 -> totalRawScenes
            else -> 12
        }

        val extractedKeywords = extractVisualKeywords(prompt, style, variationSeed)
        val baseClipDuration = (targetDurationSeconds / totalRawScenes).coerceIn(
            style.minClipSeconds,
            maxOf(style.maxClipSeconds, 12)
        )

        val scenes = mutableListOf<VideoScene>()
        var remainingSeconds = targetDurationSeconds

        // Create balanced scenes summing cleanly toward targetDurationSeconds
        val cappedSceneCount = if (totalRawScenes > 24) {
            // For 5-20 minute videos, use longer documentary/montage segment lengths (10-25s per scene)
            // so Media3 can assemble fast & reliably on device without 100+ tiny cuts.
            (targetDurationSeconds / 15).coerceIn(12, 40)
        } else {
            totalRawScenes
        }

        for (i in 0 until cappedSceneCount) {
            val scenesLeft = cappedSceneCount - i
            val clipDuration = if (scenesLeft == 1) {
                remainingSeconds.coerceAtLeast(2)
            } else {
                (remainingSeconds / scenesLeft).coerceAtLeast(2)
            }
            remainingSeconds = (remainingSeconds - clipDuration).coerceAtLeast(0)

            val keyword = extractedKeywords[(i + variationSeed) % extractedKeywords.size]
            val phaseLabel = when {
                i == 0 -> "শুরু (Hook)"
                i == cappedSceneCount - 1 -> "সমাপ্তি (Outro)"
                i < cappedSceneCount / 2 -> "দৃশ্য ${i + 1} (Build-Up)"
                else -> "দৃশ্য ${i + 1} (Climax)"
            }
            val title = "$phaseLabel • ${keyword.replaceFirstChar { it.uppercase() }}"

            scenes.add(
                VideoScene(
                    id = UUID.randomUUID().toString(),
                    index = i + 1,
                    sceneTitle = title,
                    searchQuery = keyword,
                    durationSeconds = clipDuration.coerceIn(2, 30)
                )
            )
            if (i >= uniqueChapterCount * 3 && remainingSeconds <= 0) break
        }

        return ScenePlanResult(
            scenes = scenes,
            isSampleFallback = true,
            aiNotice = "অফলাইন স্যাম্পল প্ল্যানার ব্যবহৃত হয়েছে — Gemini AI-এর মাধ্যমে আরও নিখুঁত দৃশ্য তৈরির জন্য Firebase AI Logic প্রয়োজন।"
        )
    }

    private fun extractVisualKeywords(
        prompt: String,
        style: TrendingStyle,
        variationSeed: Int
    ): List<String> {
        val found = mutableListOf<String>()
        val lower = prompt.lowercase()

        for ((bn, en) in bnToEnVisualMap) {
            if (lower.contains(bn)) {
                found.add(en)
            }
        }

        // Also capture ASCII English words from prompt if user mixed English
        val englishTokens = Regex("[a-zA-Z]{3,}")
            .findAll(prompt)
            .map { it.value.lowercase() }
            .filter { it !in setOf("and", "the", "with", "for", "video", "clip", "make", "create", "minute", "min") }
            .toList()

        if (englishTokens.isNotEmpty()) {
            englishTokens.chunked(2).forEach { pair ->
                found.add(pair.joinToString(" "))
            }
        }

        val styleDefaults = when (style) {
            TrendingStyle.VIRAL_FAST_CUT -> listOf("neon city night", "ocean waves aerial", "fast clouds sky", "mountain sunrise", "earth space view")
            TrendingStyle.CINEMATIC_STORY -> listOf("golden hour landscape", "misty mountains", "dramatic clouds timelapse", "night city lights", "ocean horizon")
            TrendingStyle.INVESTIGATIVE_MYSTERY -> listOf("dark fog forest", "night street rain", "moon night clouds", "abandoned architecture", "galaxy deep space")
            TrendingStyle.EMOTIONAL_MONTAGE -> listOf("sunrise clouds", "calm ocean waves", "rain drops window", "sunset silhouette", "stars night sky")
            TrendingStyle.DOCUMENTARY_BROLL -> listOf("earth from space", "city aerial skyline", "nature forest river", "ocean storm clouds", "historic monument")
        }

        val combined = (found + styleDefaults).distinct()
        return if (variationSeed > 0 && combined.size > 1) {
            combined.drop(variationSeed % combined.size) + combined.take(variationSeed % combined.size)
        } else {
            combined
        }
    }
}
