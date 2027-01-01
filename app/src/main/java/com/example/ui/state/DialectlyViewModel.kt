package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import com.example.data.catalog.LanguageCatalog
import com.example.data.local.TranslationRecordEntity
import com.example.data.model.DialectInfo
import com.example.data.model.IdiomConversionResult
import com.example.data.model.IdiomIntensity
import com.example.data.model.LanguageInfo
import com.example.data.model.TranslationMode
import com.example.data.model.TranslationResult
import com.example.data.repository.HistoryRepository
import com.example.data.repository.IdiomRequest
import com.example.data.repository.TranslationAiRepository
import com.example.data.repository.TranslationRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    TRANSLATE,
    IDIOM,
    LANGUAGES,
    SAVED,
}

sealed interface TranslateUiState {
    data object Idle : TranslateUiState
    data object Loading : TranslateUiState
    data class Success(val result: TranslationResult, val recordId: Long? = null, val isFavorite: Boolean = false) : TranslateUiState
    data class Error(val message: String) : TranslateUiState
}

sealed interface IdiomUiState {
    data object Idle : IdiomUiState
    data object Loading : IdiomUiState
    data class Success(val result: IdiomConversionResult, val recordId: Long? = null, val isFavorite: Boolean = false) : IdiomUiState
    data class Error(val message: String) : IdiomUiState
}

data class MainControlsState(
    val activeTab: AppTab = AppTab.TRANSLATE,
    val sourceText: String = "",
    val sourceLanguage: LanguageInfo = LanguageCatalog.defaultSource,
    val sourceDialect: DialectInfo = LanguageCatalog.defaultSource.dialects.first(),
    val targetLanguage: LanguageInfo = LanguageCatalog.defaultTarget,
    val targetDialect: DialectInfo = LanguageCatalog.defaultTarget.dialects.first(),
    val mode: TranslationMode = TranslationMode.STANDARD,
    val idiomInput: String = "",
    val idiomIntensity: IdiomIntensity = IdiomIntensity.RICH,
    val isLiveAiEnabled: Boolean = false,
)

