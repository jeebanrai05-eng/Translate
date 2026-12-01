package com.example.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.components.LanguagePillBar
import com.example.components.LanguageSelectorSheet
import com.example.components.TranslationResultSection
import com.example.data.LanguageCatalog
import com.example.utils.ClipboardHelper
import com.example.utils.ShareHelper
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.VoiceViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceScreen(
    viewModel: VoiceViewModel,
    settingsViewModel: SettingsViewModel,
    onOpenConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val sourceLangCode by viewModel.sourceLangCode.collectAsStateWithLifecycle()
    val targetLangCode by viewModel.targetLangCode.collectAsStateWithLifecycle()
    val recognizedText by viewModel.recognizedText.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val selectedVoiceName by viewModel.selectedVoiceName.collectAsStateWithLifecycle()
    val speechSpeed by viewModel.speechSpeed.collectAsStateWithLifecycle()
    val autoSpeak by viewModel.autoSpeak.collectAsStateWithLifecycle()
    val ttsError by viewModel.ttsError.collectAsStateWithLifecycle()
    val downloadedLanguages by settingsViewModel.downloadedLanguages.collectAsStateWithLifecycle()
    val modelStates by settingsViewModel.modelStates.collectAsStateWithLifecycle()

    var pickingSource by remember { mutableStateOf<Boolean?>(null) }
    var showVoicePicker by remember { mutableStateOf(false) }
    var permissionDeniedInfo by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedInfo = false
            viewModel.startVoiceRecognition()
        } else {
            permissionDeniedInfo = true
        }
    }

    LaunchedEffect(speechState.errorMessage, ttsError) {
        val msg = speechState.errorMessage ?: ttsError
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearErrors()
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "voice_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Voice Translator",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Speech-to-text & natural voice output",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FilledTonalButton(
                            onClick = onOpenConversation,
                            modifier = Modifier.testTag("open_conversation_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Conversation")
                        }
                    }
                }

                item(key = "voice_lang_bar") {
                    LanguagePillBar(
                        sourceCode = sourceLangCode,
                        targetCode = targetLangCode,
                        downloadedLanguages = downloadedLanguages,
                        onSourceClick = { pickingSource = true },
                        onTargetClick = { pickingSource = false },
                        onSwapClick = { viewModel.swapLanguages() }
                    )
                }

                if (permissionDeniedInfo) {
                    item(key = "mic_permission_banner") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Microphone Permission Denied",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Grant microphone access to dictate speech, or type text below to translate and listen with Text-to-Speech.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (!speechState.isAvailable) {
                    item(key = "speech_unavailable_banner") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "System Speech Recognition service is not installed on this device. You can still type phrases below and use Text-to-Speech playback.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                item(key = "mic_card") {
                    val pulseScale by animateFloatAsState(
                        targetValue = if (speechState.isListening) 1f + (speechState.rmsLevel * 0.25f) else 1f,
                        label = "mic_pulse"
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(
                                        if (speechState.isListening) {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    onClick = {
                                        if (speechState.isListening) {
                                            viewModel.stopVoiceRecognition()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                viewModel.startVoiceRecognition()
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (speechState.isListening) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier
                                        .size(68.dp)
                                        .testTag("voice_mic_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (speechState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                                            contentDescription = if (speechState.isListening) "Stop listening" else "Start voice recognition",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val sourceName = LanguageCatalog.displayName(sourceLangCode)
                            Text(
                                text = when {
                                    speechState.isListening -> "Listening in $sourceName..."
                                    else -> "Tap mic to speak in $sourceName"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (speechState.partialText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = speechState.partialText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = recognizedText,
                                onValueChange = { viewModel.onManualTextChanged(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_recognized_input"),
                                label = { Text("Recognized / Spoken Text") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(16.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.translateText() },
                                    enabled = recognizedText.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voice_translate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Translate")
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (isSpeaking) viewModel.stopAudio() else viewModel.playTranslatedAudio()
                                    },
                                    modifier = Modifier.testTag("voice_play_stop_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isSpeaking) "Stop" else "Play")
                                }
                            }
                        }
                    }
                }

                item(key = "voice_result") {
                    TranslationResultSection(
                        uiState = translationState,
                        isFavorite = false,
                        isSpeaking = isSpeaking,
                        onCopy = { ClipboardHelper.copyText(context, "Voice Translation", it) },
                        onShare = { output ->
                            ShareHelper.shareTranslation(
                                context,
                                output.sourceText,
                                output.translatedText,
                                output.sourceLanguageName,
                                output.targetLanguageName
                            )
                        },
                        onSpeakToggle = {
                            if (isSpeaking) viewModel.stopAudio() else viewModel.playTranslatedAudio()
                        },
                        onFavoriteToggle = {},
                        onDownloadModels = { viewModel.translateText() }
                    )
                }

                item(key = "tts_controls") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Speech & Voice Controls",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Auto-speak translation",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Switch(
                                    checked = autoSpeak,
                                    onCheckedChange = { viewModel.setAutoSpeak(it) },
                                    modifier = Modifier.testTag("auto_speak_switch")
                                )
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Speaking Speed",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "${((speechSpeed * 10f).roundToInt() / 10f)}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = speechSpeed,
                                    onValueChange = { viewModel.setSpeechSpeed(it) },
                                    valueRange = 0.5f..2.0f,
                                    steps = 5,
                                    modifier = Modifier.testTag("voice_speed_slider")
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    viewModel.refreshVoicesForTarget()
                                    showVoicePicker = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("select_tts_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = selectedVoiceName?.let { "Voice: $it" }
                                        ?: "Select TTS Voice (${availableVoices.size} available)"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVoicePicker) {
        ModalBottomSheet(onDismissRequest = { showVoicePicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Available Voices for ${LanguageCatalog.displayName(targetLangCode)}",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (availableVoices.isEmpty()) {
                    Text(
                        text = "Only the system default voice is available for this language on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableVoices, key = { it.name }) { voice ->
                            val selected = voice.name == selectedVoiceName
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        viewModel.selectVoice(voice.name)
                                        showVoicePicker = false
                                    },
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = voice.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${voice.localeDisplay} • ${if (voice.isNetworkRequired) "Online" else "Offline"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pickingSource?.let { isSource ->
        LanguageSelectorSheet(
            title = if (isSource) "Speaker Language" else "Translate Speech To",
            selectedCode = if (isSource) sourceLangCode else targetLangCode,
            includeAutoDetect = false,
            downloadedLanguages = downloadedLanguages,
            modelStates = modelStates,
            onSelectLanguage = { code ->
                if (isSource) viewModel.selectSourceLanguage(code) else viewModel.selectTargetLanguage(code)
            },
            onDownloadModel = { settingsViewModel.downloadModel(it) },
            onDeleteModel = { settingsViewModel.deleteModel(it) },
            onDismiss = { pickingSource = null }
        )
    }
}
