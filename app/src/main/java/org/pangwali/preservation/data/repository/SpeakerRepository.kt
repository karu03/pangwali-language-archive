package org.pangwali.preservation.data.repository

import org.pangwali.preservation.data.db.SpeakerDao
import org.pangwali.preservation.data.db.SpeakerEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SpeakerRepository(private val speakerDao: SpeakerDao) {
    val allSpeakers: Flow<List<SpeakerEntity>> = speakerDao.getAllSpeakers()
    val speakerCount: Flow<Int> = speakerDao.getSpeakerCount()
    
    private val _activeSpeakerUuid = MutableStateFlow<String?>(null)
    val activeSpeakerUuid: StateFlow<String?> = _activeSpeakerUuid.asStateFlow()

    fun setActiveSpeaker(uuid: String?) {
        _activeSpeakerUuid.value = uuid
    }

    suspend fun getSpeakerByUuid(uuid: String): SpeakerEntity? {
        return speakerDao.getSpeakerByUuid(uuid)
    }

    suspend fun insertSpeaker(speaker: SpeakerEntity) {
        speakerDao.insertSpeaker(speaker)
    }

    suspend fun deleteSpeaker(speaker: SpeakerEntity) {
        speakerDao.deleteSpeaker(speaker)
    }
}
