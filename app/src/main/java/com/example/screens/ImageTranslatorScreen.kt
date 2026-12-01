package com.example.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.components.EmptyStateCard
import com.example.components.LanguagePillBar
import com.example.components.LanguageSelectorSheet
import com.example.models.TranslationMode
import com.example.utils.ClipboardHelper
import com.example.utils.ShareHelper
import com.example.viewmodel.CameraOcrViewModel
import com.example.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageTranslatorScreen(
    viewModel: CameraOcrViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedImageUri by viewModel.selectedImageUri.collectAsStateWithLifecycle()
    val sourceLangCode by viewModel.sourceLangCode.collectAsStateWithLifecycle()
    val targetLangCode by viewModel.targetLangCode.collectAsStateWithLifecycle()
    val selectedScript by viewModel.selectedScript.collectAsStateWithLifecycle()
    val isExtracting by viewModel.isExtracting.collectAsStateWithLifecycle()
    val ocrBlocks by viewModel.ocrBlocks.collectAsStateWithLifecycle()
    val editableExtractedText by viewModel.editableExtractedText.collectAsStateWithLifecycle()
    val ocrError by viewModel.ocrError.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val downloadedLanguages by settingsViewModel.downloadedLanguages.collectAsStateWithLifecycle()
    val modelStates by settingsViewModel.modelStates.collectAsStateWithLifecycle()

    var pickingSource by remember { mutableStateOf<Boolean?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.extractFromImage(uri, TranslationMode.IMAGE)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Image Translator") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "img_lang_bar") {
                    LanguagePillBar(
                        sourceCode = sourceLangCode,
                        targetCode = targetLangCode,
                        downloadedLanguages = downloadedLanguages,
                        onSourceClick = { pickingSource = true },
                        onTargetClick = { pickingSource = false },
                        onSwapClick = {},
                        swapEnabled = false
                    )
                }

                item(key = "img_script") {
                    OcrScriptSelectorRow(
                        selectedScript = selectedScript,
                        onSelectScript = { viewModel.selectScript(it) }
                    )
                }

                item(key = "img_picker_button") {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("select_image_gallery_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.widthIn(min = 8.dp))
                        Text(if (selectedImageUri == null) "Choose Image from Gallery" else "Choose Another Image")
                    }
                }

                if (selectedImageUri == null) {
                    item(key = "img_empty") {
                        EmptyStateCard(
                            icon = Icons.Default.PhotoLibrary,
                            title = "Translate text from any photo",
                            subtitle = "Pick a screenshot, document, or sign from your gallery using Android Photo Picker — no broad storage permissions required."
                        )
                    }
                } else {
                    item(key = "img_analysis") {
                        OcrAnalysisResultContent(
                            imageUri = selectedImageUri!!,
                            isExtracting = isExtracting,
                            ocrBlocks = ocrBlocks,
                            editableText = editableExtractedText,
                            ocrError = ocrError,
                            translationState = translationState,
                            isFavorite = isFavorite,
                            isSpeaking = isSpeaking,
                            onToggleBlock = { viewModel.toggleBlockSelection(it) },
                            onSelectAllBlocks = { viewModel.selectAllBlocks(it) },
                            onTextEdited = { viewModel.onExtractedTextEdited(it) },
                            onTranslate = { viewModel.translateExtractedText(autoSave = true) },
                            onSaveResult = {
                                viewModel.saveResult(asFavorite = false)
                                scope.launch { snackbarHostState.showSnackbar("Saved to history") }
                            },
                            onFavoriteToggle = { viewModel.saveResult(asFavorite = true) },
                            onSpeakToggle = { viewModel.speakTranslatedText() },
                            onDownloadModels = { viewModel.downloadMissingAndTranslate(it) },
                            onCopy = {
                                ClipboardHelper.copyText(context, "Image Translation", it)
                                scope.launch { snackbarHostState.showSnackbar("Copied translated text") }
                            },
                            onShare = { output ->
                                ShareHelper.shareTranslation(
                                    context,
                                    output.sourceText,
                                    output.translatedText,
                                    output.sourceLanguageName,
                                    output.targetLanguageName
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    pickingSource?.let { isSource ->
        LanguageSelectorSheet(
            title = if (isSource) "Source Text Language" else "Translate To",
            selectedCode = if (isSource) sourceLangCode else targetLangCode,
            includeAutoDetect = isSource,
            downloadedLanguages = downloadedLanguages,
            modelStates = modelStates,
            onSelectLanguage = { code ->
                if (isSource) viewModel.selectSourceLanguage(code)
                else viewModel.selectTargetLanguage(code)
            },
            onDownloadModel = { settingsViewModel.downloadModel(it) },
            onDeleteModel = { settingsViewModel.deleteModel(it) },
            onDismiss = { pickingSource = null }
        )
    }
}
