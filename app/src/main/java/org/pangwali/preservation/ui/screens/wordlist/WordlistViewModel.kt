package org.pangwali.preservation.ui.screens.wordlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.pangwali.preservation.data.db.WordlistEntity
import org.pangwali.preservation.data.repository.*
import org.pangwali.preservation.data.db.WordlistDao
import org.pangwali.preservation.data.db.RecordingType
import org.pangwali.preservation.data.db.Dialect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import android.content.Context
import android.net.Uri
import org.pangwali.preservation.utils.CsvParser

class WordlistViewModel(
    private val wordlistDao: WordlistDao,
    private val recordingRepository: RecordingRepository,
    private val speakerRepository: SpeakerRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    val wordlist: StateFlow<List<WordlistEntity>> = wordlistDao.getAllWordlistItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex = _currentIndex.asStateFlow()

    fun importCsv(context: Context, uri: Uri, dialect: Dialect = Dialect.OTHER) {
        viewModelScope.launch {
            val parseResult = CsvParser.detectAndParse(context, uri)
            
            // 1. Add to elicitation wordlist table from in-memory records (single-pass read)
            val newWords = CsvParser.parseWordlistFromRecords(parseResult.records)
            newWords.forEach { wordlistDao.insertWordlistItem(it) }
            
            // 2. Add to master data (recordings table)
            if (parseResult.type != CsvParser.DetectedType.UNKNOWN) {
                val speakers = speakerRepository.allSpeakers.first()
                val sessions = sessionRepository.allSessions.first()
                
                val targetSpeakerUuid = speakers.firstOrNull()?.uuid ?: "no-speaker-uuid"
                val targetSessionUuid = sessions.firstOrNull()?.uuid ?: "no-session-uuid"

                val recordings = CsvParser.mapToRecordingEntities(
                    parseResult.records,
                    parseResult.type,
                    targetSessionUuid,
                    targetSpeakerUuid,
                    dialect
                )
                recordings.forEach { recordingRepository.insertRecording(it) }
            }
        }
    }

    fun nextWord() {
        if (_currentIndex.value < wordlist.value.size - 1) {
            _currentIndex.value++
        }
    }

    fun previousWord() {
        if (_currentIndex.value > 0) {
            _currentIndex.value--
        }
    }
    
    fun seedInitialWords() {
        viewModelScope.launch {
            if (wordlist.value.isEmpty()) {
                val initialWords = listOf("पानी", "खाना", "घर", "पहाड़", "नदी").mapIndexed { i, hindi ->
                    WordlistEntity(
                        id = "WRD_${String.format("%03d", i + 1)}",
                        hindiWord = hindi,
                        hindiExample = null,
                        targetConcept = null,
                        status = "PENDING"
                    )
                }
                initialWords.forEach { wordlistDao.insertWordlistItem(it) }
            }
        }
    }
}
