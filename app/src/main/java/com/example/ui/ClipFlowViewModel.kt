package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.FirebaseNotConfiguredException
import com.example.data.ai.GeminiScenePlannerRepository
import com.example.data.ai.OfflineSampleScenePlannerRepository
import com.example.data.ai.ScenePlannerAiRepository
import com.example.firebase.FirebaseInitManager
import com.example.firebase.FirebaseInitState
import com.example.data.local.ClipFlowDatabase
import com.example.data.local.VideoProjectRepository
import com.example.data.media.AssemblyProgress
import com.example.data.media.VideoAssemblyEngine
import com.example.data.network.StockFootageRepository
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.ClipCheckStatus
import com.example.domain.model.StockMediaItem
import com.example.domain.model.StockMediaType
import com.example.domain.model.TrendingStyle
import com.example.domain.model.VideoProject
import com.example.domain.model.VideoScene
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private const val TAG = "ClipFlowViewModel"

sealed interface GenerationStatus {
    data object Idle : GenerationStatus
    data class Planning(val message: String) : GenerationStatus
    data class FetchingFootage(val current: Int, val total: Int) : GenerationStatus
    data class Error(val message: String) : GenerationStatus
}

sealed interface ExportStatus {
    data object Idle : ExportStatus
    data class Downloading(val current: Int, val total: Int, val label: String) : ExportStatus
    data class Rendering(val percent: Int) : ExportStatus
    data class Completed(val filePath: String, val galleryUri: String?) : ExportStatus
    data class Error(val message: String) : ExportStatus
}

enum class AppTab {
    STUDIO,
    STORYBOARD,
    LIBRARY
}

class ClipFlowViewModel(application: Application) : AndroidViewModel(application) {

    private val aiPlanner: ScenePlannerAiRepository = GeminiScenePlannerRepository(application)
    private val offlinePlanner: ScenePlannerAiRepository = OfflineSampleScenePlannerRepository()
    private val footageRepository = StockFootageRepository()
    private val assemblyEngine = VideoAssemblyEngine(application, footageRepository)
    private val projectRepository = VideoProjectRepository(
        ClipFlowDatabase.getInstance(application).videoProjectDao()
    )

    val firebaseInitState: StateFlow<FirebaseInitState> = FirebaseInitManager.initState

    val savedProjects: StateFlow<List<VideoProject>> = projectRepository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _activeTab = MutableStateFlow(AppTab.STUDIO)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _promptInput = MutableStateFlow("")
    val promptInput: StateFlow<String> = _promptInput.asStateFlow()

    private val _selectedStyle = MutableStateFlow(TrendingStyle.VIRAL_FAST_CUT)
    val selectedStyle: StateFlow<TrendingStyle> = _selectedStyle.asStateFlow()

    private val _selectedAspect = MutableStateFlow(AspectRatioOption.PORTRAIT_9_16)
    val selectedAspect: StateFlow<AspectRatioOption> = _selectedAspect.asStateFlow()

    private val _selectedDurationSeconds = MutableStateFlow(60)
    val selectedDurationSeconds: StateFlow<Int> = _selectedDurationSeconds.asStateFlow()

    private val _generationStatus = MutableStateFlow<GenerationStatus>(GenerationStatus.Idle)
    val generationStatus: StateFlow<GenerationStatus> = _generationStatus.asStateFlow()

    private val _exportStatus = MutableStateFlow<ExportStatus>(ExportStatus.Idle)
    val exportStatus: StateFlow<ExportStatus> = _exportStatus.asStateFlow()

    private val _currentProject = MutableStateFlow<VideoProject?>(null)
    val currentProject: StateFlow<VideoProject?> = _currentProject.asStateFlow()

    private val _previewTitle = MutableStateFlow<String?>(null)
    val previewTitle: StateFlow<String?> = _previewTitle.asStateFlow()

    private val _previewUri = MutableStateFlow<String?>(null)
    val previewUri: StateFlow<String?> = _previewUri.asStateFlow()

    private val seenUrlsForRegeneration = mutableSetOf<String>()
    private var regenerationCounter = 0

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun updatePrompt(text: String) {
        _promptInput.value = text
        if (_generationStatus.value is GenerationStatus.Error) {
            _generationStatus.value = GenerationStatus.Idle
        }
    }

