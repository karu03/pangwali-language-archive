package org.pangwali.preservation.ui.screens.lexicon

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.pangwali.preservation.data.db.LexiconDao
import org.pangwali.preservation.data.db.LexiconEntity
import org.pangwali.preservation.data.db.Dialect
import org.pangwali.preservation.data.repository.*
import org.pangwali.preservation.utils.CsvParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class LexiconViewModel(
    private val lexiconDao: LexiconDao,
    private val recordingRepository: RecordingRepository,
    private val speakerRepository: SpeakerRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    val allEntries: Flow<List<LexiconEntity>> = lexiconDao.getAllEntries()

    fun importCsv(context: Context, uri: Uri, dialect: Dialect = Dialect.OTHER) {
        viewModelScope.launch {
            val parseResult = CsvParser.detectAndParse(context, uri)
            
            // 1. Add to lexicon table
            if (parseResult.type == CsvParser.DetectedType.LEXICON) {
                parseResult.records.forEach { record ->
                    lexiconDao.insertLexiconEntry(
                        LexiconEntity(
                            uuid = UUID.randomUUID().toString(),
                            pangwali = record["pangwali"] ?: "",
                            ipa = record["ipa"],
                            gloss = record["gloss"],
                            english = record["english"],
                            partOfSpeech = record["pos"],
                            category = record["category"]
                        )
                    )
                }
            }
            
            // 2. Add to master data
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
