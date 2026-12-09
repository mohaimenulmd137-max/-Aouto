package com.example

import com.example.data.network.FootageQualityChecker
import com.example.data.story.StoryDirectorEngine
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.ClipCheckStatus
import com.example.domain.model.MediaMixMode
import com.example.domain.model.StockMediaItem
import com.example.domain.model.StockMediaType
import com.example.domain.model.StoryAct
import com.example.domain.model.StoryMood
import com.example.domain.model.TrendingStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun story_director_detects_mood_and_builds_5_act_arc_with_video_and_images() {
        val director = StoryDirectorEngine()
        val plan = director.buildStoryPlan(
            prompt = "গভীর রহস্যের অন্ধকার জঙ্গল, তারপর হঠাৎ ঝড় ও টেনশন, শেষে সূর্যের আলো",
            style = TrendingStyle.INVESTIGATIVE_MYSTERY,
            targetDurationSeconds = 60,
            mediaMixMode = MediaMixMode.VIDEO_AND_IMAGES
        )

        assertEquals(StoryMood.MYSTERY_TENSION, plan.mood)
        assertTrue(plan.scenes.size >= 5)
        assertEquals(StoryAct.HOOK, plan.scenes.first().storyAct)
        assertEquals(StoryAct.OUTRO, plan.scenes.last().storyAct)
        assertTrue(plan.scenes.any { it.storyAct == StoryAct.TENSION })
        assertTrue(plan.scenes.any { it.preferImage })
        assertTrue(plan.scenes.any { !it.preferImage })

        val totalDuration = plan.scenes.sumOf { it.durationSeconds }
        assertTrue(totalDuration in 50..70)
    }

    @Test
    fun story_director_respects_video_only_mode() {
        val director = StoryDirectorEngine()
        val plan = director.buildStoryPlan(
            prompt = "রাতের বৃষ্টির শহর ও নিয়ন আলো",
            style = TrendingStyle.VIRAL_FAST_CUT,
            targetDurationSeconds = 30,
            mediaMixMode = MediaMixMode.VIDEO_ONLY
        )
        assertTrue(plan.scenes.none { it.preferImage })
    }

    @Test
    fun quality_checker_honors_prefer_image_and_skips_duplicates() {
        val checker = FootageQualityChecker()
        val img = StockMediaItem(
            id = "1",
            title = "Rain street",
            sourceName = "Wikimedia Commons",
            mediaType = StockMediaType.IMAGE,
            mediaUrl = "https://example.com/rain.jpg",
            thumbnailUrl = "https://example.com/rain.jpg",
            width = 1080,
            height = 720,
            durationSeconds = 6,
            licenseLabel = "CC0",
            qualityScore = 0,
            qualityBadge = ""
        )
        val vid = StockMediaItem(
            id = "2",
            title = "Rain storm street",
            sourceName = "NASA Library",
            mediaType = StockMediaType.VIDEO,
            mediaUrl = "https://example.com/rain.mp4",
            thumbnailUrl = "https://example.com/rain_thumb.jpg",
            width = 1280,
            height = 720,
            durationSeconds = 10,
            licenseLabel = "Public Domain",
            qualityScore = 0,
            qualityBadge = ""
        )

        val videoSelection = checker.evaluateAndSelect(
            candidates = listOf(img, vid),
            query = "rain storm",
            targetAspect = AspectRatioOption.LANDSCAPE_16_9,
            usedUrls = emptySet(),
            preferImage = false
        )
        assertEquals(ClipCheckStatus.VERIFIED_VIDEO, videoSelection.status)
        assertEquals("2", videoSelection.selected?.id)

        val imageSelection = checker.evaluateAndSelect(
            candidates = listOf(img, vid),
            query = "rain storm",
            targetAspect = AspectRatioOption.LANDSCAPE_16_9,
            usedUrls = emptySet(),
            preferImage = true
        )
        assertEquals(ClipCheckStatus.VERIFIED_MOTION_SLIDE, imageSelection.status)
        assertEquals("1", imageSelection.selected?.id)

        val duplicateSkipped = checker.evaluateAndSelect(
            candidates = listOf(img, vid),
            query = "rain storm",
            targetAspect = AspectRatioOption.LANDSCAPE_16_9,
            usedUrls = setOf("https://example.com/rain.mp4"),
            preferImage = false
        )
        assertEquals(ClipCheckStatus.VERIFIED_MOTION_SLIDE, duplicateSkipped.status)
        assertEquals("1", duplicateSkipped.selected?.id)
    }
}
