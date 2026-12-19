package org.pangwali.preservation.ui.screens.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.pangwali.preservation.data.db.*
import org.pangwali.preservation.data.repository.CollectionRepository
import org.pangwali.preservation.data.repository.SpeakerRepository
import org.pangwali.preservation.data.settings.SettingsRepository

class CardFieldworkViewModel(
    private val collectionId: String,
    private val collectionRepository: CollectionRepository,
    private val speakerRepository: SpeakerRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val collectionSummary: StateFlow<CollectionProgressSummary?> =
        collectionRepository.getCollectionProgressSummary(collectionId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val cards: StateFlow<List<CollectionCardEntity>> =
        collectionRepository.getCardsForCollection(collectionId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val progressMap: StateFlow<Map<String, CardProgressEntity>> =
        collectionRepository.getProgressForCollection(collectionId)
            .map { list -> list.associateBy { it.cardId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val speakers: StateFlow<List<SpeakerEntity>> =
        speakerRepository.allSpeakers
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isAutoMode: StateFlow<Boolean> = settingsRepository.isAutoIncludeEnabled

    private val _selectedSpeakerUuid = MutableStateFlow<String?>(null)
    val selectedSpeakerUuid: StateFlow<String?> = _selectedSpeakerUuid.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private var hasResumedUndecided = false

    init {
        viewModelScope.launch {
            // Auto-select last selected or recently added speaker if available
            speakers.collect { list ->
                if (_selectedSpeakerUuid.value == null && list.isNotEmpty()) {
                    val lastUuid = settingsRepository.lastSelectedSpeakerUuid.value
                    val targetSpeaker = list.find { it.uuid == lastUuid }
                        ?: list.maxByOrNull { it.createdAt }
                        ?: list.first()
                    _selectedSpeakerUuid.value = targetSpeaker.uuid
                }
            }
        }

        viewModelScope.launch {
            // Resume from first undecided card on initial load
            combine(cards, progressMap) { cardList, pMap ->
                if (!hasResumedUndecided && cardList.isNotEmpty()) {
                    val undecidedIndex = cardList.indexOfFirst { card ->
                        val p = pMap[card.uuid]
                        p == null || p.decision == CardDecision.PENDING
                    }
                    if (undecidedIndex >= 0) {
                        _currentIndex.value = undecidedIndex
                    }
                    hasResumedUndecided = true
                }
            }.collect()
        }
    }

    fun selectSpeaker(uuid: String) {
        _selectedSpeakerUuid.value = uuid
        settingsRepository.setLastSelectedSpeakerUuid(uuid)
    }

    fun toggleAutoMode(enabled: Boolean) {
        settingsRepository.setAutoIncludeEnabled(enabled)
    }

    fun markAsked(cardId: String) {
        viewModelScope.launch {
            collectionRepository.updateCardDecision(collectionId, cardId, CardDecision.ASKED)
        }
    }

    fun markNotAsked(cardId: String) {
        viewModelScope.launch {
            collectionRepository.updateCardDecision(collectionId, cardId, CardDecision.NOT_ASKED)
        }
    }

    fun nextCard() {
        val currentCards = cards.value
        val idx = _currentIndex.value
        if (idx < currentCards.size) {
            val currentCard = currentCards[idx]
            // If in Auto Mode and current card is PENDING, auto mark as ASKED
            if (isAutoMode.value) {
                val p = progressMap.value[currentCard.uuid]
                if (p == null || p.decision == CardDecision.PENDING) {
                    markAsked(currentCard.uuid)
                }
            }
        }

        if (idx < currentCards.size - 1) {
            _currentIndex.value = idx + 1
        }
    }

    fun previousCard() {
        if (_currentIndex.value > 0) {
            _currentIndex.value = _currentIndex.value - 1
        }
    }

    fun jumpToCard(index: Int) {
        if (index in cards.value.indices) {
            _currentIndex.value = index
        }
    }
}
