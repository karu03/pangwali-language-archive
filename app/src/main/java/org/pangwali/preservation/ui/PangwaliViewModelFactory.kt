package org.pangwali.preservation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import org.pangwali.preservation.data.db.PangwaliDatabase
import org.pangwali.preservation.data.ContributorManager
import org.pangwali.preservation.data.repository.*
import org.pangwali.preservation.data.settings.SettingsRepository
import org.pangwali.preservation.ui.screens.collections.CardFieldworkViewModel
import org.pangwali.preservation.ui.screens.collections.CollectionViewModel
import org.pangwali.preservation.ui.screens.home.HomeViewModel
import org.pangwali.preservation.ui.screens.lexicon.LexiconViewModel
import org.pangwali.preservation.ui.screens.recording.PromptRecordingViewModel
import org.pangwali.preservation.ui.screens.recording.RecordingContextViewModel
import org.pangwali.preservation.ui.screens.recording.RawRecordingViewModel
import org.pangwali.preservation.ui.screens.export.ExportViewModel
import org.pangwali.preservation.ui.screens.prompts.PromptsViewModel
import org.pangwali.preservation.ui.screens.recordings.RecordingsViewModel
import org.pangwali.preservation.ui.screens.speakers.SpeakersViewModel
import org.pangwali.preservation.ui.screens.wordlist.WordlistViewModel
import org.pangwali.preservation.ui.screens.contributor.ContributorViewModel
import java.io.File

class PangwaliViewModelFactory(
    private val speakerRepository: SpeakerRepository,
    private val recordingRepository: RecordingRepository,
    private val promptRepository: PromptRepository,
    private val languageRepository: LanguageRepository,
    private val consentRepository: ConsentRepository,
    private val contributorRepository: ContributorRepository,
    private val sessionRepository: SessionRepository,
    private val markerRepository: MarkerRepository,
    private val contributorManager: ContributorManager,
    private val settingsRepository: SettingsRepository,
    private val cacheDir: File,
    private val database: PangwaliDatabase
) : ViewModelProvider.Factory {

    private val collectionRepository by lazy {
        CollectionRepository(database.collectionDao(), database.recordingDao())
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(speakerRepository, recordingRepository, promptRepository, settingsRepository, cacheDir) as T
            }
            modelClass.isAssignableFrom(ContributorViewModel::class.java) -> {
                ContributorViewModel(contributorManager) as T
            }
            modelClass.isAssignableFrom(RecordingContextViewModel::class.java) -> {
                RecordingContextViewModel() as T
            }
            modelClass.isAssignableFrom(RawRecordingViewModel::class.java) -> {
                RawRecordingViewModel(recordingRepository, speakerRepository, sessionRepository, markerRepository, contributorManager, settingsRepository, cacheDir) as T
            }
            modelClass.isAssignableFrom(SpeakersViewModel::class.java) -> {
                SpeakersViewModel(speakerRepository, recordingRepository, consentRepository, contributorManager, settingsRepository) as T
            }
            modelClass.isAssignableFrom(RecordingsViewModel::class.java) -> {
                RecordingsViewModel(recordingRepository) as T
            }
            modelClass.isAssignableFrom(PromptsViewModel::class.java) -> {
                PromptsViewModel(promptRepository, recordingRepository, speakerRepository, sessionRepository) as T
            }
            modelClass.isAssignableFrom(WordlistViewModel::class.java) -> {
                WordlistViewModel(database.wordlistDao(), recordingRepository, speakerRepository, sessionRepository) as T
            }
            modelClass.isAssignableFrom(ExportViewModel::class.java) -> {
                ExportViewModel(
                    speakerRepository, 
                    recordingRepository, 
                    contributorRepository,
                    sessionRepository,
                    consentRepository,
                    markerRepository
                ) as T
            }
            modelClass.isAssignableFrom(PromptRecordingViewModel::class.java) -> {
                PromptRecordingViewModel(promptRepository, recordingRepository, cacheDir) as T
            }
            modelClass.isAssignableFrom(LexiconViewModel::class.java) -> {
                LexiconViewModel(database.lexiconDao(), recordingRepository, speakerRepository, sessionRepository) as T
            }
            modelClass.isAssignableFrom(CollectionViewModel::class.java) -> {
                CollectionViewModel(collectionRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    fun createCardFieldworkViewModel(collectionId: String): CardFieldworkViewModel {
        return CardFieldworkViewModel(
            collectionId = collectionId,
            collectionRepository = collectionRepository,
            speakerRepository = speakerRepository,
            settingsRepository = settingsRepository
        )
    }
}
