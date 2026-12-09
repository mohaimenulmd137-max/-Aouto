package com.example.data.story

import com.example.domain.model.CameraMotion
import com.example.domain.model.MediaMixMode
import com.example.domain.model.StoryAct
import com.example.domain.model.StoryMood
import com.example.domain.model.TrendingStyle
import com.example.domain.model.VfxGrade
import com.example.domain.model.VideoScene
import java.util.UUID

data class StoryDirectionPlan(
    val mood: StoryMood,
    val storySummaryBn: String,
    val scenes: List<VideoScene>
)

/**
 * Pure on-device story & emotion director.
 * Analyzes user writing tone, splits narrative beats in order, structures a 5-act arc,
 * balances video + animated photography, and assigns camera motion & VFX color grading.
 */
class StoryDirectorEngine {

    private val bnToEnVisualMap = mapOf(
        "বৃষ্টি" to "rain storm drops",
        "রাত" to "night city lights",
        "রাতের" to "night dark street",
        "শহর" to "city skyline traffic",
        "নগর" to "city street lights",
        "সূর্য" to "sunrise golden hour",
        "ভোর" to "sunrise morning clouds",
        "সকাল" to "morning sunlight nature",
        "বিকাল" to "sunset golden sky",
        "সন্ধ্যা" to "twilight dusk sky",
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
        "পৃথিবী" to "earth from space",
        "জঙ্গল" to "forest trees mist",
        "অরণ্য" to "deep forest mist",
        "বন" to "deep forest nature",
        "গাছ" to "trees wind forest",
        "ফুল" to "flowers blooming nature",
        "আগুন" to "fire flames embers",
        "আলো" to "neon light bokeh",
        "অন্ধকার" to "dark shadow fog",
        "ছায়া" to "shadow silhouette light",
        "ছায়া" to "shadow silhouette light",
        "মানুষ" to "people walking street",
        "একা" to "silhouette lone person",
        "একাকী" to "lone silhouette window",
        "হাঁটা" to "walking street silhouette",
        "রাস্তা" to "road night highway",
        "গাড়ি" to "car driving highway",
        "গাড়ি" to "car driving highway",
        "ট্রেন" to "train railway journey",
        "পাখি" to "birds flying sky",
        "প্রকৃতি" to "nature scenic landscape",
        "রহস্য" to "dark fog forest mystery",
        "গোপন" to "dark mystery shadow",
        "অনুসন্ধান" to "dark moody investigation",
        "ভয়" to "dark storm fog",
        "ভয়" to "dark storm fog",
        "টেনশন" to "storm lightning clouds",
        "ঝড়" to "thunderstorm dark clouds",
        "ঝড়" to "thunderstorm dark clouds",
        "আবেগ" to "sunset silhouette peaceful",
        "হৃদয়" to "golden hour silhouette",
        "হৃদয়" to "golden hour silhouette",
        "ভালোবাসা" to "warm sunset couple silhouette",
        "স্মৃতি" to "vintage nostalgia light",
        "দুঃখ" to "rain window moody",
        "কান্না" to "rain drops glass",
        "খুশি" to "sunlight celebration nature",
        "আশা" to "sunrise horizon mountains",
        "স্বপ্ন" to "clouds sky golden light",
        "সাফল্য" to "mountain summit sunrise",
        "বিজয়" to "mountain peak sunrise",
        "বিজয়" to "mountain peak sunrise",
        "লড়াই" to "ocean storm waves",
        "লড়াই" to "ocean storm waves",
        "সময়" to "clock city timelapse",
        "সময়" to "clock city timelapse",
        "বাংলাদেশ" to "river green landscape boats",
        "ঢাকা" to "city traffic night lights",
        "গ্রাম" to "green village river sunrise",
        "ইতিহাস" to "ancient architecture monument",
        "বিজ্ঞান" to "science space technology",
        "গল্প" to "cinematic sunset journey"
    )

