package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.navigation.TranslatorAppShell
import com.example.ui.theme.LanguageTranslatorTheme
import com.example.viewmodel.AppViewModelFactory
import com.example.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = AppViewModelFactory.from(application)

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
            val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()

            LanguageTranslatorTheme(
                themeMode = preferences.themeMode,
                textSizeOption = preferences.textSize
            ) {
                TranslatorAppShell(
                    factory = factory,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}