    fun selectStyle(style: TrendingStyle) {
        _selectedStyle.value = style
    }

    fun selectAspect(aspect: AspectRatioOption) {
        _selectedAspect.value = aspect
    }

    fun selectDuration(seconds: Int) {
        _selectedDurationSeconds.value = seconds
    }

    fun retryFirebaseInit() {
        FirebaseInitManager.initialize(getApplication())
        if (_generationStatus.value is GenerationStatus.Error) {
            _generationStatus.value = GenerationStatus.Idle
        }
    }

    fun createVideoPlan() {
        val prompt = _promptInput.value.trim()
        if (prompt.isBlank()) {
            _generationStatus.value = GenerationStatus.Error(
                "অনুগ্রহ করে আপনি কী ধরনের ভিডিও চান তা লিখুন।"
            )
            return
        }
        seenUrlsForRegeneration.clear()
        regenerationCounter = 0
        buildProjectInternal(
            prompt = prompt,
            style = _selectedStyle.value,
            aspect = _selectedAspect.value,
            targetSeconds = _selectedDurationSeconds.value,
            excludedUrls = emptySet(),
            useOfflinePlanner = false
        )
    }

    fun createVideoPlanWithoutAi() {
        val prompt = _promptInput.value.trim()
        if (prompt.isBlank()) {
            _generationStatus.value = GenerationStatus.Error(
                "অনুগ্রহ করে আপনি কী ধরনের ভিডিও চান তা লিখুন।"
            )
            return
        }
        seenUrlsForRegeneration.clear()
        regenerationCounter = 0
        buildProjectInternal(
            prompt = prompt,
            style = _selectedStyle.value,
            aspect = _selectedAspect.value,
            targetSeconds = _selectedDurationSeconds.value,
            excludedUrls = emptySet(),
            useOfflinePlanner = true
        )
    }

    fun regenerateCurrentProject() {
        val existing = _currentProject.value ?: return
        existing.scenes.mapNotNull { it.selectedMedia?.mediaUrl }.forEach {
            seenUrlsForRegeneration.add(it)
        }
        regenerationCounter += 1
        buildProjectInternal(
            prompt = existing.prompt,
            style = existing.style,
            aspect = existing.aspectRatio,
            targetSeconds = existing.targetDurationSeconds,
            excludedUrls = seenUrlsForRegeneration.toSet(),
            useOfflinePlanner = existing.isSampleAiPlan
        )
    }