    fun detectStoryMood(prompt: String, style: TrendingStyle): StoryMood {
        val lower = prompt.lowercase()
        val scores = mutableMapOf(
            StoryMood.MYSTERY_TENSION to 0,
            StoryMood.EMOTIONAL_WARMTH to 0,
            StoryMood.HIGH_ENERGY_ACTION to 0,
            StoryMood.NATURE_SERENE to 0,
            StoryMood.COSMIC_DISCOVERY to 0
        )

        listOf("রহস্য", "অনুসন্ধান", "অন্ধকার", "ভয়", "ভয়", "গোপন", "টেনশন", "ছায়া", "ছায়া", "mystery", "dark", "shadow", "secret", "crime")
            .forEach { if (lower.contains(it)) scores[StoryMood.MYSTERY_TENSION] = scores.getValue(StoryMood.MYSTERY_TENSION) + 2 }

        listOf("আবেগ", "দুঃখ", "ভালোবাসা", "স্মৃতি", "একাকী", "একা", "হৃদয়", "হৃদয়", "কান্না", "স্বপ্ন", "আশা", "emotional", "sad", "love", "memory", "hope")
            .forEach { if (lower.contains(it)) scores[StoryMood.EMOTIONAL_WARMTH] = scores.getValue(StoryMood.EMOTIONAL_WARMTH) + 2 }

        listOf("ঝড়", "ঝড়", "আগুন", "দ্রুত", "শক্তি", "লড়াই", "লড়াই", "সাফল্য", "বিজয়", "বিজয়", "শহর", "নিয়ন", "action", "fast", "fire", "storm", "neon", "city")
            .forEach { if (lower.contains(it)) scores[StoryMood.HIGH_ENERGY_ACTION] = scores.getValue(StoryMood.HIGH_ENERGY_ACTION) + 2 }

        listOf("বৃষ্টি", "সমুদ্র", "সাগর", "পাহাড়", "পাহাড়", "নদী", "প্রকৃতি", "ফুল", "পাখি", "আকাশ", "ভোর", "সূর্য", "গ্রাম", "nature", "ocean", "rain", "forest", "mountain", "sunrise")
            .forEach { if (lower.contains(it)) scores[StoryMood.NATURE_SERENE] = scores.getValue(StoryMood.NATURE_SERENE) + 2 }

        listOf("মহাকাশ", "পৃথিবী", "তারা", "চাঁদ", "বিজ্ঞান", "ইতিহাস", "সময়", "সময়", "space", "galaxy", "earth", "history", "science", "universe")
            .forEach { if (lower.contains(it)) scores[StoryMood.COSMIC_DISCOVERY] = scores.getValue(StoryMood.COSMIC_DISCOVERY) + 2 }

        // Add subtle bias from selected TrendingStyle
        when (style) {
            TrendingStyle.INVESTIGATIVE_MYSTERY -> scores[StoryMood.MYSTERY_TENSION] = scores.getValue(StoryMood.MYSTERY_TENSION) + 1
            TrendingStyle.EMOTIONAL_MONTAGE -> scores[StoryMood.EMOTIONAL_WARMTH] = scores.getValue(StoryMood.EMOTIONAL_WARMTH) + 1
            TrendingStyle.VIRAL_FAST_CUT -> scores[StoryMood.HIGH_ENERGY_ACTION] = scores.getValue(StoryMood.HIGH_ENERGY_ACTION) + 1
            TrendingStyle.DOCUMENTARY_BROLL -> scores[StoryMood.COSMIC_DISCOVERY] = scores.getValue(StoryMood.COSMIC_DISCOVERY) + 1
            TrendingStyle.CINEMATIC_STORY -> scores[StoryMood.NATURE_SERENE] = scores.getValue(StoryMood.NATURE_SERENE) + 1
        }

        return scores.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key
            ?: when (style) {
                TrendingStyle.INVESTIGATIVE_MYSTERY -> StoryMood.MYSTERY_TENSION
                TrendingStyle.EMOTIONAL_MONTAGE -> StoryMood.EMOTIONAL_WARMTH
                TrendingStyle.VIRAL_FAST_CUT -> StoryMood.HIGH_ENERGY_ACTION
                TrendingStyle.DOCUMENTARY_BROLL -> StoryMood.COSMIC_DISCOVERY
                TrendingStyle.CINEMATIC_STORY -> StoryMood.NATURE_SERENE
            }
    }

