package com.example.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.components.LanguagePillBar
import com.example.components.LanguageSelectorSheet
import com.example.components.TranslationResultSection
import com.example.models.OcrBlock
import com.example.models.OcrScript
import com.example.models.TranslationMode
import com.example.models.TranslationUiState
import com.example.utils.ClipboardHelper
import com.example.utils.ShareHelper
import com.example.viewmodel.CameraOcrViewModel
import com.example.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CameraScreen(
    viewModel: CameraOcrViewModel,
    settingsViewModel: SettingsViewModel,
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

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var pickingSource by remember { mutableStateOf<Boolean?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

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
                item(key = "cam_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Camera & OCR Translator",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "Capture printed text or pick a photo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedImageUri != null) {
                            OutlinedButton(
                                onClick = { viewModel.clearSelection() },
                                modifier = Modifier.testTag("camera_retake_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New")
                            }
                        }
                    }
                }

                item(key = "cam_lang_bar") {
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

                item(key = "script_chips") {
                    OcrScriptSelectorRow(
                        selectedScript = selectedScript,
                        onSelectScript = { viewModel.selectScript(it) }
                    )
                }

                if (selectedImageUri == null) {
                    item(key = "camera_viewfinder") {
                        if (hasCameraPermission) {
                            CameraPreviewCaptureCard(
                                onPhotoCaptured = { uri ->
                                    viewModel.extractFromImage(uri, TranslationMode.CAMERA)
                                },
                                onPickFromGallery = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onError = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = "Camera Access Needed for Live Capture",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Grant camera permission to scan signs, menus, and documents, or select an image directly from your gallery.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = {
                                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            },
                                            modifier = Modifier.testTag("grant_camera_button")
                                        ) {
                                            Text("Allow Camera")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(
                                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                                    )
                                                )
                                            },
                                            modifier = Modifier.testTag("pick_gallery_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PhotoLibrary,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Gallery")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item(key = "ocr_preview_and_result") {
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
                                ClipboardHelper.copyText(context, "OCR Translation", it)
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

@Composable
private fun CameraPreviewCaptureCard(
    onPhotoCaptured: (Uri) -> Unit,
    onPickFromGallery: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        cameraProviderFuture.addListener({
            runCatching {
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                provider.unbindAll()
                camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            }.onFailure {
                onError("Camera preview unavailable on this device. Use Gallery to translate images.")
            }
        }, executor)

        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.Black
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            IconButton(
                onClick = {
                    val next = !torchEnabled
                    torchEnabled = next
                    camera?.cameraControl?.enableTorch(next)
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "Toggle flash",
                    tint = Color.White
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPickFromGallery,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .testTag("camera_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = "Select image from gallery",
                        tint = Color.White
                    )
                }

                Surface(
                    onClick = {
                        val photoFile = File(
                            context.cacheDir,
                            "ocr_capture_${System.currentTimeMillis()}.jpg"
                        )
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                        imageCapture.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    onPhotoCaptured(Uri.fromFile(photoFile))
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    onError(exception.localizedMessage ?: "Capture failed")
                                }
                            }
                        )
                    },
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("camera_capture_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Capture photo for OCR",
                            tint = Color.Black,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.size(52.dp))
            }
        }
    }
}

@Composable
fun OcrScriptSelectorRow(
    selectedScript: OcrScript,
    onSelectScript: (OcrScript) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val scripts = listOf(
            OcrScript.LATIN to "Latin",
            OcrScript.DEVANAGARI to "Devanagari",
            OcrScript.CHINESE to "Chinese",
            OcrScript.JAPANESE to "Japanese",
            OcrScript.KOREAN to "Korean"
        )
        scripts.forEach { (script, label) ->
            FilterChip(
                selected = selectedScript == script,
                onClick = { onSelectScript(script) },
                label = { Text(label) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OcrAnalysisResultContent(
    imageUri: Uri,
    isExtracting: Boolean,
    ocrBlocks: List<OcrBlock>,
    editableText: String,
    ocrError: String?,
    translationState: TranslationUiState,
    isFavorite: Boolean,
    isSpeaking: Boolean,
    onToggleBlock: (Int) -> Unit,
    onSelectAllBlocks: (Boolean) -> Unit,
    onTextEdited: (String) -> Unit,
    onTranslate: () -> Unit,
    onSaveResult: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onSpeakToggle: () -> Unit,
    onDownloadModels: (List<String>) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (com.example.models.TranslationOutput) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AsyncImage(
            model = imageUri,
            contentDescription = "Selected image for OCR translation",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
        )

        if (isExtracting) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Extracting text on-device...")
                }
            }
        }

        if (ocrError != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
            ) {
                Text(
                    text = ocrError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (ocrBlocks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Detected Text Blocks (Tap to select)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    TextButton(onClick = {
                        val allSelected = ocrBlocks.all { it.isSelected }
                        onSelectAllBlocks(!allSelected)
                    }) {
                        Text(if (ocrBlocks.all { it.isSelected }) "Deselect All" else "Select All")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ocrBlocks.forEachIndexed { index, block ->
                        FilterChip(
                            selected = block.isSelected,
                            onClick = { onToggleBlock(index) },
                            label = {
                                Text(
                                    text = block.text.take(40) + if (block.text.length > 40) "…" else "",
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = editableText,
            onValueChange = onTextEdited,
            label = { Text("Extracted Text (Editable)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ocr_extracted_text_field"),
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onTranslate,
                enabled = editableText.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ocr_translate_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Translate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Translate Text")
            }

            if (translationState is TranslationUiState.Success) {
                OutlinedButton(
                    onClick = onSaveResult,
                    modifier = Modifier.testTag("ocr_save_result_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdded,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }
            }
        }

        TranslationResultSection(
            uiState = translationState,
            isFavorite = isFavorite,
            isSpeaking = isSpeaking,
            onCopy = onCopy,
            onShare = onShare,
            onSpeakToggle = onSpeakToggle,
            onFavoriteToggle = onFavoriteToggle,
            onDownloadModels = onDownloadModels
        )
    }
}
