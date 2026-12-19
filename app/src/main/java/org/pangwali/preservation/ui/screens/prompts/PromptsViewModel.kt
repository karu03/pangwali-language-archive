package org.pangwali.preservation.ui.screens.prompts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.net.Uri
import org.pangwali.preservation.data.db.PromptEntity
import org.pangwali.preservation.data.db.RecordingType
import org.pangwali.preservation.data.db.Dialect
import org.pangwali.preservation.data.repository.*
import org.pangwali.preservation.utils.CsvParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class PromptsViewModel(
    private val promptRepository: PromptRepository,
    private val recordingRepository: RecordingRepository,
    private val speakerRepository: SpeakerRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    val prompts: StateFlow<List<PromptEntity>> = promptRepository.allPrompts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            if (prompts.value.isEmpty()) {
                promptRepository.seedDefaultPrompts()
            }
        }
    }

    fun addPrompt(hindi: String, category: String) {
        viewModelScope.launch {
            val count = prompts.value.size + 1
            val id = "PRM_${String.format("%03d", count)}"
            val newPrompt = PromptEntity(UUID.randomUUID().toString(), hindi, category, "Hindi", "Translation", null, null, null, "ACTIVE")
            promptRepository.insertPrompt(newPrompt)
        }
    }

    fun importCsv(context: Context, uri: Uri, dialect: Dialect = Dialect.OTHER) {
        viewModelScope.launch {
            val parseResult = CsvParser.detectAndParse(context, uri)
            
            // 1. Add to elicitation prompts table from in-memory records (single-pass read)
            val newPrompts = CsvParser.parsePromptsFromRecords(parseResult.records)
            newPrompts.forEach { promptRepository.insertPrompt(it) }
            
            // 2. Add to master data (recordings table) if it's structured data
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
}
