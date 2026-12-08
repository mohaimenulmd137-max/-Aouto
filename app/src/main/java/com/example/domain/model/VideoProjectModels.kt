package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class TrendingStyle(
    val displayNameBn: String,
    val displayNameEn: String,
    val taglineBn: String,
    val minClipSeconds: Int,
    val maxClipSeconds: Int
) {
    VIRAL_FAST_CUT(
        displayNameBn = "ভাইরাল ফাস্ট-কাট",
        displayNameEn = "Viral Fast-Cut",
        taglineBn = "২–৩ সেকেন্ডের দ্রুত কাট • Reels ও Shorts-এর জন্য সেরা",
        minClipSeconds = 2,
        maxClipSeconds = 3
    ),
    CINEMATIC_STORY(
        displayNameBn = "সিনেমাটিক স্টোরি",
        displayNameEn = "Cinematic Story",
        taglineBn = "৪–৬ সেকেন্ডের স্মুথ ও ড্রামাটিক কাট",
        minClipSeconds = 4,
        maxClipSeconds = 6
    ),
    INVESTIGATIVE_MYSTERY(
        displayNameBn = "অনুসন্ধানমূলক",
        displayNameEn = "Investigative",
        taglineBn = "রহস্যময় ও গভীর দৃশ্যের সাসপেন্স পেসিং",
        minClipSeconds = 3,
        maxClipSeconds = 5
    ),
    EMOTIONAL_MONTAGE(
        displayNameBn = "আবেগি মন্টাজ",
        displayNameEn = "Emotional Montage",
        taglineBn = "ধীর, শান্ত ও হৃদয়ছোঁয়া ভিজ্যুয়াল ধারা",
        minClipSeconds = 5,
        maxClipSeconds = 7
    ),
    DOCUMENTARY_BROLL(
        displayNameBn = "ডকুমেন্টারি",
        displayNameEn = "Documentary B-Roll",
        taglineBn = "৫–২০ মিনিটের লম্বা ফ্যাক্ট ও তথ্যচিত্র ভিডিও",
        minClipSeconds = 6,
        maxClipSeconds = 10
    )
}

@Serializable
enum class AspectRatioOption(
    val label: String,
    val subLabel: String,
    val outputWidth: Int,
    val outputHeight: Int
) {
    PORTRAIT_9_16(
        label = "9:16",
        subLabel = "Reels / Shorts",
        outputWidth = 720,
        outputHeight = 1280
    ),
    LANDSCAPE_16_9(
        label = "16:9",
        subLabel = "YouTube / FB",
        outputWidth = 1280,
        outputHeight = 720
    )
}

@Serializable
enum class StockMediaType {
    VIDEO,
    IMAGE
}

@Serializable
enum class ClipCheckStatus {
    VERIFIED_VIDEO,
    VERIFIED_MOTION_SLIDE,
    NEEDS_CLIP
}

@Serializable
data class StockMediaItem(
    val id: String,
    val title: String,
    val sourceName: String,
    val mediaType: StockMediaType,
    val mediaUrl: String,
    val thumbnailUrl: String,
    val width: Int,
    val height: Int,
    val durationSeconds: Int,
    val licenseLabel: String,
    val qualityScore: Int,
    val qualityBadge: String
)

@Serializable
data class VideoScene(
    val id: String,
    val index: Int,
    val sceneTitle: String,
    val searchQuery: String,
    val durationSeconds: Int,
    val selectedMedia: StockMediaItem? = null,
    val alternatives: List<StockMediaItem> = emptyList(),
    val checkStatus: ClipCheckStatus = ClipCheckStatus.NEEDS_CLIP,
    val checkNote: String = ""
)

@Serializable
data class VideoProject(
    val id: String,
    val prompt: String,
    val style: TrendingStyle,
    val aspectRatio: AspectRatioOption,
    val targetDurationSeconds: Int,
    val scenes: List<VideoScene>,
    val isSampleAiPlan: Boolean = true,
    val aiNotice: String = "",
    val exportedFilePath: String? = null,
    val exportedGalleryUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
