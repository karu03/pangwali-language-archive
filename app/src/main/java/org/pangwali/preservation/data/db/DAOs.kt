package org.pangwali.preservation.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ContributorDao {
    @Query("SELECT * FROM contributors LIMIT 1")
    suspend fun getSelf(): ContributorEntity?

    @Query("SELECT * FROM contributors")
    fun getAllContributors(): Flow<List<ContributorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContributor(contributor: ContributorEntity)

    @Query("SELECT * FROM contributors WHERE uuid = :uuid")
    suspend fun getContributorByUuid(uuid: String): ContributorEntity?

    @Query("SELECT * FROM contributors WHERE contributorCode = :code")
    suspend fun getContributorByCode(code: String): ContributorEntity?
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY createdAt DESC")
    fun getAllSessions(): Flow<List<SessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE uuid = :uuid")
    suspend fun getSessionByUuid(uuid: String): SessionEntity?

    @Query("DELETE FROM sessions WHERE uuid = :uuid")
    suspend fun deleteSessionByUuid(uuid: String)
}

@Dao
interface SpeakerDao {
    @Query("SELECT * FROM speakers WHERE isArchived = 0")
    fun getAllSpeakers(): Flow<List<SpeakerEntity>>

    @Query("SELECT * FROM speakers WHERE uuid = :uuid")
    suspend fun getSpeakerByUuid(uuid: String): SpeakerEntity?

    @Query("SELECT * FROM speakers WHERE speakerCode = :code")
    suspend fun getSpeakerByCode(code: String): SpeakerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpeaker(speaker: SpeakerEntity)

    @Update
    suspend fun updateSpeaker(speaker: SpeakerEntity)

    @Delete
    suspend fun deleteSpeaker(speaker: SpeakerEntity)

    @Query("SELECT COUNT(*) FROM speakers")
    fun getSpeakerCount(): Flow<Int>
}

@Dao
interface ConsentDao {
    @Query("SELECT * FROM consents")
    fun getAllConsents(): Flow<List<ConsentEntity>>

    @Query("SELECT * FROM consents WHERE speakerUuid = :speakerUuid ORDER BY createdAt DESC")
    fun getConsentsBySpeaker(speakerUuid: String): Flow<List<ConsentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsent(consent: ConsentEntity)
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY createdAt DESC")
    fun getAllRecordings(): Flow<List<RecordingEntity>>

    @Query("SELECT * FROM recordings WHERE speakerUuid = :speakerUuid ORDER BY createdAt DESC")
    fun getRecordingsBySpeaker(speakerUuid: String): Flow<List<RecordingEntity>>

    @Query("SELECT * FROM recordings WHERE sessionUuid = :sessionUuid ORDER BY createdAt DESC")
    fun getRecordingsBySession(sessionUuid: String): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity)

    @Delete
    suspend fun deleteRecording(recording: RecordingEntity)

    @Query("DELETE FROM recordings WHERE uuid = :uuid")
    suspend fun deleteRecordingByUuid(uuid: String)

    @Query("SELECT SUM(durationMs) FROM recordings")
    fun getTotalDurationMs(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM recordings WHERE category = :category")
    fun getCountByCategory(category: DatasetCategory): Flow<Int>
}

@Dao
interface LanguageDao {
    @Query("SELECT * FROM languages")
    fun getAllLanguages(): Flow<List<LanguageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLanguage(language: LanguageEntity)

    @Query("SELECT * FROM languages WHERE name = :name")
    suspend fun getLanguageByName(name: String): LanguageEntity?

    @Query("SELECT * FROM languages WHERE uuid = :uuid")
    suspend fun getLanguageByUuid(uuid: String): LanguageEntity?
}

@Dao
interface SpeechVarietyDao {
    @Query("SELECT * FROM speech_varieties WHERE languageUuid = :languageUuid")
    fun getVarietiesByLanguage(languageUuid: String): Flow<List<SpeechVarietyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariety(variety: SpeechVarietyEntity)

    @Query("SELECT * FROM speech_varieties WHERE uuid = :uuid")
    suspend fun getVarietyByUuid(uuid: String): SpeechVarietyEntity?
}

@Dao
interface PromptDao {
    @Query("SELECT * FROM prompts")
    fun getAllPrompts(): Flow<List<PromptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrompt(prompt: PromptEntity)

    @Query("SELECT * FROM prompts WHERE uuid = :uuid")
    suspend fun getPromptByUuid(uuid: String): PromptEntity?
}

@Dao
interface MarkerDao {
    @Query("SELECT * FROM markers")
    fun getAllMarkers(): Flow<List<MarkerEntity>>

    @Query("SELECT * FROM markers WHERE recordingUuid = :recordingUuid ORDER BY startMs ASC")
    fun getMarkersByRecording(recordingUuid: String): Flow<List<MarkerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarker(marker: MarkerEntity)

    @Delete
    suspend fun deleteMarker(marker: MarkerEntity)
}

@Dao
interface LexiconDao {
    @Query("SELECT * FROM lexicon")
    fun getAllEntries(): Flow<List<LexiconEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLexiconEntry(entry: LexiconEntity)

    @Delete
    suspend fun deleteLexiconEntry(entry: LexiconEntity)
}

@Dao
interface WordlistDao {
    @Query("SELECT * FROM wordlist")
    fun getAllWordlistItems(): Flow<List<WordlistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWordlistItem(item: WordlistEntity)
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collections ORDER BY createdAt DESC")
    fun getAllCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections WHERE uuid = :uuid")
    suspend fun getCollectionByUuid(uuid: String): CollectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity)

    @Query("UPDATE collections SET name = :name WHERE uuid = :uuid")
    suspend fun renameCollection(uuid: String, name: String)

    @Query("DELETE FROM collections WHERE uuid = :uuid")
    suspend fun deleteCollectionByUuid(uuid: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<CollectionCardEntity>)

    @Query("SELECT * FROM collection_cards WHERE collectionId = :collectionId ORDER BY cardIndex ASC")
    fun getCardsForCollection(collectionId: String): Flow<List<CollectionCardEntity>>

    @Query("SELECT * FROM collection_cards WHERE collectionId = :collectionId ORDER BY cardIndex ASC")
    suspend fun getCardsListForCollection(collectionId: String): List<CollectionCardEntity>

    @Query("SELECT * FROM collection_cards WHERE uuid = :cardId")
    suspend fun getCardByUuid(cardId: String): CollectionCardEntity?

    @Query("DELETE FROM collection_cards WHERE collectionId = :collectionId")
    suspend fun deleteCardsForCollection(collectionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCardProgress(progress: CardProgressEntity)

    @Query("SELECT * FROM card_progress WHERE collectionId = :collectionId")
    fun getProgressForCollection(collectionId: String): Flow<List<CardProgressEntity>>

    @Query("SELECT * FROM card_progress WHERE collectionId = :collectionId")
    suspend fun getProgressListForCollection(collectionId: String): List<CardProgressEntity>

    @Query("DELETE FROM card_progress WHERE collectionId = :collectionId")
    suspend fun deleteProgressForCollection(collectionId: String)
}
