package org.pangwali.preservation.data.repository

import org.pangwali.preservation.data.db.LanguageDao
import org.pangwali.preservation.data.db.LanguageEntity
import org.pangwali.preservation.data.db.SpeechVarietyDao
import org.pangwali.preservation.data.db.SpeechVarietyEntity
import kotlinx.coroutines.flow.Flow

class LanguageRepository(
    private val languageDao: LanguageDao,
    private val varietyDao: SpeechVarietyDao
) {
    val allLanguages: Flow<List<LanguageEntity>> = languageDao.getAllLanguages()
    
    fun getVarietiesByLanguage(languageUuid: String): Flow<List<SpeechVarietyEntity>> {
        return varietyDao.getVarietiesByLanguage(languageUuid)
    }

    suspend fun insertLanguage(language: LanguageEntity) = languageDao.insertLanguage(language)
    suspend fun insertVariety(variety: SpeechVarietyEntity) = varietyDao.insertVariety(variety)

    suspend fun getLanguageByUuid(uuid: String): LanguageEntity? = languageDao.getLanguageByUuid(uuid)
    suspend fun getVarietyByUuid(uuid: String): SpeechVarietyEntity? = varietyDao.getVarietyByUuid(uuid)
}