    fun buildStoryPlan(
        prompt: String,
        style: TrendingStyle,
        targetDurationSeconds: Int,
        mediaMixMode: MediaMixMode,
        variationSeed: Int = 0
    ): StoryDirectionPlan {
        val mood = detectStoryMood(prompt, style)
        val narrativeQueries = extractOrderedNarrativeBeats(prompt, mood, variationSeed)

        val avgClip = ((style.minClipSeconds + style.maxClipSeconds) / 2).coerceAtLeast(2)
        val rawSceneCount = if (targetDurationSeconds >= 300) {
            (targetDurationSeconds / 14).coerceIn(14, 36)
        } else {
            (targetDurationSeconds / avgClip).coerceIn(5, 18)
        }

        val scenes = mutableListOf<VideoScene>()
        var remainingSeconds = targetDurationSeconds

        for (i in 0 until rawSceneCount) {
            val progress = i.toFloat() / (rawSceneCount - 1).coerceAtLeast(1)
            val act = when {
                i == 0 -> StoryAct.HOOK
                progress < 0.35f -> StoryAct.SETUP
                progress < 0.72f -> StoryAct.TENSION
                i < rawSceneCount - 1 -> StoryAct.CLIMAX
                else -> StoryAct.OUTRO
            }

            // Dynamic pacing: Tension & Hook cuts slightly tighter, Setup & Outro linger slightly longer
            val scenesLeft = rawSceneCount - i
            val baseSlot = if (scenesLeft == 1) {
                remainingSeconds.coerceAtLeast(2)
            } else {
                val ideal = remainingSeconds / scenesLeft
                when (act) {
                    StoryAct.HOOK -> (ideal - 1).coerceAtLeast(2)
                    StoryAct.TENSION -> ideal.coerceAtLeast(2)
                    StoryAct.CLIMAX -> (ideal + 1).coerceAtMost(remainingSeconds)
                    StoryAct.OUTRO -> (ideal + 1).coerceAtMost(remainingSeconds)
                    StoryAct.SETUP -> ideal.coerceAtLeast(2)
                }
            }
            val duration = baseSlot.coerceIn(2, 45)
            remainingSeconds = (remainingSeconds - duration).coerceAtLeast(0)

            val queryIndex = ((i * narrativeQueries.size) / rawSceneCount + variationSeed) % narrativeQueries.size
            val searchQuery = narrativeQueries[queryIndex]
            val motion = pickCameraMotion(act, mood, i)
            val vfx = pickVfxGrade(act, mood)

            // Mix videos & animated photography across story acts for pro editorial feel
            val preferImage = mediaMixMode == MediaMixMode.VIDEO_AND_IMAGES &&
                ((act == StoryAct.SETUP && i % 2 == 1) ||
                    (act == StoryAct.TENSION && i % 3 == 1) ||
                    (act == StoryAct.OUTRO && i % 2 == 0))

            val cleanTopic = searchQuery.split(" ").take(2).joinToString(" ")
                .replaceFirstChar { it.uppercase() }

            scenes.add(
                VideoScene(
                    id = UUID.randomUUID().toString(),
                    index = i + 1,
                    sceneTitle = "${act.labelBn} • $cleanTopic",
                    searchQuery = searchQuery,
                    durationSeconds = duration,
                    storyAct = act,
                    cameraMotion = motion,
                    vfxGrade = vfx,
                    preferImage = preferImage
                )
            )
        }

        val mixLabel = if (mediaMixMode == MediaMixMode.VIDEO_AND_IMAGES) "ভিডিও + মোশন ইমেজ" else "শুধু ভিডিও"
        val summary = "${mood.labelBn} মেজাজে ${scenes.size} দৃশ্যের ৫-অ্যাক্ট গল্প ($mixLabel)"

        return StoryDirectionPlan(
            mood = mood,
            storySummaryBn = summary,
            scenes = scenes
        )
    }

