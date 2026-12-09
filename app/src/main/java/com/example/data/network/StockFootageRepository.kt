package com.example.data.network

import com.example.domain.model.AspectRatioOption
import com.example.domain.model.VideoScene
import java.io.File

class StockFootageRepository(
    private val searchClient: StockMediaSearchClient = StockMediaSearchClient(),
    private val qualityChecker: FootageQualityChecker = FootageQualityChecker()
) {
    suspend fun populateAndVerifyScenes(
        scenes: List<VideoScene>,
        aspectRatio: AspectRatioOption,
        excludedUrls: Set<String> = emptySet(),
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<VideoScene> {
        val usedUrls = excludedUrls.toMutableSet()
        val updated = mutableListOf<VideoScene>()

        for ((idx, scene) in scenes.withIndex()) {
            onProgress(idx + 1, scenes.size)
            var candidates = searchClient.searchSafeStockMedia(scene.searchQuery)
            if (candidates.none { it.mediaUrl !in usedUrls }) {
                val broadQuery = scene.searchQuery.split(" ").firstOrNull()?.takeIf { it.length > 2 } ?: "nature"
                candidates = searchClient.searchSafeStockMedia(broadQuery)
            }
            val checked = qualityChecker.evaluateAndSelect(
                candidates = candidates,
                query = scene.searchQuery,
                targetAspect = aspectRatio,
                usedUrls = usedUrls,
                preferImage = scene.preferImage
            )
            checked.selected?.let { usedUrls.add(it.mediaUrl) }
            updated.add(
                scene.copy(
                    selectedMedia = checked.selected,
                    alternatives = checked.alternatives,
                    checkStatus = checked.status,
                    checkNote = checked.note
                )
            )
        }
        return updated
    }

    suspend fun searchAlternativesForScene(
        query: String,
        aspectRatio: AspectRatioOption,
        excludedUrls: Set<String>,
        preferImage: Boolean = false
    ): CheckedClipSelection {
        val candidates = searchClient.searchSafeStockMedia(query)
        return qualityChecker.evaluateAndSelect(
            candidates = candidates,
            query = query,
            targetAspect = aspectRatio,
            usedUrls = excludedUrls,
            preferImage = preferImage
        )
    }

    suspend fun downloadClip(url: String, destination: File): Boolean {
        return searchClient.downloadFile(url, destination)
    }
}