    private fun buildProjectInternal(
        prompt: String,
        style: TrendingStyle,
        aspect: AspectRatioOption,
        targetSeconds: Int,
        excludedUrls: Set<String>,
        useOfflinePlanner: Boolean
    ) {
        viewModelScope.launch {
            _exportStatus.value = ExportStatus.Idle
            _generationStatus.value = GenerationStatus.Planning(
                "দৃশ্য পরিকল্পনা তৈরি হচ্ছে..."
            )
            try {
                val activePlanner = if (useOfflinePlanner) offlinePlanner else aiPlanner
                val plan = activePlanner.planScenes(
                    prompt = prompt,
                    style = style,
                    targetDurationSeconds = targetSeconds,
                    variationSeed = regenerationCounter
                )

                val plannedScenes = plan.scenes
                // Fetch unique chapter queries in parallel/sequence and map onto scenes cleanly
                val distinctQueries = plannedScenes.map { it.searchQuery }.distinct()
                val querySeeds = distinctQueries.mapIndexed { idx, q ->
                    VideoScene(
                        id = "seed_$idx",
                        index = idx + 1,
                        sceneTitle = q,
                        searchQuery = q,
                        durationSeconds = 5
                    )
                }

                val populatedSeeds = footageRepository.populateAndVerifyScenes(
                    scenes = querySeeds,
                    aspectRatio = aspect,
                    excludedUrls = excludedUrls
                ) { current, total ->
                    _generationStatus.value = GenerationStatus.FetchingFootage(current, total)
                }

                val mediaPoolByQuery = populatedSeeds.associateBy { it.searchQuery }
                val allVerifiedFallbackPool = populatedSeeds.mapNotNull { it.selectedMedia }

                val finalScenes = plannedScenes.mapIndexed { idx, scene ->
                    val seed = mediaPoolByQuery[scene.searchQuery]
                    val candidatePool = buildList {
                        seed?.selectedMedia?.let { add(it) }
                        seed?.alternatives?.let { addAll(it) }
                        addAll(allVerifiedFallbackPool)
                    }.distinctBy { it.mediaUrl }

                    val picked = if (candidatePool.isNotEmpty()) {
                        candidatePool[idx % candidatePool.size]
                    } else null

                    val alts = candidatePool.filter { it.mediaUrl != picked?.mediaUrl }.take(6)
                    val status = when {
                        picked == null -> ClipCheckStatus.NEEDS_CLIP
                        picked.mediaType == StockMediaType.VIDEO -> ClipCheckStatus.VERIFIED_VIDEO
                        else -> ClipCheckStatus.VERIFIED_MOTION_SLIDE
                    }
                    val note = picked?.let {
                        "${it.sourceName} • স্কোর ${it.qualityScore}/100"
                    } ?: "ফুটেজ পাওয়া যায়নি—নতুন কীওয়ার্ড দিন"

                    scene.copy(
                        selectedMedia = picked,
                        alternatives = alts,
                        checkStatus = status,
                        checkNote = note
                    )
                }

                val project = VideoProject(
                    id = UUID.randomUUID().toString(),
                    prompt = prompt,
                    style = style,
                    aspectRatio = aspect,
                    targetDurationSeconds = targetSeconds,
                    scenes = finalScenes,
                    isSampleAiPlan = plan.isSampleFallback,
                    aiNotice = plan.aiNotice
                )

                _currentProject.value = project
                projectRepository.saveProject(project)
                _generationStatus.value = GenerationStatus.Idle
                _activeTab.value = AppTab.STORYBOARD
            } catch (e: FirebaseNotConfiguredException) {
                Log.e(TAG, "Firebase not configured: ${e.message}", e)
                _generationStatus.value = GenerationStatus.Error(
                    e.message ?: "Firebase কনফিগারেশন পাওয়া যায়নি।"
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini scene planning timed out", e)
                _generationStatus.value = GenerationStatus.Error(
                    "AI দৃশ্য পরিকল্পনা করতে সময় বেশি নিয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed generating project", e)
                _generationStatus.value = GenerationStatus.Error(
                    e.localizedMessage ?: "ভিডিও পরিকল্পনা তৈরি করতে সমস্যা হয়েছে।"
                )
            }
        }
    }

    fun swapSceneClip(sceneId: String, newClip: StockMediaItem) {
        val project = _currentProject.value ?: return
        val updatedScenes = project.scenes.map { scene ->
            if (scene.id == sceneId) {
                val old = scene.selectedMedia
                val updatedAlts = (listOfNotNull(old) + scene.alternatives)
                    .filter { it.mediaUrl != newClip.mediaUrl }
                    .distinctBy { it.mediaUrl }
                    .take(6)
                val status = if (newClip.mediaType == StockMediaType.VIDEO) {
                    ClipCheckStatus.VERIFIED_VIDEO
                } else {
                    ClipCheckStatus.VERIFIED_MOTION_SLIDE
                }
                scene.copy(
                    selectedMedia = newClip,
                    alternatives = updatedAlts,
                    checkStatus = status,
                    checkNote = "${newClip.sourceName} • স্কোর ${newClip.qualityScore}/100"
                )
            } else {
                scene
            }
        }
        updateAndPersistProject(project.copy(scenes = updatedScenes, exportedFilePath = null))
    }

    fun searchSceneWithCustomQuery(sceneId: String, customQuery: String) {
        val project = _currentProject.value ?: return
        val trimmed = customQuery.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            val usedUrls = project.scenes.mapNotNull { it.selectedMedia?.mediaUrl }.toSet()
            val checked = footageRepository.searchAlternativesForScene(
                query = trimmed,
                aspectRatio = project.aspectRatio,
                excludedUrls = usedUrls
            )
            val updatedScenes = project.scenes.map { scene ->
                if (scene.id == sceneId) {
                    scene.copy(
                        searchQuery = trimmed,
                        selectedMedia = checked.selected ?: scene.selectedMedia,
                        alternatives = checked.alternatives.ifEmpty { scene.alternatives },
                        checkStatus = if (checked.selected != null) checked.status else scene.checkStatus,
                        checkNote = checked.note
                    )
                } else {
                    scene
                }
            }
            updateAndPersistProject(project.copy(scenes = updatedScenes, exportedFilePath = null))
        }
    }

