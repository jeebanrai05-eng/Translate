package com.example.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.components.LanguageSelectorSheet
import com.example.data.LanguageCatalog
import com.example.models.AppThemeMode
import com.example.models.TextSizeOption
import com.example.repository.SelfUpdateState
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.SettingsViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenModelManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val downloadedLanguages by viewModel.downloadedLanguages.collectAsStateWithLifecycle()
    val modelStates by viewModel.modelStates.collectAsStateWithLifecycle()
    val historyCount by viewModel.historyCount.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val selfUpdateState by viewModel.selfUpdateState.collectAsStateWithLifecycle()

    var pickingDefaultSource by remember { mutableStateOf<Boolean?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showSelfUpdateDialog by remember { mutableStateOf(false) }
    var manifestUrlInput by remember(preferences.updateManifestUrl) {
        mutableStateOf(preferences.updateManifestUrl)
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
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
                item(key = "settings_header") {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                item(key = "appearance_card") {
                    SettingsSectionCard(title = "Appearance", icon = Icons.Default.Palette) {
                        Text(
                            text = "Theme Mode",
                            style = MaterialTheme.typography.labelLarge
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppThemeMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = preferences.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = AppThemeMode.entries.size
                                    ),
                                    modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = when (mode) {
                                            AppThemeMode.SYSTEM -> "System"
                                            AppThemeMode.LIGHT -> "Light"
                                            AppThemeMode.DARK -> "AMOLED"
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatSize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Text Size", style = MaterialTheme.typography.labelLarge)
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            TextSizeOption.entries.forEachIndexed { index, sizeOpt ->
                                SegmentedButton(
                                    selected = preferences.textSize == sizeOpt,
                                    onClick = { viewModel.setTextSize(sizeOpt) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = TextSizeOption.entries.size
                                    ),
                                    modifier = Modifier.testTag("text_size_${sizeOpt.name.lowercase()}")
                                ) {
                                    Text(sizeOpt.label, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                item(key = "languages_card") {
                    SettingsSectionCard(title = "Default Languages", icon = Icons.Default.Translate) {
                        SettingsActionRow(
                            title = "Default Source Language",
                            subtitle = LanguageCatalog.displayName(preferences.defaultSourceLang),
                            onClick = { pickingDefaultSource = true },
                            testTag = "default_source_setting"
                        )
                        SettingsActionRow(
                            title = "Default Target Language",
                            subtitle = LanguageCatalog.displayName(preferences.defaultTargetLang),
                            onClick = { pickingDefaultSource = false },
                            testTag = "default_target_setting"
                        )
                    }
                }

                item(key = "offline_storage_card") {
                    SettingsSectionCard(title = "Offline Models & Storage", icon = Icons.Default.Storage) {
                        val approxMb = downloadedLanguages.size * 30
                        SettingsActionRow(
                            title = "Downloaded Language Models",
                            subtitle = "${downloadedLanguages.size} models installed (~$approxMb MB est.)",
                            leadingIcon = Icons.Default.CloudDownload,
                            onClick = onOpenModelManager,
                            testTag = "manage_models_setting"
                        )
                        SettingsActionRow(
                            title = "Clear Translation History",
                            subtitle = "$historyCount saved translation records on device",
                            leadingIcon = Icons.Default.DeleteSweep,
                            onClick = { showClearHistoryDialog = true },
                            testTag = "clear_history_setting"
                        )
                    }
                }

                item(key = "speech_card") {
                    SettingsSectionCard(title = "Speech & Audio", icon = Icons.Default.Speed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-speak voice translations", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = preferences.autoSpeakTranslation,
                                onCheckedChange = { viewModel.setAutoSpeak(it) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Speech Speed", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${((preferences.speechSpeed * 10f).roundToInt() / 10f)}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = preferences.speechSpeed,
                            onValueChange = { viewModel.setSpeechSpeed(it) },
                            valueRange = 0.5f..2.0f,
                            steps = 5,
                            modifier = Modifier.testTag("settings_speech_speed_slider")
                        )
                    }
                }

                item(key = "about_card") {
                    SettingsSectionCard(title = "Updates & Application", icon = Icons.Default.Info) {
                        SettingsActionRow(
                            title = "Check for App Updates (Self Update)",
                            subtitle = "Current v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) • version.json",
                            leadingIcon = Icons.Default.SystemUpdate,
                            onClick = { showSelfUpdateDialog = true },
                            testTag = "self_update_setting"
                        )
                        SettingsActionRow(
                            title = "Privacy Policy",
                            subtitle = "On-device processing & local storage details",
                            leadingIcon = Icons.Default.PrivacyTip,
                            onClick = { showPrivacyDialog = true },
                            testTag = "privacy_policy_setting"
                        )
                        SettingsActionRow(
                            title = "About Language Translator Pro",
                            subtitle = "Version ${BuildConfig.VERSION_NAME} • On-device ML Kit Engine",
                            leadingIcon = Icons.Default.Info,
                            onClick = { showAboutDialog = true },
                            testTag = "about_app_setting"
                        )
                    }
                }
            }
        }
    }

    pickingDefaultSource?.let { isSource ->
        LanguageSelectorSheet(
            title = if (isSource) "Default Source Language" else "Default Target Language",
            selectedCode = if (isSource) preferences.defaultSourceLang else preferences.defaultTargetLang,
            includeAutoDetect = isSource,
            downloadedLanguages = downloadedLanguages,
            modelStates = modelStates,
            onSelectLanguage = { code ->
                if (isSource) viewModel.setDefaultSourceLanguage(code)
                else viewModel.setDefaultTargetLanguage(code)
            },
            onDownloadModel = { viewModel.downloadModel(it) },
            onDeleteModel = { viewModel.deleteModel(it) },
            onDismiss = { pickingDefaultSource = null }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear Translation History?") },
            text = { Text("All saved translations and favorites stored in the local Room database will be removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearHistoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "Language Translator Pro processes text translation, language identification, and OCR text recognition on-device using Google ML Kit.\n\n" +
                        "• Translation history, favorites, conversations, and preferences are stored locally in an encrypted-partition app Room database.\n" +
                        "• No account sign-in, tracking analytics, or hidden telemetry is collected.\n" +
                        "• Internet access is used solely to download requested ML Kit offline language models and query Free Dictionary API definitions when you use the Dictionary."
                )
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Language Translator Pro") },
            text = {
                Text(
                    "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})\n\n" +
                        "Built with Kotlin, Jetpack Compose, Material 3, Room Database, CameraX, Android SpeechRecognizer & TextToSpeech, and Google ML Kit On-Device Translation & Text Recognition."
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showSelfUpdateDialog) {
        AlertDialog(
            onDismissRequest = {
                showSelfUpdateDialog = false
                viewModel.resetSelfUpdateState()
            },
            title = { Text("Self Update (version.json)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Installed: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = manifestUrlInput,
                        onValueChange = { manifestUrlInput = it },
                        label = { Text("Self-hosted version.json URL") },
                        placeholder = { Text("https://yourdomain.com/version.json") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("self_update_url_input")
                    )

                    when (val state = selfUpdateState) {
                        is SelfUpdateState.Idle -> {
                            Text(
                                text = "Enter your own server's version.json URL to check for newer releases without external repository links.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is SelfUpdateState.Checking -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Checking version.json...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is SelfUpdateState.UpToDate -> {
                            Text(
                                text = "You are on the latest version (v${state.currentVersionName}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = SuccessGreen
                            )
                        }
                        is SelfUpdateState.UpdateAvailable -> {
                            val manifest = state.manifest
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Update available: v${manifest.versionName} (code ${manifest.versionCode})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                manifest.changelog.forEach { note ->
                                    Text(
                                        text = "• $note",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (manifest.updateUrl.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            runCatching {
                                                val intent = Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse(manifest.updateUrl)
                                                )
                                                context.startActivity(intent)
                                            }
                                        },
                                        modifier = Modifier.testTag("open_self_update_url_button")
                                    ) {
                                        Text("Open Update Link")
                                    }
                                }
                            }
                        }
                        is SelfUpdateState.Error -> {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.checkForSelfUpdate(manifestUrlInput) },
                    enabled = selfUpdateState !is SelfUpdateState.Checking,
                    modifier = Modifier.testTag("check_self_update_button")
                ) {
                    Text("Check Update")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSelfUpdateDialog = false
                        viewModel.resetSelfUpdateState()
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    leadingIcon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
