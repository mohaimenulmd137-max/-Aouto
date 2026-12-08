package com.example

import com.example.data.ai.OfflineSampleScenePlannerRepository
import com.example.data.network.FootageQualityChecker
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.ClipCheckStatus
import com.example.domain.model.StockMediaItem
import com.example.domain.model.StockMediaType
import com.example.domain.model.TrendingStyle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun offline_sample_planner_generates_scenes_matching_target_duration() = runTest {
        val planner = OfflineSampleScenePlannerRepository()
        val result = planner.planScenes(
            prompt = "রাতের বৃষ্টি, শহরের আলো এবং ভোরের সূর্যোদয়",
            style = TrendingStyle.VIRAL_FAST_CUT,
            targetDurationSeconds = 60
        )
        assertTrue(result.isSampleFallback)
        assertTrue(result.scenes.isNotEmpty())
        val totalDuration = result.scenes.sumOf { it.durationSeconds }
        assertTrue(totalDuration in 50..70)
    }

    @Test
    fun quality_checker_prioritizes_verified_hd_video_and_skips_duplicates() {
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
        val selection = checker.evaluateAndSelect(
            candidates = listOf(img, vid),
            query = "rain storm",
            targetAspect = AspectRatioOption.LANDSCAPE_16_9,
            usedUrls = emptySet()
        )
        assertEquals(ClipCheckStatus.VERIFIED_VIDEO, selection.status)
        assertEquals("2", selection.selected?.id)

        val secondSelection = checker.evaluateAndSelect(
            candidates = listOf(img, vid),
            query = "rain storm",
            targetAspect = AspectRatioOption.LANDSCAPE_16_9,
            usedUrls = setOf("https://example.com/rain.mp4")
        )
        assertEquals(ClipCheckStatus.VERIFIED_MOTION_SLIDE, secondSelection.status)
        assertEquals("1", secondSelection.selected?.id)
    }
}
