package org.pangwali.preservation.data.db

import androidx.room.*
import java.util.UUID

enum class ReviewStatus {
    PENDING, REVIEWED, REJECTED
}

enum class AudioQuality {
    PENDING, GOOD, WARNING, POOR
}

enum class RecordingStatus {
    SAVED, INCOMPLETE, INVALID, RECOVERABLE
}

enum class TranscriptionStatus {
    NOT_STARTED, IN_PROGRESS, COMPLETED, VERIFIED
}

enum class TranslationStatus {
    NOT_STARTED, IN_PROGRESS, COMPLETED, VERIFIED
}

enum class Dialect {
    SACH, KILLAR, DHARWASI, PURTHI, OTHER
}

enum class DialectSource {
    SPEAKER_REPORTED, FIELDWORKER_REPORTED, RESEARCHER_VERIFIED, COMMUNITY_VERIFIED, UNKNOWN
}

enum class RecordingType {
    RAW, PROMPT, TRANSCRIBED
}

enum class Language {
    PANGWALI
}

enum class AgeGroup {
    UNDER_30, AGE_30_50, OVER_50, UNKNOWN
}

enum class CollectionType {
    PROMPT, WORDLIST, LEXICON
}

enum class CardDecision {
    PENDING, ASKED, NOT_ASKED
}

enum class DatasetCategory {
    DAILY_LIFE, FAMILY, AGRICULTURE, FOOD, CULTURE, TRADITIONS, GEOGRAPHY, EDUCATION, OCCUPATION, INTRODUCTION, OTHER
}


@Entity(tableName = "contributors")
data class ContributorEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val contributorCode: String, 
    val name: String,
    val village: String,
    val role: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val sessionCode: String, 
    val contributorUuid: String,
    val name: String,
    val location: String?,
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "speakers")
data class SpeakerEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val speakerCode: String, 
    val contributorUuid: String? = null,
    val name: String?,
    val nativeName: String? = null, // Used for "Community Classification Note"
    val ageYears: String? = null,
    val ageGroup: AgeGroup = AgeGroup.UNKNOWN,
    val gender: String? = null,
    val village: String? = null,
    val notes: String? = null,
    val privacyLevel: String = "RESEARCH_ONLY", // RESEARCH_ONLY, ARCHIVAL, PUBLIC
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "consents")
data class ConsentEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val speakerUuid: String,
    val scope: String, // "Research, Archive, Public"
    val method: String, // "Written, Audio, Digital"
    val audioRecordingUuid: String? = null,
    val version: Int = 1,
    val status: String = "ACTIVE", // ACTIVE, REVOKED
    val createdAt: Long = System.currentTimeMillis(),
    val revokedAt: Long? = null
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val recordingCode: String, 
    val sessionUuid: String,
    val speakerUuid: String,
    val promptUuid: String? = null,
    val consentUuid: String? = null,
    val collectionId: String? = null,
    val cardId: String? = null,
    
    val language: Language = Language.PANGWALI,
    val dialect: Dialect = Dialect.OTHER,
    val dialectSource: DialectSource = DialectSource.UNKNOWN,
    
    val recordingType: RecordingType = RecordingType.RAW,
    val subtype: String? = null,
    
    val category: DatasetCategory = DatasetCategory.OTHER,
    
    val transcriptionStatus: TranscriptionStatus = TranscriptionStatus.NOT_STARTED,
    val translationStatus: TranslationStatus = TranslationStatus.NOT_STARTED,
    val status: RecordingStatus = RecordingStatus.SAVED,
    val audioQuality: AudioQuality = AudioQuality.PENDING,
    val reviewStatus: ReviewStatus = ReviewStatus.PENDING,
    
    // File Metadata
    val audioPath: String?, // Internal app path
    val audioFormat: String? = "WAV",
    val sampleRate: Int? = 48000,
    val bitsPerSample: Int? = 24,
    val channels: Int? = 1,
    val durationMs: Long?,
    val fileSizeBytes: Long? = 0,
    val checksumSha256: String? = null,
    
    // Linguistic Content
    val title: String?,
    val transcript: String? = null,
    val transcriptLanguage: String? = "Pangwali",
    val transcriptScript: String? = null,
    val translation: String? = null,
    val translationLanguage: String? = "Hindi",
    
    val notes: String? = null,
    val qualityFlags: String? = null, // JSON list
    
    val createdAt: Long = System.currentTimeMillis(),
    val verified: Boolean = false, // Legacy field, keeping for compatibility
    val legacyId: String? = null, // To track IDs from previous versions
    
    // Keep for compatibility during migration if needed, but marked as ignored if we want to drop them
    val languageUuid: String = "pangwali-uuid", 
    val varietyUuid: String? = null
)

@Entity(tableName = "languages")
data class LanguageEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val isoCode: String? = null
)

@Entity(tableName = "speech_varieties")
data class SpeechVarietyEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val languageUuid: String,
    val name: String,
    val source: String = "Unknown", // Speaker reported, Fieldworker reported, etc.
    val verificationStatus: String = "unverified"
)

@Entity(tableName = "prompts")
data class PromptEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val text: String,
    val category: String,
    val sourceLanguage: String = "Hindi",
    val promptType: String = "Translation",
    val topic: String? = null,
    val expectedSachConcept: String? = null,
    val subtype: String? = null,
    val status: String? = "ACTIVE"
)

@Entity(tableName = "markers")
data class MarkerEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val recordingUuid: String,
    val startMs: Long,
    val endMs: Long? = null,
    val type: String = "NOTE", 
    val label: String,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lexicon")
data class LexiconEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val pangwali: String,
    val ipa: String?,
    val gloss: String?,
    val english: String?,
    val partOfSpeech: String?,
    val category: String?,
    val languageId: String = "pgg",
    val varietyId: String? = null,
    val dialectNotes: String? = null,
    val exampleSentence: String? = null,
    val custom: Boolean = false
)

@Entity(tableName = "wordlist")
data class WordlistEntity(
    @PrimaryKey val id: String,
    val hindiWord: String,
    val hindiExample: String? = null,
    val targetConcept: String? = null,
    val status: String = "PENDING"
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val originalFileName: String,
    val type: CollectionType,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "collection_cards")
data class CollectionCardEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val collectionId: String,
    val cardIndex: Int,
    val cardType: CollectionType,
    val hindi: String? = null,
    val pangwali: String? = null,
    val ipa: String? = null,
    val gloss: String? = null,
    val english: String? = null,
    val partOfSpeech: String? = null,
    val category: String? = null,
    val subtype: String? = null,
    val topic: String? = null,
    val example: String? = null,
    val concept: String? = null,
    val dialectNotes: String? = null
)

@Entity(
    tableName = "card_progress",
    primaryKeys = ["collectionId", "cardId"]
)
data class CardProgressEntity(
    val collectionId: String,
    val cardId: String,
    val decision: CardDecision = CardDecision.PENDING,
    val updatedAt: Long = System.currentTimeMillis()
)

data class CollectionProgressSummary(
    val collection: CollectionEntity,
    val totalCards: Int,
    val askedCount: Int,
    val notAskedCount: Int,
    val pendingCount: Int,
    val totalAudioDurationMs: Long = 0L,
    val recordedCardIds: Set<String> = emptySet()
) {
    val completedCount: Int get() = askedCount + notAskedCount
    val progressPercentage: Float
        get() = if (totalCards > 0) (completedCount.toFloat() / totalCards) * 100f else 0f
}

// Legacy compatibility for UI/export logic
data class Marker(
    val timestampMs: Long,
    val label: String
)
