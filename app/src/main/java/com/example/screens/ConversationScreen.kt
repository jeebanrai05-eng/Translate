package com.example.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.components.EmptyStateCard
import com.example.components.LanguageSelectorSheet
import com.example.data.LanguageCatalog
import com.example.database.ConversationEntity
import com.example.models.SpeakerSide
import com.example.utils.TimeFormatter
import com.example.viewmodel.ConversationViewModel
import com.example.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    viewModel: ConversationViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val personALang by viewModel.personALangCode.collectAsStateWithLifecycle()
    val personBLang by viewModel.personBLangCode.collectAsStateWithLifecycle()
    val activeSpeaker by viewModel.activeSpeaker.collectAsStateWithLifecycle()
    val isTranslating by viewModel.isTranslating.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val ttsError by viewModel.ttsError.collectAsStateWithLifecycle()
    val downloadedLanguages by settingsViewModel.downloadedLanguages.collectAsStateWithLifecycle()
    val modelStates by settingsViewModel.modelStates.collectAsStateWithLifecycle()

    var pickingFor by remember { mutableStateOf<SpeakerSide?>(null) }
    var pendingSpeechSide by remember { mutableStateOf<SpeakerSide?>(null) }
    var typingForSide by remember { mutableStateOf<SpeakerSide?>(null) }
    var typedInput by remember { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val side = pendingSpeechSide
        pendingSpeechSide = null
        if (granted && side != null) {
            viewModel.startTurn(side)
        } else if (!granted) {
            typingForSide = side
        }
    }

    LaunchedEffect(errorMessage, speechState.errorMessage, ttsError) {
        val msg = errorMessage ?: speechState.errorMessage ?: ttsError
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Conversation Mode") },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("conversation_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.clearConversation() },
                            modifier = Modifier.testTag("clear_conversation_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear conversation")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Text(
                        text = "Turn-based translation: tap Person A or Person B to speak or type in turns.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }

                if (isTranslating || speechState.isListening) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (messages.isEmpty()) {
                        item(key = "conv_empty") {
                            EmptyStateCard(
                                icon = Icons.Default.Forum,
                                title = "Start a two-way conversation",
                                subtitle = "Choose languages for Person A and Person B below, then tap a microphone button to speak."
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            ConversationBubble(
                                message = msg,
                                onSpeak = {
                                    viewModel.speakText(msg.translatedText, msg.targetLanguageCode)
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpeakerControlColumn(
                            label = "Person A",
                            languageName = LanguageCatalog.displayName(personALang),
                            isListening = activeSpeaker == SpeakerSide.PERSON_A && speechState.isListening,
                            buttonColor = MaterialTheme.colorScheme.primary,
                            onSelectLanguage = { pickingFor = SpeakerSide.PERSON_A },
                            onMicClick = {
                                if (activeSpeaker == SpeakerSide.PERSON_A && speechState.isListening) {
                                    viewModel.stopListening()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.startTurn(SpeakerSide.PERSON_A)
                                    } else {
                                        pendingSpeechSide = SpeakerSide.PERSON_A
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            onTypeClick = {
                                typedInput = ""
                                typingForSide = SpeakerSide.PERSON_A
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("person_a_controls")
                        )

                        SpeakerControlColumn(
                            label = "Person B",
                            languageName = LanguageCatalog.displayName(personBLang),
                            isListening = activeSpeaker == SpeakerSide.PERSON_B && speechState.isListening,
                            buttonColor = MaterialTheme.colorScheme.tertiary,
                            onSelectLanguage = { pickingFor = SpeakerSide.PERSON_B },
                            onMicClick = {
                                if (activeSpeaker == SpeakerSide.PERSON_B && speechState.isListening) {
                                    viewModel.stopListening()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.startTurn(SpeakerSide.PERSON_B)
                                    } else {
                                        pendingSpeechSide = SpeakerSide.PERSON_B
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            onTypeClick = {
                                typedInput = ""
                                typingForSide = SpeakerSide.PERSON_B
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("person_b_controls")
                        )
                    }
                }
            }
        }
    }

    typingForSide?.let { side ->
        val langName = LanguageCatalog.displayName(
            if (side == SpeakerSide.PERSON_A) personALang else personBLang
        )
        AlertDialog(
            onDismissRequest = { typingForSide = null },
            title = { Text("${if (side == SpeakerSide.PERSON_A) "Person A" else "Person B"} ($langName)") },
            text = {
                OutlinedTextField(
                    value = typedInput,
                    onValueChange = { typedInput = it },
                    placeholder = { Text("Enter message in $langName...") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitTypedTurn(side, typedInput)
                        typingForSide = null
                    },
                    enabled = typedInput.isNotBlank()
                ) {
                    Text("Translate")
                }
            },
            dismissButton = {
                TextButton(onClick = { typingForSide = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    pickingFor?.let { side ->
        LanguageSelectorSheet(
            title = if (side == SpeakerSide.PERSON_A) "Person A Language" else "Person B Language",
            selectedCode = if (side == SpeakerSide.PERSON_A) personALang else personBLang,
            includeAutoDetect = false,
            downloadedLanguages = downloadedLanguages,
            modelStates = modelStates,
            onSelectLanguage = { code -> viewModel.selectLanguage(side, code) },
            onDownloadModel = { settingsViewModel.downloadModel(it) },
            onDeleteModel = { settingsViewModel.deleteModel(it) },
            onDismiss = { pickingFor = null }
        )
    }
}

@Composable
private fun SpeakerControlColumn(
    label: String,
    languageName: String,
    isListening: Boolean,
    buttonColor: androidx.compose.ui.graphics.Color,
    onSelectLanguage: () -> Unit,
    onMicClick: () -> Unit,
    onTypeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = onSelectLanguage,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = languageName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onTypeClick, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Type $label message",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Button(
            onClick = onMicClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isListening) MaterialTheme.colorScheme.error else buttonColor
            )
        ) {
            Icon(
                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isListening) "Stop" else "Speak")
        }
    }
}

@Composable
private fun ConversationBubble(
    message: ConversationEntity,
    onSpeak: () -> Unit
) {
    val isPersonA = message.speakerSide == SpeakerSide.PERSON_A.name
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isPersonA) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isPersonA) 4.dp else 20.dp,
                bottomEnd = if (isPersonA) 20.dp else 4.dp
            ),
            color = if (isPersonA) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
            }
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${LanguageCatalog.displayName(message.sourceLanguageCode)} → ${LanguageCatalog.displayName(message.targetLanguageCode)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = TimeFormatter.formatTimeOnly(message.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message.sourceText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message.translatedText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onSpeak) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Speak translated message",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
