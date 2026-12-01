package com.example.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object VoiceRoute

@Serializable
data object CameraRoute

@Serializable
data object HistoryRoute

@Serializable
data object SettingsRoute

@Serializable
data object ConversationRoute

@Serializable
data object ImageTranslatorRoute

@Serializable
data class DictionaryRoute(val initialWord: String? = null)

@Serializable
data object ModelManagerRoute
