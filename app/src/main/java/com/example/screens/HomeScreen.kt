package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.components.AppBrandHeader
import com.example.components.EmptyStateCard
import com.example.components.LanguagePillBar
import com.example.components.LanguageSelectorSheet
import com.example.components.TranslationResultSection
import com.example.data.LanguageCatalog
import com.example.database.TranslationEntity
import com.example.models.SupportedLanguage
import com.example.ui.theme.WarningAmber
import com.example.utils.ClipboardHelper
import com.example.utils.ShareHelper
import com.example.utils.TimeFormatter
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.TranslatorViewModel

private const val MAX_INPUT_CHARS = 5000

@Composable
fun HomeScreen(
    viewModel: TranslatorViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateToVoice: () -> Unit,
    onNavigateToCamera: () -> Unit,
    onNavigateToImageTranslator: () -> Unit,
    onNavigateToConversation: () -> Unit,
    onNavigateToDictionary: (String?) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToModels: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }

    val inputText by viewModel.inputText.collectAsStateWithLifecycle()
    val sourceLangCode by viewModel.sourceLangCode.collectAsStateWithLifecycle()
    val targetLangCode by viewModel.targetLangCode.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isCurrentFavorite by viewModel.isCurrentFavorite.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val downloadedLanguages by viewModel.downloadedLanguages.collectAsStateWithLifecycle()
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val ttsError by viewModel.ttsError.collectAsStateWithLifecycle()

    var pickingSource by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(ttsError) {
        ttsError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearTtsError()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "header") {
                    AppBrandHeader(
                        isOnline = isOnline,
                        downloadedCount = downloadedLanguages.size,
                        onModelsClick = onNavigateToModels
                    )
                }

                item(key = "language_bar") {
                    LanguagePillBar(
                        sourceCode = sourceLangCode,
                        targetCode = targetLangCode,
                        downloadedLanguages = downloadedLanguages,
                        onSourceClick = { pickingSource = true },
                        onTargetClick = { pickingSource = false },
                        onSwapClick = { viewModel.swapLanguages() }
                    )
                }

                item(key = "input_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        tonalElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = LanguageCatalog.findByCode(sourceLangCode)?.name
                                        ?: "Auto Detect",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (inputText.isNotBlank() && sourceLangCode != SupportedLanguage.AUTO_DETECT_CODE) {
                                        IconButton(
                                            onClick = { viewModel.speakText(inputText, sourceLangCode) },
                                            modifier = Modifier.testTag("speak_source_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Speak source text",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            val pasted = ClipboardHelper.readText(context)
                                            if (!pasted.isNullOrBlank()) {
                                                viewModel.onInputTextChanged(
                                                    pasted.take(MAX_INPUT_CHARS)
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("paste_text_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentPaste,
                                            contentDescription = "Paste from clipboard",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (inputText.isNotEmpty()) {
                                        IconButton(
                                            onClick = { viewModel.clearInput() },
                                            modifier = Modifier.testTag("clear_input_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear text",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            TextField(
                                value = inputText,
                                onValueChange = { next ->
                                    if (next.length <= MAX_INPUT_CHARS) {
                                        viewModel.onInputTextChanged(next)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("translator_input_field"),
                                placeholder = {
                                    Text(
                                        text = "Type or paste text to translate...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                },
                                textStyle = MaterialTheme.typography.titleMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                minLines = 3,
                                maxLines = 7,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${inputText.length} / $MAX_INPUT_CHARS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        keyboardController?.hide()
                                        viewModel.translateNow()
                                    },
                                    enabled = inputText.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("translate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Translate")
                                }
                            }
                        }
                    }
                }

                item(key = "result_section") {
                    TranslationResultSection(
                        uiState = uiState,
                        isFavorite = isCurrentFavorite,
                        isSpeaking = isSpeaking,
                        onCopy = { text ->
                            if (ClipboardHelper.copyText(context, "Translation", text)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onShare = { output ->
                            ShareHelper.shareTranslation(
                                context = context,
                                sourceText = output.sourceText,
                                translatedText = output.translatedText,
                                sourceLang = output.sourceLanguageName,
                                targetLang = output.targetLanguageName
                            )
                        },
                        onSpeakToggle = { viewModel.speakTranslation() },
                        onFavoriteToggle = { viewModel.toggleFavoriteCurrent() },
                        onDownloadModels = { missing ->
                            viewModel.downloadMissingAndTranslate(missing)
                        },
                        onLookupDictionary = { word ->
                            onNavigateToDictionary(word)
                        }
                    )
                }

                item(key = "quick_modes") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Quick Modes",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickModeCard(
                                icon = Icons.Default.Mic,
                                title = "Voice",
                                subtitle = "Speak & listen",
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = onNavigateToVoice,
                                modifier = Modifier.testTag("quick_mode_voice")
                            )
                            QuickModeCard(
                                icon = Icons.Default.Forum,
                                title = "Conversation",
                                subtitle = "2-person chat",
                                accent = MaterialTheme.colorScheme.tertiary,
                                onClick = onNavigateToConversation,
                                modifier = Modifier.testTag("quick_mode_conversation")
                            )
                            QuickModeCard(
                                icon = Icons.Default.CameraAlt,
                                title = "Camera",
                                subtitle = "Live OCR",
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = onNavigateToCamera,
                                modifier = Modifier.testTag("quick_mode_camera")
                            )
                            QuickModeCard(
                                icon = Icons.Default.Image,
                                title = "Image",
                                subtitle = "Gallery OCR",
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = onNavigateToImageTranslator,
                                modifier = Modifier.testTag("quick_mode_image")
                            )
                            QuickModeCard(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                title = "Dictionary",
                                subtitle = "Meanings",
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { onNavigateToDictionary(null) },
                                modifier = Modifier.testTag("quick_mode_dictionary")
                            )
                        }
                    }
                }

                item(key = "recent_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Translations",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (recentHistory.isNotEmpty()) {
                            TextButton(onClick = onNavigateToHistory) {
                                Text("View All")
                            }
                        }
                    }
                }

                if (recentHistory.isEmpty()) {
                    item(key = "recent_empty") {
                        EmptyStateCard(
                            icon = Icons.Default.History,
                            title = "No recent translations yet",
                            subtitle = "Your translations are saved privately on-device for instant access and favorites."
                        )
                    }
                } else {
                    items(recentHistory, key = { it.id }) { item ->
                        RecentTranslationCard(
                            entity = item,
                            onClick = { viewModel.loadFromHistory(item) },
                            onSpeak = { viewModel.speakText(item.translatedText, item.targetLanguageCode) }
                        )
                    }
                }
            }
        }
    }

    pickingSource?.let { isSource ->
        LanguageSelectorSheet(
            title = if (isSource) "Translate From" else "Translate To",
            selectedCode = if (isSource) sourceLangCode else targetLangCode,
            includeAutoDetect = isSource,
            downloadedLanguages = downloadedLanguages,
            modelStates = modelStates,
            onSelectLanguage = { code ->
                if (isSource) {
                    viewModel.selectSourceLanguage(code)
                } else {
                    viewModel.selectTargetLanguage(code)
                }
            },
            onDownloadModel = { settingsViewModel.downloadModel(it) },
            onDeleteModel = { settingsViewModel.deleteModel(it) },
            onDismiss = { pickingSource = null }
        )
    }
}

@Composable
private fun QuickModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.width(122.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.22f),
                                accent.copy(alpha = 0.08f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecentTranslationCard(
    entity: TranslationEntity,
    onClick: () -> Unit,
    onSpeak: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("recent_item_${entity.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${entity.sourceLanguageName} → ${entity.targetLanguageName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = TimeFormatter.formatTimestamp(entity.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entity.sourceText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entity.translatedText,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entity.isFavorite) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Favorite",
                    tint = WarningAmber,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(18.dp)
                )
            }

            IconButton(onClick = onSpeak) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Speak recent translation",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
