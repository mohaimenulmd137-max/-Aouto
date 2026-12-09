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
enum class StoryMood(
    val labelBn: String,
    val badgeEn: String
) {
    MYSTERY_TENSION("রহস্য ও সাসপেন্স", "Mystery Tension"),
    EMOTIONAL_WARMTH("আবেগ ও গল্প", "Emotional Story"),
    HIGH_ENERGY_ACTION("গতি ও রোমাঞ্চ", "Dynamic Action"),
    NATURE_SERENE("প্রকৃতি ও প্রশান্তি", "Serene Nature"),
    COSMIC_DISCOVERY("অনুসন্ধান ও তথ্য", "Discovery Arc")
}

@Serializable
enum class StoryAct(val labelBn: String) {
    HOOK("Act 1 • সূচনা (Hook)"),
    SETUP("Act 2 • প্রেক্ষাপট (Setup)"),
    TENSION("Act 3 • টেনশন (Tension)"),
    CLIMAX("Act 4 • ক্লাইম্যাক্স (Climax)"),
    OUTRO("Act 5 • সমাপ্তি (Outro)")
}

@Serializable
enum class CameraMotion(val label: String) {
    PUSH_IN("Zoom In"),
    PULL_OUT("Pull Out"),
    PAN_LEFT("Pan ←"),
    PAN_RIGHT("Pan →"),
    WHIP_ZOOM("Whip Cut")
}

@Serializable
enum class VfxGrade(val label: String) {
    CINEMA_TEAL_AMBER("Teal & Amber"),
    NOIR_MYSTERY("Noir Suspense"),
    GOLDEN_EMOTION("Golden Warmth"),
    VIVID_NATURE("Vivid Cinema"),
    CRISP_DOCUMENTARY("Crisp Doc")
}

@Serializable
enum class MediaMixMode(val labelBn: String) {
    VIDEO_AND_IMAGES("ভিডিও + ইমেজ মিক্স (প্রো)"),
    VIDEO_ONLY("শুধু ভিডিও ফুটেজ")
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
    val storyAct: StoryAct = StoryAct.SETUP,
    val cameraMotion: CameraMotion = CameraMotion.PUSH_IN,
    val vfxGrade: VfxGrade = VfxGrade.CINEMA_TEAL_AMBER,
    val preferImage: Boolean = false,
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
    val detectedMoodLabel: String = "",
    val mediaMixMode: MediaMixMode = MediaMixMode.VIDEO_AND_IMAGES,
    val isSampleAiPlan: Boolean = false,
    val aiNotice: String = "",
    val exportedFilePath: String? = null,
    val exportedGalleryUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
