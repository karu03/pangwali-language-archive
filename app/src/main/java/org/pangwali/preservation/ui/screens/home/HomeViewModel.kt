package org.pangwali.preservation.ui.screens.home

import android.os.StatFs
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.pangwali.preservation.data.db.DatasetCategory
import org.pangwali.preservation.data.db.RecordingType
import org.pangwali.preservation.data.repository.PromptRepository
import org.pangwali.preservation.data.repository.RecordingRepository
import org.pangwali.preservation.data.repository.SpeakerRepository
import org.pangwali.preservation.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File

data class SpeakerSummary(
    val uuid: String,
    val code: String,
    val name: String?,
    val durationMs: Long
)

data class DataHealth(
    val total: Int,
    val storageAvailableGb: Double
    )

data class HomeUiState(
    val speakerCount: Int = 0,
    val recordingCount: Int = 0,
    val totalDurationMs: Long = 0,
    val health: DataHealth? = null,
    val isAutoSaveEnabled: Boolean = true,
    val isOnline: Boolean = false,
    val hindiPromptProgress: Float = 0f,
    val naturalSpeechProgress: Float = 0f,
    val recentSpeakers: List<SpeakerSummary> = emptyList()
)

class HomeViewModel(
    private val speakerRepository: SpeakerRepository,
    private val recordingRepository: RecordingRepository,
    private val promptRepository: PromptRepository,
    private val settingsRepository: SettingsRepository,
    private val cacheDir: File
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                speakerRepository.allSpeakers,
                recordingRepository.allRecordings,
                recordingRepository.getTotalDurationMs(),
                promptRepository.allPrompts,
                settingsRepository.isAutoSaveEnabled
            ) { speakers, recordings, totalDuration, prompts, autoSave ->
                
                // Calculate Progress
                val promptCount = prompts.size
                // P0: Hindi Prompt (Mapping: RecordingType.PROMPT)
                val hindiCount = recordings.count { it.recordingType == RecordingType.PROMPT }
                val hindiProgress = if (promptCount > 0) hindiCount.toFloat() / promptCount else 0f
                
                // P1: Natural Speech (Mapping: RecordingType.RAW)
                val naturalCount = recordings.count { it.recordingType == RecordingType.RAW }
                val naturalProgress = (naturalCount.toFloat() / 50f).coerceAtMost(1f)
                
                // Recent Speakers
                val recentSpeakerUuuids = recordings
                    .sortedByDescending { it.createdAt }
                    .map { it.speakerUuid }
                    .distinct()
                    .take(5)
                
                val recentSpeakers = recentSpeakerUuuids.mapNotNull { uuid ->
                    val speaker = speakers.find { it.uuid == uuid }
                    if (speaker != null) {
                        SpeakerSummary(
                            uuid = speaker.uuid,
                            code = speaker.speakerCode,
                            name = speaker.name,
                            durationMs = recordings.filter { it.speakerUuid == uuid }.sumOf { it.durationMs ?: 0L }
                        )
                    } else null
                }
                
                HomeUiState(
                    speakerCount = speakers.size,
                    recordingCount = recordings.size,
                    totalDurationMs = totalDuration ?: 0L,
                    health = null,
                    isAutoSaveEnabled = autoSave,
                    isOnline = false,
                    hindiPromptProgress = hindiProgress,
                    naturalSpeechProgress = naturalProgress,
                    recentSpeakers = recentSpeakers
                )
            }.collect {
                _uiState.value = it
            }
        }
    }

    fun toggleAutoSave(enabled: Boolean) {
        settingsRepository.setAutoSaveEnabled(enabled)
    }
}
