package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.TrendingStyle
import com.example.firebase.FirebaseConfigSnapshot
import com.example.firebase.FirebaseInitState
import com.example.ui.GenerationStatus
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldVerified

private val samplePrompts = listOf(
    "রাতের বৃষ্টির শহর, নিয়ন আলো এবং সকালের সূর্যোদয়",
    "মহাকাশ, পৃথিবীর দৃশ্য এবং রহস্যময় তারা",
    "সমুদ্রের ঢেউ, পাহাড়ের কুয়াশা ও শান্ত প্রকৃতি",
    "গভীর অরণ্য, অন্ধকার মেঘ এবং অনুসন্ধানের যাত্রা"
)

private val durationOptions = listOf(
    30 to "৩০ সেকেন্ড",
    60 to "১ মিনিট",
    180 to "৩ মিনিট",
    300 to "৫ মিনিট",
    600 to "১০ মিনিট",
    900 to "১৫ মিনিট",
    1200 to "২০ মিনিট"
)

@Composable
fun StudioCreateScreen(
    prompt: String,
    selectedStyle: TrendingStyle,
    selectedAspect: AspectRatioOption,
    selectedDurationSeconds: Int,
    generationStatus: GenerationStatus,
    firebaseInitState: FirebaseInitState,
    onPromptChange: (String) -> Unit,
    onStyleSelect: (TrendingStyle) -> Unit,
    onAspectSelect: (AspectRatioOption) -> Unit,
    onDurationSelect: (Int) -> Unit,
    onGenerateClick: () -> Unit,
    onGenerateWithoutAiClick: () -> Unit,
    onRetryFirebaseInit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLoading = generationStatus is GenerationStatus.Planning ||
        generationStatus is GenerationStatus.FetchingFootage

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero Studio Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero),
                    contentDescription = "ClipFlow ভিডিও স্টুডিও ব্যানার",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = EmeraldVerified,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "১০০% নিরাপদ ফ্রি ফুটেজ • ভয়েসওভার ছাড়া",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Text(
                        text = "আপনার আইডিয়া লিখুন, বাকিটা ClipFlow করবে",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "দৃশ্য অনুযায়ী কপিরাইট-মুক্ত ফুটেজ খুঁজে ট্রেন্ডিং স্টাইলে MP4 তৈরি ও ডাউনলোড",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Firebase Initialization Status & Diagnostics
            FirebaseInitStatusBanner(
                state = firebaseInitState,
                isBusy = isLoading,
                onRetry = onRetryFirebaseInit,
                onContinueOffline = onGenerateWithoutAiClick
            )

            // Prompt Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "১. কী ধরনের ফুটেজ ও দৃশ্য চান?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                OutlinedTextField(
                    value = prompt,
                    onValueChange = onPromptChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prompt_input"),
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isLoading,
                    placeholder = {
                        Text(
                            text = "উদাহরণ: রাতের বৃষ্টি, শহরের নিয়ন আলো, এরপর পাহাড়ের কুয়াশা আর সকালের সূর্যোদয়...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(samplePrompts) { sample ->
                        SuggestionChip(
                            onClick = { if (!isLoading) onPromptChange(sample) },
                            label = {
                                Text(
                                    text = sample,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        )
                    }
                }
            }

            // Trending Style Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "২. ট্রেন্ডিং এডিটিং স্টাইল বেছে নিন",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(TrendingStyle.entries) { style ->
                        val isSelected = style == selectedStyle
                        Card(
                            modifier = Modifier
                                .width(205.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = !isLoading) { onStyleSelect(style) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = style.displayNameEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else CyanPulse
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "নির্বাচিত",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = style.displayNameBn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = style.taglineBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Aspect Ratio & Duration Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "৩. সাইজ ও সময়সীমা",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AspectRatioOption.entries.forEach { aspect ->
                        val isSelected = aspect == selectedAspect
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !isLoading) { onAspectSelect(aspect) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) CyanPulse else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (aspect == AspectRatioOption.PORTRAIT_9_16) {
                                        Icons.Default.CropPortrait
                                    } else {
                                        Icons.Default.CropLandscape
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) CyanPulse else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column {
                                    Text(
                                        text = aspect.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = aspect.subLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(durationOptions) { (seconds, label) ->
                        val selected = selectedDurationSeconds == seconds
                        FilterChip(
                            selected = selected,
                            onClick = { if (!isLoading) onDurationSelect(seconds) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            // Progress / Error feedback
            AnimatedVisibility(visible = generationStatus !is GenerationStatus.Idle) {
                when (generationStatus) {
                    is GenerationStatus.Planning -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = generationStatus.message,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    is GenerationStatus.FetchingFootage -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "নিরাপদ ফুটেজ খোঁজা ও যাচাই চলছে (${generationStatus.current}/${generationStatus.total})...",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                LinearProgressIndicator(
                                    progress = {
                                        generationStatus.current.toFloat() /
                                            generationStatus.total.coerceAtLeast(1)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    is GenerationStatus.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = generationStatus.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    GenerationStatus.Idle -> Unit
                }
            }

            // Primary Action CTA
            Button(
                onClick = onGenerateClick,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("create_video_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "ফুটেজ যাচাই ও সাজানো হচ্ছে...",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "ফুটেজ খুঁজে ভিডিও সাজাও",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FirebaseInitStatusBanner(
    state: FirebaseInitState,
    isBusy: Boolean,
    onRetry: () -> Unit,
    onContinueOffline: () -> Unit
) {
    when (state) {
        FirebaseInitState.Checking -> {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Firebase AI কনফিগারেশন যাচাই হচ্ছে...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        is FirebaseInitState.Ready -> {
            Surface(
                color = EmeraldVerified.copy(alpha = 0.1f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldVerified.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldVerified,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Gemini AI সক্রিয় • প্রজেক্ট: ${state.config.projectId ?: "Ready"} • ${state.appCheckMode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldVerified,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        is FirebaseInitState.MissingConfig -> {
            FirebaseErrorDiagnosticCard(
                title = "Firebase কনফিগারেশন পাওয়া যায়নি",
                reason = state.reason,
                config = state.config,
                technicalDetail = "Missing keys: ${state.config.missingKeys.joinToString(", ")}",
                isBusy = isBusy,
                onRetry = onRetry,
                onContinueOffline = onContinueOffline
            )
        }
        is FirebaseInitState.Failed -> {
            FirebaseErrorDiagnosticCard(
                title = "Firebase চালু হতে ব্যর্থ হয়েছে",
                reason = state.reason,
                config = state.config,
                technicalDetail = state.technicalDetail,
                isBusy = isBusy,
                onRetry = onRetry,
                onContinueOffline = onContinueOffline
            )
        }
    }
}

@Composable
private fun FirebaseErrorDiagnosticCard(
    title: String,
    reason: String,
    config: FirebaseConfigSnapshot?,
    technicalDetail: String,
    isBusy: Boolean,
    onRetry: () -> Unit,
    onContinueOffline: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = AmberHighlight.copy(alpha = 0.12f)
        ),
        border = BorderStroke(1.dp, AmberHighlight.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("firebase_diagnostic_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = AmberHighlight
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = AmberHighlight
                )
            }
            Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (config != null) {
                Text(
                    text = "Package: ${config.packageName} | AppID: ${if (config.hasGoogleAppId) "OK" else "Missing"} | ApiKey: ${if (config.hasGoogleApiKey) "OK" else "Missing"} | ProjectID: ${if (config.hasProjectId) "OK" else "Missing"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (technicalDetail.isNotBlank()) {
                Text(
                    text = technicalDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("আবার যাচাই", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onContinueOffline,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1.3f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("AI ছাড়া ফুটেজে বানান", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
