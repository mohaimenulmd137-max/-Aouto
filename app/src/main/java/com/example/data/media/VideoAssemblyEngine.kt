package com.example.data.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.network.StockFootageRepository
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.CameraMotion
import com.example.domain.model.StockMediaType
import com.example.domain.model.VfxGrade
import com.example.domain.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "VideoAssemblyEngine"

sealed interface AssemblyProgress {
    data class Downloading(val current: Int, val total: Int, val label: String) : AssemblyProgress
    data class Rendering(val percent: Int) : AssemblyProgress
}

data class AssemblyResult(
    val exportedFile: File,
    val galleryUri: Uri?
)

private data class PreparedSceneClip(
    val durationSeconds: Int,
    val file: File,
    val mediaType: StockMediaType,
    val cameraMotion: CameraMotion,
    val vfxGrade: VfxGrade
)

class VideoAssemblyEngine(
    private val context: Context,
    private val footageRepository: StockFootageRepository
) {
    suspend fun assembleAndExport(
        project: VideoProject,
        onProgress: (AssemblyProgress) -> Unit
    ): AssemblyResult {
        val clipsDir = File(context.cacheDir, "clips/${project.id}").apply { mkdirs() }
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outputFile = File(exportsDir, "clipflow_${project.id}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val activeScenes = project.scenes.filter { it.selectedMedia != null }
        require(activeScenes.isNotEmpty()) {
            "ভিডিও তৈরি করার জন্য কমপক্ষে একটি যাচাইকৃত ফুটেজ থাকতে হবে।"
        }

        // Cache downloaded clips by URL so repeated scenes in long videos reuse the local file
        val downloadedFilesByUrl = mutableMapOf<String, Pair<File, StockMediaType>>()
        val uniqueMedias = activeScenes.mapNotNull { it.selectedMedia }.distinctBy { it.mediaUrl }

        uniqueMedias.forEachIndexed { index, media ->
            onProgress(
                AssemblyProgress.Downloading(
                    current = index + 1,
                    total = uniqueMedias.size,
                    label = media.title.take(32)
                )
            )
            val ext = if (media.mediaType == StockMediaType.VIDEO) "mp4" else "jpg"
            val destFile = File(clipsDir, "clip_${media.id.hashCode()}.$ext")
            val success = if (destFile.exists() && destFile.length() > 1024L) {
                true
            } else {
                footageRepository.downloadClip(media.mediaUrl, destFile)
            }
            if (success) {
                downloadedFilesByUrl[media.mediaUrl] = destFile to media.mediaType
            }
        }

        val preparedScenes = activeScenes.mapNotNull { scene ->
            val media = scene.selectedMedia ?: return@mapNotNull null
            val local = downloadedFilesByUrl[media.mediaUrl] ?: return@mapNotNull null
            PreparedSceneClip(
                durationSeconds = scene.durationSeconds,
                file = local.first,
                mediaType = local.second,
                cameraMotion = scene.cameraMotion,
                vfxGrade = scene.vfxGrade
            )
        }

        require(preparedScenes.isNotEmpty()) {
            "ফুটেজ ডাউনলোড করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
        }

        val composition = buildComposition(preparedScenes, project.aspectRatio)
        runTransformerOnMain(composition, outputFile, onProgress)

        val galleryUri = withContext(Dispatchers.IO) {
            MediaStoreSaver.saveVideoToGallery(
                context = context,
                sourceMp4 = outputFile,
                displayTitle = "ClipFlow_${project.style.name}"
            )
        }

        return AssemblyResult(exportedFile = outputFile, galleryUri = galleryUri)
    }

    @OptIn(UnstableApi::class)
    private fun buildComposition(
        items: List<PreparedSceneClip>,
        aspectRatio: AspectRatioOption
    ): Composition {
        val presentationEffect = Presentation.createForWidthAndHeight(
            aspectRatio.outputWidth,
            aspectRatio.outputHeight,
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        )

        val editedItems = items.map { clip ->
            val requestedMs = (clip.durationSeconds * 1000L).coerceAtLeast(1500L)
            val fileUri = Uri.fromFile(clip.file)

            if (clip.mediaType == StockMediaType.VIDEO) {
                val actualDurationMs = readVideoDurationMs(clip.file)
                val safeEndMs = if (actualDurationMs > 1000L) {
                    minOf(requestedMs, actualDurationMs)
                } else {
                    requestedMs
                }
                val sceneEffects = VideoVfxFactory.buildSceneEffects(
                    presentation = presentationEffect,
                    durationMs = safeEndMs,
                    cameraMotion = clip.cameraMotion,
                    vfxGrade = clip.vfxGrade
                )
                val mediaItem = MediaItem.Builder()
                    .setUri(fileUri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(0L)
                            .setEndPositionMs(safeEndMs)
                            .build()
                    )
                    .build()
                EditedMediaItem.Builder(mediaItem)
                    .setRemoveAudio(true)
                    .setEffects(Effects(emptyList(), sceneEffects))
                    .build()
            } else {
                val sceneEffects = VideoVfxFactory.buildSceneEffects(
                    presentation = presentationEffect,
                    durationMs = requestedMs,
                    cameraMotion = clip.cameraMotion,
                    vfxGrade = clip.vfxGrade
                )
                val mediaItem = MediaItem.Builder()
                    .setUri(fileUri)
                    .setImageDurationMs(requestedMs)
                    .build()
                EditedMediaItem.Builder(mediaItem)
                    .setFrameRate(30)
                    .setRemoveAudio(true)
                    .setEffects(Effects(emptyList(), sceneEffects))
                    .build()
            }
        }

        val sequence = EditedMediaItemSequence.withVideoFrom(editedItems)
        return Composition.Builder(sequence).build()
    }

    private fun readVideoDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun runTransformerOnMain(
        composition: Composition,
        outputFile: File,
        onProgress: (AssemblyProgress) -> Unit
    ) = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine<Unit> { continuation ->
            val handler = Handler(Looper.getMainLooper())
            var finished = false
            lateinit var progressRunnable: Runnable

            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    finished = true
                    handler.removeCallbacks(progressRunnable)
                    onProgress(AssemblyProgress.Rendering(100))
                    if (continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    finished = true
                    handler.removeCallbacks(progressRunnable)
                    Log.e(TAG, "Transformer export failed", exportException)
                    if (continuation.isActive) {
                        continuation.resumeWithException(exportException)
                    }
                }
            }

            val transformer = Transformer.Builder(context)
                .addListener(listener)
                .build()

            val progressHolder = ProgressHolder()
            progressRunnable = object : Runnable {
                override fun run() {
                    if (finished) return
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(AssemblyProgress.Rendering(progressHolder.progress))
                    }
                    if (state != Transformer.PROGRESS_STATE_NOT_STARTED && !finished) {
                        handler.postDelayed(this, 350L)
                    }
                }
            }

            transformer.start(composition, outputFile.absolutePath)
            handler.postDelayed(progressRunnable, 350L)

            continuation.invokeOnCancellation {
                finished = true
                handler.removeCallbacks(progressRunnable)
                handler.post {
                    runCatching { transformer.cancel() }
                }
            }
        }
    }
}
