package org.pangwali.preservation.utils

import org.pangwali.preservation.data.db.*
import java.text.SimpleDateFormat
import java.util.*

object ExportFormats {

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US)
    private val displayDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    private fun toVariantCode(variety: String?, dialect: Dialect): String {
        if (dialect != Dialect.OTHER) return "P_${dialect.name}"
        if (variety == null || variety.isBlank() || variety == "null") return ""
        val name = variety.substringAfter("variety-").uppercase().trim()
        return "P_$name"
    }

    /**
     * Generates a comprehensive CSV linking speakers to their recordings.
     * Follows the Master Data schema.
     */
    fun generateMasterDatasetCsv(
        recordings: List<RecordingEntity>, 
        speakers: List<SpeakerEntity>,
        sessions: List<SessionEntity>,
        contributors: List<ContributorEntity>,
        consents: List<ConsentEntity>
    ): String {
        val sb = StringBuilder()
        val dateFormat = displayDateFormat
        
        val header = listOf(
            "Recording_UUID", "Recording_Code", "Filename", "Duration_Sec", "Date_Recorded",
            "Recording_Status", "Audio_Quality", "Review_Status", "Transcription_Status", "Translation_Status",
            "Audio_SHA256", "Audio_Size_Bytes",
            "Language", "Dialect", "Dialect_Source",
            "Recording_Type", "Subtype", "Category", 
            "Collection_ID", "Card_ID", "Prompt_UUID",
            "Transcript", "Transcript_Lang", "Transcript_Script",
            "Translation", "Translation_Lang",
            "Notes",
            "Speaker_UUID", "Speaker_Code", "Speaker_Name", "Village", "Age_Years", "Age_Group", "Gender",
            "Session_UUID", "Session_Code", "Session_Name", "Session_Location", "Session_Started",
            "Contributor_UUID", "Contributor_Code", "Contributor_Name", "Contributor_Role",
            "Consent_UUID", "Consent_Scope", "Consent_Method", "Consent_Status",
            "Variant_Legacy"
        )
        sb.append(header.joinToString(",") + "\n")
        
        val speakerMap = speakers.associateBy { it.uuid }
        val sessionMap = sessions.associateBy { it.uuid }
        val contributorMap = contributors.associateBy { it.uuid }
        val consentMap = consents.associateBy { it.speakerUuid }
        
        recordings.forEach { rec ->
            val speaker = speakerMap[rec.speakerUuid]
            val session = sessionMap[rec.sessionUuid]
            val contributor = speaker?.contributorUuid?.let { contributorMap[it] } ?: session?.contributorUuid?.let { contributorMap[it] }
            val consent = consentMap[rec.speakerUuid]
            
            val durationSecs = rec.durationMs?.let { String.format(Locale.US, "%.2f", it / 1000.0) } ?: ""
            val dateStr = dateFormat.format(Date(rec.createdAt))
            val audioFilename = rec.audioPath?.substringAfterLast("/") ?: ""
            
            val row = listOf(
                rec.uuid,
                rec.recordingCode,
                if (audioFilename.isNotEmpty()) "AUDIO/${rec.recordingType.name}/$audioFilename" else "",
                durationSecs,
                dateStr,
                rec.status.name,
                rec.audioQuality.name,
                rec.reviewStatus.name,
                rec.transcriptionStatus.name,
                rec.translationStatus.name,
                rec.checksumSha256 ?: "",
                rec.fileSizeBytes?.toString() ?: "",
                rec.language.name,
                rec.dialect.name,
                rec.dialectSource.name,
                rec.recordingType.name,
                rec.subtype ?: "",
                rec.category.name,
                rec.collectionId ?: "",
                rec.cardId ?: "",
                rec.promptUuid ?: "",
                escapeCsv(rec.transcript ?: ""),
                if (rec.transcript != null) rec.transcriptLanguage ?: "" else "",
                if (rec.transcript != null) rec.transcriptScript ?: "" else "",
                escapeCsv(rec.translation ?: ""),
                if (rec.translation != null) rec.translationLanguage ?: "" else "",
                escapeCsv(rec.notes ?: ""),
                speaker?.uuid ?: "",
                speaker?.speakerCode ?: "",
                escapeCsv(speaker?.name ?: ""),
                escapeCsv(speaker?.village ?: ""),
                speaker?.ageYears ?: "",
                speaker?.ageGroup?.name ?: "",
                speaker?.gender ?: "",
                session?.uuid ?: "",
                session?.sessionCode ?: "",
                escapeCsv(session?.name ?: ""),
                escapeCsv(session?.location ?: ""),
                session?.startedAt?.let { dateFormat.format(Date(it)) } ?: "",
                contributor?.uuid ?: "",
                contributor?.contributorCode ?: "",
                escapeCsv(contributor?.name ?: ""),
                escapeCsv(contributor?.role ?: ""),
                consent?.uuid ?: "",
                consent?.scope ?: "",
                consent?.method ?: "",
                consent?.status ?: "",
                toVariantCode(rec.varietyUuid ?: speaker?.nativeName, rec.dialect)
            )
            sb.append(row.joinToString(",") + "\n")
        }
        return sb.toString()
    }

    fun generateContributorCsv(contributors: List<ContributorEntity>): String {
        val sb = StringBuilder()
        sb.append("UUID,Code,Name,Village,Role,CreatedAt\n")
        val dateFormat = displayDateFormat
        contributors.forEach { c ->
            sb.append("${c.uuid},${c.contributorCode},${escapeCsv(c.name)},${escapeCsv(c.village)},${escapeCsv(c.role ?: "")},${dateFormat.format(Date(c.createdAt))}\n")
        }
        return sb.toString()
    }

    fun generateSpeakerCsv(speakers: List<SpeakerEntity>): String {
        val sb = StringBuilder()
        sb.append("UUID,Code,ContributorUUID,Name,Variant,AgeYears,AgeGroup,Gender,Village,PrivacyLevel,IsArchived,CreatedAt\n")
        val dateFormat = displayDateFormat
        speakers.forEach { s ->
            sb.append("${s.uuid},${s.speakerCode},${s.contributorUuid ?: ""},${escapeCsv(s.name ?: "")},${toVariantCode(s.nativeName, Dialect.OTHER)},${s.ageYears ?: ""},${s.ageGroup},${s.gender ?: ""},${escapeCsv(s.village ?: "")},${s.privacyLevel},${s.isArchived},${dateFormat.format(Date(s.createdAt))}\n")
        }
        return sb.toString()
    }

    fun generateMarkerCsv(markers: List<MarkerEntity>): String {
        val sb = StringBuilder()
        sb.append("UUID,RecordingUUID,StartMs,EndMs,Type,Label,Note,CreatedAt\n")
        markers.forEach { m ->
            sb.append("${m.uuid},${m.recordingUuid},${m.startMs},${m.endMs ?: ""},${m.type},${escapeCsv(m.label)},${escapeCsv(m.note ?: "")},${m.createdAt}\n")
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\"")) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    /**
     * Generates a comprehensive JSON metadata file with exactly mapped keys.
     */
    fun generateCompleteMetadataJson(
        recordings: List<RecordingEntity>, 
        speakers: List<SpeakerEntity>,
        sessions: List<SessionEntity>,
        contributors: List<ContributorEntity>,
        consents: List<ConsentEntity>,
        markers: List<MarkerEntity>
    ): String {
        val data = mapOf(
            "export_date" to isoFormat.format(Date()),
            "stats" to mapOf(
                "total_recordings" to recordings.size,
                "total_speakers" to speakers.size,
                "total_sessions" to sessions.size,
                "total_contributors" to contributors.size
            ),
            "contributors" to contributors,
            "speakers" to speakers.map { s ->
                mapOf(
                    "uuid" to s.uuid,
                    "speakerCode" to s.speakerCode,
                    "contributorUuid" to s.contributorUuid,
                    "name" to s.name,
                    "variant" to toVariantCode(s.nativeName, Dialect.OTHER),
                    "ageYears" to s.ageYears,
                    "ageGroup" to s.ageGroup.name,
                    "gender" to s.gender,
                    "village" to s.village,
                    "notes" to s.notes,
                    "privacyLevel" to s.privacyLevel,
                    "isArchived" to s.isArchived,
                    "createdAt" to s.createdAt
                )
            },
            "sessions" to sessions,
            "consents" to consents,
            "recordings" to recordings.map { r ->
                mapOf(
                    "uuid" to r.uuid,
                    "recordingCode" to r.recordingCode,
                    "sessionUuid" to r.sessionUuid,
                    "speakerUuid" to r.speakerUuid,
                    "collectionId" to r.collectionId,
                    "cardId" to r.cardId,
                    "language" to r.language.name,
                    "dialect" to r.dialect.name,
                    "dialectSource" to r.dialectSource.name,
                    "recordingType" to r.recordingType.name,
                    "subtype" to r.subtype,
                    "category" to r.category.name,
                    "recordingStatus" to r.status.name,
                    "transcriptionStatus" to r.transcriptionStatus.name,
                    "translationStatus" to r.translationStatus.name,
                    "audioQuality" to r.audioQuality.name,
                    "reviewStatus" to r.reviewStatus.name,
                    "audioPath" to r.audioPath,
                    "durationMs" to r.durationMs,
                    "createdAt" to r.createdAt
                )
            },
            "markers" to markers
        )
        return com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(data)
    }

    fun generateManifestCsv(recordings: List<RecordingEntity>): String {
        val sb = StringBuilder()
        sb.append("uuid,code,speakerUuid,collectionId,cardId,category,language,dialect,type,subtype,durationMs,timestamp,audioPath,transcript,translation,status\n")
        recordings.forEach { rec ->
            sb.append("${rec.uuid},${rec.recordingCode},${rec.speakerUuid},${rec.collectionId ?: ""},${rec.cardId ?: ""},${rec.category},${rec.language.name},${rec.dialect.name},${rec.recordingType.name},${rec.subtype ?: ""},${rec.durationMs ?: ""},${rec.createdAt},${rec.audioPath?.substringAfterLast("/") ?: ""},\"${rec.transcript ?: ""}\",\"${rec.translation ?: ""}\",${rec.status.name}\n")
        }
        return sb.toString()
    }
}
