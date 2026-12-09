package com.example.data.network

import com.example.domain.model.AspectRatioOption
import com.example.domain.model.ClipCheckStatus
import com.example.domain.model.StockMediaItem
import com.example.domain.model.StockMediaType

data class CheckedClipSelection(
    val selected: StockMediaItem?,
    val alternatives: List<StockMediaItem>,
    val status: ClipCheckStatus,
    val note: String
)

class FootageQualityChecker {

    fun evaluateAndSelect(
        candidates: List<StockMediaItem>,
        query: String,
        targetAspect: AspectRatioOption,
        usedUrls: Set<String>,
        preferImage: Boolean = false
    ): CheckedClipSelection {
        val queryTokens = query.lowercase().split(" ", ",", ".").filter { it.length >= 3 }

        val validCandidates = candidates
            .filter { item ->
                item.mediaUrl.startsWith("https://") &&
                    item.width >= 480 &&
                    item.mediaUrl !in usedUrls
            }
            .map { item ->
                var score = 0
                score += if (preferImage) {
                    if (item.mediaType == StockMediaType.IMAGE) 45 else 28
                } else {
                    if (item.mediaType == StockMediaType.VIDEO) 45 else 24
                }

                if (item.width >= 720) score += 20
                val isPortrait = item.height > item.width
                val wantsPortrait = targetAspect == AspectRatioOption.PORTRAIT_9_16
                score += if (isPortrait == wantsPortrait) 15 else 5

                val lowerTitle = item.title.lowercase()
                val matches = queryTokens.count { token -> token in lowerTitle }
                score += (matches * 8).coerceAtMost(20)

                val badge = when {
                    item.mediaType == StockMediaType.VIDEO && item.width >= 720 -> "Verified HD Video"
                    item.mediaType == StockMediaType.VIDEO -> "Verified MP4"
                    else -> "Cinematic Motion Photo"
                }
                item.copy(qualityScore = score.coerceIn(0, 100), qualityBadge = badge)
            }
            .sortedByDescending { it.qualityScore }

        val selected = validCandidates.firstOrNull()
        val alternatives = validCandidates.drop(1).take(6)

        return when {
            selected == null -> CheckedClipSelection(
                selected = null,
                alternatives = emptyList(),
                status = ClipCheckStatus.NEEDS_CLIP,
                note = "কোনো নিরাপদ ফুটেজ পাওয়া যায়নি—কীওয়ার্ড বদলে আবার খুঁজুন"
            )
            selected.mediaType == StockMediaType.VIDEO -> CheckedClipSelection(
                selected = selected,
                alternatives = alternatives,
                status = ClipCheckStatus.VERIFIED_VIDEO,
                note = "${selected.sourceName} • স্কোর ${selected.qualityScore}/100"
            )
            else -> CheckedClipSelection(
                selected = selected,
                alternatives = alternatives,
                status = ClipCheckStatus.VERIFIED_MOTION_SLIDE,
                note = "${selected.sourceName} • মোশন ফটোগ্রাফি (${selected.qualityScore}/100)"
            )
        }
    }
}