    fun adjustSceneDuration(sceneId: String, deltaSeconds: Int) {
        val project = _currentProject.value ?: return
        val updatedScenes = project.scenes.map { scene ->
            if (scene.id == sceneId) {
                val nextDuration = (scene.durationSeconds + deltaSeconds).coerceIn(2, 30)
                scene.copy(durationSeconds = nextDuration)
            } else {
                scene
            }
        }
        updateAndPersistProject(project.copy(scenes = updatedScenes, exportedFilePath = null))
    }

    fun moveScene(sceneId: String, moveUp: Boolean) {
        val project = _currentProject.value ?: return
        val mutable = project.scenes.toMutableList()
        val index = mutable.indexOfFirst { it.id == sceneId }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in mutable.indices) return
        val item = mutable.removeAt(index)
        mutable.add(targetIndex, item)
        val reindexed = mutable.mapIndexed { idx, s -> s.copy(index = idx + 1) }
        updateAndPersistProject(project.copy(scenes = reindexed, exportedFilePath = null))
    }

    fun removeScene(sceneId: String) {
        val project = _currentProject.value ?: return
        if (project.scenes.size <= 1) return
        val filtered = project.scenes.filterNot { it.id == sceneId }
            .mapIndexed { idx, s -> s.copy(index = idx + 1) }
        updateAndPersistProject(project.copy(scenes = filtered, exportedFilePath = null))
    }

    private fun updateAndPersistProject(updated: VideoProject) {
        _currentProject.value = updated
        _exportStatus.value = ExportStatus.Idle
        viewModelScope.launch {
            projectRepository.saveProject(updated)
        }
    }

    fun exportAndDownloadCurrentProject() {
        val project = _currentProject.value ?: return
        viewModelScope.launch {
            _exportStatus.value = ExportStatus.Downloading(0, 1, "প্রস্তুতি চলছে...")
            try {
                val result = assemblyEngine.assembleAndExport(project) { progress ->
                    when (progress) {
                        is AssemblyProgress.Downloading -> {
                            _exportStatus.value = ExportStatus.Downloading(
                                progress.current,
                                progress.total,
                                progress.label
                            )
                        }
                        is AssemblyProgress.Rendering -> {
                            _exportStatus.value = ExportStatus.Rendering(progress.percent)
                        }
                    }
                }
                val savedProject = project.copy(
                    exportedFilePath = result.exportedFile.absolutePath,
                    exportedGalleryUri = result.galleryUri?.toString()
                )
                _currentProject.value = savedProject
                projectRepository.saveProject(savedProject)
                _exportStatus.value = ExportStatus.Completed(
                    filePath = result.exportedFile.absolutePath,
                    galleryUri = result.galleryUri?.toString()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video export failed", e)
                _exportStatus.value = ExportStatus.Error(
                    e.localizedMessage ?: "ভিডিও এক্সপোর্ট করতে সমস্যা হয়েছে।"
                )
            }
        }
    }

    fun openSavedProject(project: VideoProject) {
        _currentProject.value = project
        _exportStatus.value = if (project.exportedFilePath != null && File(project.exportedFilePath).exists()) {
            ExportStatus.Completed(project.exportedFilePath, project.exportedGalleryUri)
        } else {
            ExportStatus.Idle
        }
        _activeTab.value = AppTab.STORYBOARD
    }

    fun deleteSavedProject(project: VideoProject) {
        viewModelScope.launch {
            project.exportedFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
            projectRepository.deleteProject(project.id)
            if (_currentProject.value?.id == project.id) {
                _currentProject.value = null
                _exportStatus.value = ExportStatus.Idle
            }
        }
    }

    fun openPreview(title: String, uri: String) {
        _previewTitle.value = title
        _previewUri.value = uri
    }

    fun closePreview() {
        _previewTitle.value = null
        _previewUri.value = null
    }

    fun createShareIntent(filePath: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        val context = getApplication<Application>()
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Created with ClipFlow")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "ভিডিও শেয়ার করুন")
    }
}
