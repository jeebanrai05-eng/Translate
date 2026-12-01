package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LanguageCatalog
import com.example.database.TranslationEntity
import com.example.repository.TranslationRepository
import com.example.speech.TtsManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val translationRepository: TranslationRepository,
    private val ttsManager: TtsManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow(0) // 0 = History, 1 = Favorites
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    val historyItems: StateFlow<List<TranslationEntity>> = _searchQuery
        .flatMapLatest { query -> translationRepository.searchHistory(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteItems: StateFlow<List<TranslationEntity>> = _searchQuery
        .flatMapLatest { query -> translationRepository.searchFavorites(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun toggleFavorite(entity: TranslationEntity) {
        viewModelScope.launch {
            translationRepository.toggleFavorite(entity.id, !entity.isFavorite)
        }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch {
            translationRepository.deleteHistoryItem(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            translationRepository.clearAllHistory()
        }
    }

    fun speak(text: String, languageCode: String) {
        val localeTag = LanguageCatalog.findByCode(languageCode)?.speechLocaleTag ?: languageCode
        if (ttsManager.isSpeaking.value) {
            ttsManager.stop()
        } else {
            ttsManager.speak(text, localeTag)
        }
    }
}
