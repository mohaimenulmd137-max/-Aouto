package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.ClipCheckStatus
import com.example.domain.model.StockMediaItem
import com.example.domain.model.VideoProject
import com.example.domain.model.VideoScene
import com.example.ui.ExportStatus
import com.example.ui.GenerationStatus
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldVerified

@Composable
fun StoryboardScreen(
    project: VideoProject?,
    generationStatus: GenerationStatus,
    exportStatus: ExportStatus,
    onGoToStudio: () -> Unit,
    onRegenerate: () -> Unit,
    onExportVideo: () -> Unit,
    onPreviewMedia: (title: String, url: String) -> Unit,
    onShareExported: (filePath: String) -> Unit,
    onSwapClip: (sceneId: String, clip: StockMediaItem) -> Unit,
    onCustomSearchScene: (sceneId: String, query: String) -> Unit,
    onCycleCameraMotion: (sceneId: String) -> Unit,
    onCycleVfxGrade: (sceneId: String) -> Unit,
    onAdjustDuration: (sceneId: String, delta: Int) -> Unit,
    onMoveScene: (sceneId: String, moveUp: Boolean) -> Unit,
    onRemoveScene: (sceneId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (project == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MovieCreation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "এখনও কোনো ভিডিও প্রজেক্ট তৈরি হয়নি",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "স্টুডিও ট্যাবে গিয়ে আপনার পছন্দের গল্প বা বিষয় লিখুন এবং প্রো এডিটিংয়ে ভিডিও তৈরি করুন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onGoToStudio) {
                    Text("স্টুডিওতে যান")
                }
            }
        }
        return
    }

    var searchDialogScene by remember { mutableStateOf<VideoScene?>(null) }
    var searchQueryText by remember { mutableStateOf("") }

    val totalPlannedSec = project.scenes.sumOf { it.durationSeconds }
    val formattedDuration = remember(totalPlannedSec) {
        val m = totalPlannedSec / 60
        val s = totalPlannedSec % 60
        String.format("%02d:%02d", m, s)
    }

    val isRegenerating = generationStatus is GenerationStatus.Planning ||
        generationStatus is GenerationStatus.FetchingFootage
    val isExporting = exportStatus is ExportStatus.Downloading ||
        exportStatus is ExportStatus.Rendering

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 5-Act Story Direction Summary Banner
                if (project.aiNotice.isNotBlank() || project.detectedMoodLabel.isNotBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = CyanPulse,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = project.aiNotice.ifBlank {
                                        "${project.detectedMoodLabel} • ৫-অ্যাক্ট প্রো স্টোরি ফ্লো"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Header Summary + Regenerate
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = project.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = project.style.displayNameBn, color = MaterialTheme.colorScheme.primary)
                                StatusPill(text = project.aspectRatio.label, color = CyanPulse)
                                StatusPill(text = "${project.scenes.size} দৃশ্য • $formattedDuration", color = EmeraldVerified)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onRegenerate,
                                    enabled = !isRegenerating && !isExporting,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("regenerate_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("নতুন ফুটেজে সাজাও")
                                }
                            }
                        }
                    }
                }

                // Ready-Made Exported Video Card (if completed)
                if (exportStatus is ExportStatus.Completed) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = EmeraldVerified.copy(alpha = 0.12f)
                            ),
                            border = BorderStroke(1.5.dp, EmeraldVerified)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldVerified
                                    )
                                    Text(
                                        text = "ভিডিও তৈরি ও ডাউনলোড সম্পন্ন!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldVerified
                                    )
                                }
                                Text(
                                    text = "আপনার প্রো VFX ও ক্যামেরা মোশনসহ MP4 ভিডিওটি Movies/ClipFlow গ্যালারিতে সেভ হয়েছে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onPreviewMedia("তৈরি ভিডিও প্রিভিউ", exportStatus.filePath)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("ভিডিও দেখুন")
                                    }
                                    FilledTonalButton(
                                        onClick = { onShareExported(exportStatus.filePath) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("শেয়ার করুন")
                                    }
                                }
                            }
                        }
                    }
                }

                // Scene Timeline Items
                items(project.scenes, key = { it.id }) { scene ->
                    SceneEditorCard(
                        scene = scene,
                        canMoveUp = scene.index > 1,
                        canMoveDown = scene.index < project.scenes.size,
                        canDelete = project.scenes.size > 1,
                        enabled = !isExporting && !isRegenerating,
                        onPreview = { media ->
                            onPreviewMedia(scene.sceneTitle, media.mediaUrl)
                        },
                        onSwapClip = { clip -> onSwapClip(scene.id, clip) },
                        onOpenCustomSearch = {
                            searchDialogScene = scene
                            searchQueryText = scene.searchQuery
                        },
                        onCycleCameraMotion = { onCycleCameraMotion(scene.id) },
                        onCycleVfxGrade = { onCycleVfxGrade(scene.id) },
                        onAdjustDuration = { delta -> onAdjustDuration(scene.id, delta) },
                        onMoveUp = { onMoveScene(scene.id, true) },
                        onMoveDown = { onMoveScene(scene.id, false) },
                        onDelete = { onRemoveScene(scene.id) }
                    )
                }
            }

            // Bottom Sticky Export Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (exportStatus) {
                        is ExportStatus.Downloading -> {
                            Text(
                                text = "নিরাপদ ক্লিপ ডাউনলোড হচ্ছে (${exportStatus.current}/${exportStatus.total}): ${exportStatus.label}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = {
                                    exportStatus.current.toFloat() / exportStatus.total.coerceAtLeast(1)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        is ExportStatus.Rendering -> {
                            Text(
                                text = "ক্যামেরা মোশন, VFX ও MP4 রেন্ডারিং চলছে... ${exportStatus.percent}%",
                                style = MaterialTheme.typography.bodySmall
                            )
                            LinearProgressIndicator(
                                progress = { (exportStatus.percent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        is ExportStatus.Error -> {
                            Text(
                                text = exportStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> Unit
                    }

                    Button(
                        onClick = onExportVideo,
                        enabled = !isExporting && !isRegenerating && project.scenes.any { it.selectedMedia != null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("export_video_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isExporting) {
                                "প্রো ভিডিও রেন্ডার হচ্ছে..."
                            } else {
                                "প্রো VFX সহ MP4 তৈরি ও ডাউনলোড করো"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Custom keyword search dialog for a scene
    val activeDialogScene = searchDialogScene
    if (activeDialogScene != null) {
        AlertDialog(
            onDismissRequest = { searchDialogScene = null },
            title = { Text("দৃশ্য ${activeDialogScene.index}-এর ফুটেজ বদলান") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ইংরেজিতে কীওয়ার্ড লিখলে সেরা কপিরাইট-মুক্ত ফুটেজ পাওয়া যাবে (যেমন: ocean waves, night city, mountain mist):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = searchQueryText,
                        onValueChange = { searchQueryText = it },
                        singleLine = true,
                        label = { Text("সার্চ কীওয়ার্ড") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCustomSearchScene(activeDialogScene.id, searchQueryText)
                        searchDialogScene = null
                    }
                ) {
                    Text("খুঁজুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { searchDialogScene = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun SceneEditorCard(
    scene: VideoScene,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canDelete: Boolean,
    enabled: Boolean,
    onPreview: (StockMediaItem) -> Unit,
    onSwapClip: (StockMediaItem) -> Unit,
    onOpenCustomSearch: () -> Unit,
    onCycleCameraMotion: () -> Unit,
    onCycleVfxGrade: () -> Unit,
    onAdjustDuration: (Int) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val selected = scene.selectedMedia
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail with play overlay
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(enabled = selected != null) {
                            selected?.let(onPreview)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected != null) {
                        AsyncImage(
                            model = selected.thumbnailUrl,
                            contentDescription = scene.sceneTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "ক্লিপ দেখুন",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "ক্লিপ নেই",
                            tint = AmberHighlight
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "#${scene.index}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = scene.sceneTitle,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val statusColor = when (scene.checkStatus) {
                        ClipCheckStatus.VERIFIED_VIDEO -> EmeraldVerified
                        ClipCheckStatus.VERIFIED_MOTION_SLIDE -> CyanPulse
                        ClipCheckStatus.NEEDS_CLIP -> AmberHighlight
                    }
                    Text(
                        text = selected?.qualityBadge ?: "ক্লিপ নেই",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                    Text(
                        text = scene.checkNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Camera Motion + VFX Color Grade Chips (tap to cycle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InteractiveEffectPill(
                    icon = Icons.Default.Videocam,
                    label = scene.cameraMotion.label,
                    color = CyanPulse,
                    enabled = enabled,
                    onClick = onCycleCameraMotion
                )
                InteractiveEffectPill(
                    icon = Icons.Default.ColorLens,
                    label = scene.vfxGrade.label,
                    color = MaterialTheme.colorScheme.primary,
                    enabled = enabled,
                    onClick = onCycleVfxGrade
                )
            }

            // Duration & Reorder Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onAdjustDuration(-1) },
                        enabled = enabled && scene.durationSeconds > 2,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "সময় কমান")
                    }
                    Text(
                        text = "${scene.durationSeconds}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { onAdjustDuration(1) },
                        enabled = enabled && scene.durationSeconds < 45,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "সময় বাড়ান")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenCustomSearch,
                        enabled = enabled,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "নতুন ফুটেজ খুঁজুন")
                    }
                    IconButton(
                        onClick = onMoveUp,
                        enabled = enabled && canMoveUp,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "উপরে তুলুন")
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = enabled && canMoveDown,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "নিচে নামান")
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = enabled && canDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "দৃশ্য বাদ দিন",
                            tint = if (canDelete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Quick Swap Alternative Thumbnails
            if (scene.alternatives.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "অন্য ফুটেজ দিয়ে বদলান (১ ক্লিকে):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(scene.alternatives, key = { it.id }) { alt ->
                            Box(
                                modifier = Modifier
                                    .size(width = 76.dp, height = 52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                    .clickable(enabled = enabled) { onSwapClip(alt) }
                            ) {
                                AsyncImage(
                                    model = alt.thumbnailUrl,
                                    contentDescription = alt.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveEffectPill(
    icon: ImageVector,
    label: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
