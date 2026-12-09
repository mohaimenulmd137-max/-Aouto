package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.FirebaseInitManager
import com.example.ui.AppTab
import com.example.ui.ClipFlowViewModel
import com.example.ui.components.VideoPreviewDialog
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.StoryboardScreen
import com.example.ui.screens.StudioCreateScreen
import com.example.ui.theme.ClipFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseInitManager.initialize(this, intent)
        enableEdgeToEdge()
        setContent {
            ClipFlowTheme {
                ClipFlowApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        FirebaseInitManager.initialize(this, intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipFlowApp(
    viewModel: ClipFlowViewModel = viewModel()
) {
    val context = LocalContext.current
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val prompt by viewModel.promptInput.collectAsStateWithLifecycle()
    val selectedStyle by viewModel.selectedStyle.collectAsStateWithLifecycle()
    val selectedAspect by viewModel.selectedAspect.collectAsStateWithLifecycle()
    val selectedDuration by viewModel.selectedDurationSeconds.collectAsStateWithLifecycle()
    val generationStatus by viewModel.generationStatus.collectAsStateWithLifecycle()
    val firebaseInitState by viewModel.firebaseInitState.collectAsStateWithLifecycle()
    val exportStatus by viewModel.exportStatus.collectAsStateWithLifecycle()
    val currentProject by viewModel.currentProject.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val previewTitle by viewModel.previewTitle.collectAsStateWithLifecycle()
    val previewUri by viewModel.previewUri.collectAsStateWithLifecycle()

    if (activeTab != AppTab.STUDIO) {
        BackHandler {
            viewModel.selectTab(AppTab.STUDIO)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = when (activeTab) {
                                AppTab.STUDIO -> "ClipFlow স্টুডিও"
                                AppTab.STORYBOARD -> "স্টোরিবোর্ড ও এক্সপোর্ট"
                                AppTab.LIBRARY -> "আমার ভিডিওসমূহ"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (activeTab) {
                    AppTab.STUDIO -> StudioCreateScreen(
                        prompt = prompt,
                        selectedStyle = selectedStyle,
                        selectedAspect = selectedAspect,
                        selectedDurationSeconds = selectedDuration,
                        generationStatus = generationStatus,
                        firebaseInitState = firebaseInitState,
                        onPromptChange = viewModel::updatePrompt,
                        onStyleSelect = viewModel::selectStyle,
                        onAspectSelect = viewModel::selectAspect,
                        onDurationSelect = viewModel::selectDuration,
                        onGenerateClick = viewModel::createVideoPlan,
                        onGenerateWithoutAiClick = viewModel::createVideoPlanWithoutAi,
                        onRetryFirebaseInit = viewModel::retryFirebaseInit,
                        modifier = Modifier.weight(1f)
                    )
                    AppTab.STORYBOARD -> StoryboardScreen(
                        project = currentProject,
                        generationStatus = generationStatus,
                        exportStatus = exportStatus,
                        onGoToStudio = { viewModel.selectTab(AppTab.STUDIO) },
                        onRegenerate = viewModel::regenerateCurrentProject,
                        onExportVideo = viewModel::exportAndDownloadCurrentProject,
                        onPreviewMedia = viewModel::openPreview,
                        onShareExported = { path ->
                            viewModel.createShareIntent(path)?.let { context.startActivity(it) }
                        },
                        onSwapClip = viewModel::swapSceneClip,
                        onCustomSearchScene = viewModel::searchSceneWithCustomQuery,
                        onAdjustDuration = viewModel::adjustSceneDuration,
                        onMoveScene = viewModel::moveScene,
                        onRemoveScene = viewModel::removeScene,
                        modifier = Modifier.weight(1f)
                    )
                    AppTab.LIBRARY -> LibraryScreen(
                        projects = savedProjects,
                        onGoToStudio = { viewModel.selectTab(AppTab.STUDIO) },
                        onOpenProject = viewModel::openSavedProject,
                        onPlayExported = viewModel::openPreview,
                        onShareExported = { path ->
                            viewModel.createShareIntent(path)?.let { context.startActivity(it) }
                        },
                        onDeleteProject = viewModel::deleteSavedProject,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    val activePreviewUri = previewUri
    if (activePreviewUri != null) {
        VideoPreviewDialog(
            title = previewTitle ?: "প্রিভিউ",
            mediaUri = activePreviewUri,
            onDismiss = viewModel::closePreview
        )
    }
}

private fun tabLabel(tab: AppTab): String = when (tab) {
    AppTab.STUDIO -> "স্টুডিও"
    AppTab.STORYBOARD -> "স্টোরিবোর্ড"
    AppTab.LIBRARY -> "ডাউনলোড"
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.STUDIO -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    AppTab.STORYBOARD -> if (selected) Icons.Filled.VideoSettings else Icons.Outlined.VideoSettings
    AppTab.LIBRARY -> if (selected) Icons.Filled.FolderCopy else Icons.Outlined.FolderCopy
}