    private fun extractOrderedNarrativeBeats(
        prompt: String,
        mood: StoryMood,
        variationSeed: Int
    ): List<String> {
        val clauses = prompt
            .split(Regex("[।,.;\\n]+|\\b(?:এবং|তারপর|এরপর|কিন্তু|হঠাৎ|শেষে|and|then|but)\\b", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val orderedQueries = mutableListOf<String>()

        for (clause in clauses) {
            val lower = clause.lowercase()
            val clauseHits = mutableListOf<String>()
            for ((bn, en) in bnToEnVisualMap) {
                if (lower.contains(bn)) {
                    clauseHits.add(en)
                }
            }
            val englishTokens = Regex("[a-zA-Z]{3,}")
                .findAll(clause)
                .map { it.value.lowercase() }
                .filter { it !in setOf("and", "the", "with", "for", "video", "clip", "make", "create", "then", "into") }
                .toList()
            if (englishTokens.isNotEmpty()) {
                clauseHits.add(englishTokens.take(3).joinToString(" "))
            }
            if (clauseHits.isNotEmpty()) {
                orderedQueries.addAll(clauseHits.distinct())
            }
        }

        val moodArcDefaults = when (mood) {
            StoryMood.MYSTERY_TENSION -> listOf(
                "dark fog forest",
                "night street rain",
                "moon clouds night",
                "storm lightning sky",
                "sunrise horizon mist"
            )
            StoryMood.EMOTIONAL_WARMTH -> listOf(
                "rain drops window",
                "lone silhouette sunset",
                "golden hour nature",
                "calm ocean waves",
                "sunrise morning clouds"
            )
            StoryMood.HIGH_ENERGY_ACTION -> listOf(
                "city skyline night",
                "highway traffic lights",
                "ocean storm waves",
                "fire flames embers",
                "mountain peak sunrise"
            )
            StoryMood.NATURE_SERENE -> listOf(
                "morning mist forest",
                "ocean aerial waves",
                "mountain clouds timelapse",
                "flowers blooming sunlight",
                "golden sunset horizon"
            )
            StoryMood.COSMIC_DISCOVERY -> listOf(
                "earth from space",
                "galaxy deep space",
                "ancient architecture",
                "science technology",
                "sunrise planet earth"
            )
        }

        val combined = if (orderedQueries.size >= 4) {
            orderedQueries.distinct()
        } else {
            (orderedQueries + moodArcDefaults).distinct()
        }

        return if (variationSeed > 0 && combined.size > 1) {
            val shift = variationSeed % combined.size
            combined.drop(shift) + combined.take(shift)
        } else {
            combined
        }
    }

    private fun pickCameraMotion(act: StoryAct, mood: StoryMood, index: Int): CameraMotion {
        return when (act) {
            StoryAct.HOOK -> if (mood == StoryMood.EMOTIONAL_WARMTH) CameraMotion.PUSH_IN else CameraMotion.WHIP_ZOOM
            StoryAct.SETUP -> if (index % 2 == 0) CameraMotion.PAN_RIGHT else CameraMotion.PAN_LEFT
            StoryAct.TENSION -> when (index % 3) {
                0 -> CameraMotion.PUSH_IN
                1 -> CameraMotion.WHIP_ZOOM
                else -> CameraMotion.PAN_LEFT
            }
            StoryAct.CLIMAX -> CameraMotion.WHIP_ZOOM
            StoryAct.OUTRO -> CameraMotion.PULL_OUT
        }
    }

    private fun pickVfxGrade(act: StoryAct, mood: StoryMood): VfxGrade {
        return when (mood) {
            StoryMood.MYSTERY_TENSION -> if (act == StoryAct.OUTRO) VfxGrade.CINEMA_TEAL_AMBER else VfxGrade.NOIR_MYSTERY
            StoryMood.EMOTIONAL_WARMTH -> if (act == StoryAct.TENSION) VfxGrade.CINEMA_TEAL_AMBER else VfxGrade.GOLDEN_EMOTION
            StoryMood.HIGH_ENERGY_ACTION -> VfxGrade.CINEMA_TEAL_AMBER
            StoryMood.NATURE_SERENE -> VfxGrade.VIVID_NATURE
            StoryMood.COSMIC_DISCOVERY -> VfxGrade.CRISP_DOCUMENTARY
        }
    }
}