class DialectlyViewModel(
    private val aiRepository: TranslationAiRepository,
    private val historyRepository: HistoryRepository,
) : ViewModel() {

    private val _controls = MutableStateFlow(
        MainControlsState(isLiveAiEnabled = aiRepository.isLiveAiEnabled)
    )
    val controls: StateFlow<MainControlsState> = _controls.asStateFlow()

    private val _translateState = MutableStateFlow<TranslateUiState>(TranslateUiState.Idle)
    val translateState: StateFlow<TranslateUiState> = _translateState.asStateFlow()

    private val _idiomState = MutableStateFlow<IdiomUiState>(IdiomUiState.Idle)
    val idiomState: StateFlow<IdiomUiState> = _idiomState.asStateFlow()

    val history: StateFlow<List<TranslationRecordEntity>> = historyRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<TranslationRecordEntity>> = historyRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tab: AppTab) {
        _controls.update { it.copy(activeTab = tab) }
    }

    fun updateSourceText(text: String) {
        _controls.update { it.copy(sourceText = text) }
    }

    fun updateIdiomInput(text: String) {
        _controls.update { it.copy(idiomInput = text) }
    }

    fun selectMode(mode: TranslationMode) {
        _controls.update { it.copy(mode = mode) }
    }

    fun selectIdiomIntensity(intensity: IdiomIntensity) {
        _controls.update { it.copy(idiomIntensity = intensity) }
    }

    fun selectSourceLanguage(language: LanguageInfo, dialect: DialectInfo = language.dialects.first()) {
        _controls.update { it.copy(sourceLanguage = language, sourceDialect = dialect) }
    }

    fun selectTargetLanguage(language: LanguageInfo, dialect: DialectInfo = language.dialects.first()) {
        _controls.update { it.copy(targetLanguage = language, targetDialect = dialect) }
    }

    fun swapLanguages() {
        _controls.update { state ->
            state.copy(
                sourceLanguage = state.targetLanguage,
                sourceDialect = state.targetDialect,
                targetLanguage = state.sourceLanguage,
                targetDialect = state.sourceDialect,
            )
        }
    }

    fun useDialectAsTargetAndTranslate(language: LanguageInfo, dialect: DialectInfo) {
        _controls.update {
            it.copy(
                targetLanguage = language,
                targetDialect = dialect,
                activeTab = AppTab.TRANSLATE,
            )
        }
    }

    fun translateNow(overrideText: String? = null) {
        val current = _controls.value
        val text = (overrideText ?: current.sourceText).trim()
        if (text.isEmpty()) {
            _translateState.value = TranslateUiState.Error("Enter a sentence to translate.")
            return
        }
        if (overrideText != null) {
            _controls.update { it.copy(sourceText = text) }
        }
        viewModelScope.launch {
            _translateState.value = TranslateUiState.Loading
            try {
                val result = aiRepository.translate(
                    TranslationRequest(
                        sourceText = text,
                        sourceLanguage = current.sourceLanguage,
                        sourceDialect = current.sourceDialect,
                        targetLanguage = current.targetLanguage,
                        targetDialect = current.targetDialect,
                        mode = current.mode,
                    )
                )
                val recordId = historyRepository.saveRecord(
                    TranslationRecordEntity(
                        sourceText = result.sourceText,
                        translatedText = result.primaryTranslation,
                        sourceLangCode = result.sourceLanguage.code,
                        sourceLangName = result.sourceLanguage.name,
                        sourceDialectName = result.sourceDialect.name,
                        targetLangCode = result.targetLanguage.code,
                        targetLangName = result.targetLanguage.name,
                        targetDialectName = result.targetDialect.name,
                        mode = result.mode.name,
                        alternativesJoined = result.alternatives.joinToString("\n") { it.text },
                        isSamplePreview = result.isSamplePreview,
                    )
                )
                _translateState.value = TranslateUiState.Success(result = result, recordId = recordId)
            } catch (e: TimeoutCancellationException) {
                Log.e("DialectlyViewModel", "Translation timed out", e)
                _translateState.value = TranslateUiState.Error("Translation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DialectlyViewModel", "Translation failed", e)
                _translateState.value = TranslateUiState.Error(
                    e.localizedMessage ?: "Translation could not be completed."
                )
            }
        }
    }

    fun convertToIdioms(overrideText: String? = null) {
        val current = _controls.value
        val text = (overrideText ?: current.idiomInput).trim()
        if (text.isEmpty()) {
            _idiomState.value = IdiomUiState.Error("Enter a normal sentence to convert into idioms.")
            return
        }
        if (overrideText != null) {
            _controls.update { it.copy(idiomInput = text) }
        }
        viewModelScope.launch {
            _idiomState.value = IdiomUiState.Loading
            try {
                val result = aiRepository.convertToIdioms(
                    IdiomRequest(
                        sentence = text,
                        targetLanguage = current.targetLanguage,
                        targetDialect = current.targetDialect,
                        intensity = current.idiomIntensity,
                    )
                )
                val topIdiom = result.expressions.firstOrNull()?.idiom ?: text
                val recordId = historyRepository.saveRecord(
                    TranslationRecordEntity(
                        sourceText = result.originalSentence,
                        translatedText = topIdiom,
                        sourceLangCode = current.sourceLanguage.code,
                        sourceLangName = current.sourceLanguage.name,
                        sourceDialectName = current.sourceDialect.name,
                        targetLangCode = result.targetLanguage.code,
                        targetLangName = result.targetLanguage.name,
                        targetDialectName = result.targetDialect.name,
                        mode = TranslationMode.IDIOM.name,
                        alternativesJoined = result.alternatives.joinToString("\n") { it.text },
                        isSamplePreview = result.isSamplePreview,
                    )
                )
                _idiomState.value = IdiomUiState.Success(result = result, recordId = recordId)
            } catch (e: TimeoutCancellationException) {
                Log.e("DialectlyViewModel", "Idiom conversion timed out", e)
                _idiomState.value = IdiomUiState.Error("Idiom conversion timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DialectlyViewModel", "Idiom conversion failed", e)
                _idiomState.value = IdiomUiState.Error(
                    e.localizedMessage ?: "Idiom conversion could not be completed."
                )
            }
        }
    }

    fun toggleCurrentTranslateFavorite() {
        val state = _translateState.value
        if (state is TranslateUiState.Success && state.recordId != null) {
            viewModelScope.launch {
                historyRepository.toggleFavorite(state.recordId, state.isFavorite)
                _translateState.value = state.copy(isFavorite = !state.isFavorite)
            }
        }
    }

    fun toggleCurrentIdiomFavorite() {
        val state = _idiomState.value
        if (state is IdiomUiState.Success && state.recordId != null) {
            viewModelScope.launch {
                historyRepository.toggleFavorite(state.recordId, state.isFavorite)
                _idiomState.value = state.copy(isFavorite = !state.isFavorite)
            }
        }
    }

    fun toggleRecordFavorite(record: TranslationRecordEntity) {
        viewModelScope.launch {
            historyRepository.toggleFavorite(record.id, record.isFavorite)
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteRecord(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearHistory()
        }
    }

    fun loadFromRecord(record: TranslationRecordEntity) {
        val srcLang = LanguageCatalog.findByCode(record.sourceLangCode) ?: LanguageCatalog.defaultSource
        val srcDialect = srcLang.dialects.firstOrNull { it.name == record.sourceDialectName } ?: srcLang.dialects.first()
        val tgtLang = LanguageCatalog.findByCode(record.targetLangCode) ?: LanguageCatalog.defaultTarget
        val tgtDialect = tgtLang.dialects.firstOrNull { it.name == record.targetDialectName } ?: tgtLang.dialects.first()
        val mode = if (record.mode == TranslationMode.IDIOM.name) TranslationMode.IDIOM else TranslationMode.STANDARD

        _controls.update {
            it.copy(
                sourceText = record.sourceText,
                sourceLanguage = srcLang,
                sourceDialect = srcDialect,
                targetLanguage = tgtLang,
                targetDialect = tgtDialect,
                mode = mode,
                activeTab = AppTab.TRANSLATE,
            )
        }
        translateNow(record.sourceText)
    }

    class Factory(
        private val aiRepository: TranslationAiRepository,
        private val historyRepository: HistoryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DialectlyViewModel(aiRepository, historyRepository) as T
        }
    }
}
