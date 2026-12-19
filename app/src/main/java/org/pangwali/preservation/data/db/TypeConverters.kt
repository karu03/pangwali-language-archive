package org.pangwali.preservation.data.db

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    companion object {
        private val gson = Gson()
    }

    @TypeConverter
    fun fromStringList(value: List<String>): String = gson.toJson(value)

    @TypeConverter
    fun toStringList(value: String): List<String> {
        val listType = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(value, listType)
    }

    private inline fun <reified T : Enum<T>> toEnum(value: String, default: T): T {
        return try {
            java.lang.Enum.valueOf(T::class.java, value)
        } catch (e: Exception) {
            default
        }
    }

    @TypeConverter
    fun fromAgeGroup(value: AgeGroup): String = value.name
    @TypeConverter
    fun toAgeGroup(value: String): AgeGroup = toEnum(value, AgeGroup.UNKNOWN)

    @TypeConverter
    fun fromRecordingStatus(value: RecordingStatus): String = value.name
    @TypeConverter
    fun toRecordingStatus(value: String): RecordingStatus = toEnum(value, RecordingStatus.SAVED)

    @TypeConverter
    fun fromDatasetCategory(value: DatasetCategory): String = value.name
    @TypeConverter
    fun toDatasetCategory(value: String): DatasetCategory = toEnum(value, DatasetCategory.OTHER)

    @TypeConverter
    fun fromRecordingType(value: RecordingType): String = value.name
    @TypeConverter
    fun toRecordingType(value: String): RecordingType = toEnum(value, RecordingType.RAW)

    @TypeConverter
    fun fromReviewStatus(value: ReviewStatus): String = value.name
    @TypeConverter
    fun toReviewStatus(value: String): ReviewStatus = toEnum(value, ReviewStatus.PENDING)

    @TypeConverter
    fun fromAudioQuality(value: AudioQuality): String = value.name
    @TypeConverter
    fun toAudioQuality(value: String): AudioQuality = toEnum(value, AudioQuality.PENDING)

    @TypeConverter
    fun fromTranscriptionStatus(value: TranscriptionStatus): String = value.name
    @TypeConverter
    fun toTranscriptionStatus(value: String): TranscriptionStatus = toEnum(value, TranscriptionStatus.NOT_STARTED)

    @TypeConverter
    fun fromTranslationStatus(value: TranslationStatus): String = value.name
    @TypeConverter
    fun toTranslationStatus(value: String): TranslationStatus = toEnum(value, TranslationStatus.NOT_STARTED)

    @TypeConverter
    fun fromDialect(value: Dialect): String = value.name
    @TypeConverter
    fun toDialect(value: String): Dialect = toEnum(value, Dialect.OTHER)

    @TypeConverter
    fun fromDialectSource(value: DialectSource): String = value.name
    @TypeConverter
    fun toDialectSource(value: String): DialectSource = toEnum(value, DialectSource.UNKNOWN)

    @TypeConverter
    fun fromLanguage(value: Language): String = value.name
    @TypeConverter
    fun toLanguage(value: String): Language = toEnum(value, Language.PANGWALI)
}
