package org.pangwali.preservation.ui.screens.speakers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.pangwali.preservation.data.ContributorManager
import org.pangwali.preservation.data.db.*
import org.pangwali.preservation.data.repository.SpeakerRepository
import org.pangwali.preservation.data.repository.RecordingRepository
import org.pangwali.preservation.data.repository.ConsentRepository
import org.pangwali.preservation.data.settings.SettingsRepository
import org.pangwali.preservation.utils.BhasaSetuIdGenerator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.*

class SpeakersViewModel(
    private val speakerRepository: SpeakerRepository,
    private val recordingRepository: RecordingRepository,
    private val consentRepository: ConsentRepository,
    private val contributorManager: ContributorManager,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val speakers: StateFlow<List<SpeakerEntity>> = speakerRepository.allSpeakers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recordings: StateFlow<List<RecordingEntity>> = recordingRepository.allRecordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addSpeaker(
        name: String?,
        village: String?,
        age: String?,
        languageId: String = "pgg",
        varietyId: String? = null,
        gender: String? = null,
        isConsentGiven: Boolean = true
    ) {
        viewModelScope.launch {
            val contributor = contributorManager.currentContributor.value
            val contributorUuid = contributor?.uuid
            val contributorCode = contributor?.contributorCode ?: "UNKNOWN"
            
            val count = speakers.value.size + 1
            val speakerCode = BhasaSetuIdGenerator.generateSpeakerId(contributorCode, count)
            val speakerUuid = UUID.randomUUID().toString()
            
            val newSpeaker = SpeakerEntity(
                uuid = speakerUuid,
                speakerCode = speakerCode,
                contributorUuid = contributorUuid,
                name = name,
                nativeName = varietyId,
                ageYears = age,
                ageGroup = AgeGroup.UNKNOWN,
                gender = gender,
                village = village,
                notes = null,
                isArchived = false
            )
            
            if (isConsentGiven) {
                val consentUuid = UUID.randomUUID().toString()
                val consent = ConsentEntity(
                    uuid = consentUuid,
                    speakerUuid = speakerUuid,
                    scope = "Research, Archive, Public",
                    method = "Digital",
                    audioRecordingUuid = null,
                    version = 1
                )
                consentRepository.insertConsent(consent)
            }
            
            speakerRepository.insertSpeaker(newSpeaker)
            settingsRepository.setLastSelectedSpeakerUuid(speakerUuid)
        }
    }
}
