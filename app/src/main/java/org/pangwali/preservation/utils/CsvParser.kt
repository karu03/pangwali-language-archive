package org.pangwali.preservation.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.pangwali.preservation.data.db.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object CsvParser {

    enum class DetectedType {
        WORDLIST, TRANSLATION, LEXICON, PROMPTS, UNKNOWN
    }

    data class ParseResult(
        val type: DetectedType,
        val headers: List<String>,
        val records: List<Map<String, String>>
    )

    fun getFileName(context: Context, uri: Uri): String {
        var fileName = "imported_collection.csv"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return fileName
    }

    /**
     * Reads a CSV file once from [uri], correctly handling quoted fields containing commas or quotes.
     */
    fun detectAndParse(context: Context, uri: Uri): ParseResult {
        val records = mutableListOf<Map<String, String>>()
        var headers = listOf<String>()

        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                val headerLine = reader.readLine() ?: return ParseResult(DetectedType.UNKNOWN, emptyList(), emptyList())
                headers = parseCsvLine(headerLine).map { it.lowercase() }
                
                var line = reader.readLine()
                while (line != null) {
                    if (line.isNotBlank()) {
                        val parts = parseCsvLine(line)
                        val record = mutableMapOf<String, String>()
                        headers.forEachIndexed { index, header ->
                            if (index < parts.size) {
                                record[header] = parts[index]
                            }
                        }
                        records.add(record)
                    }
                    line = reader.readLine()
                }
            }
        }

        val type = when {
            headers.contains("hindi") && headers.contains("category") && headers.contains("subtype") -> DetectedType.PROMPTS
            headers.contains("pangwali") && headers.contains("gloss") && (headers.contains("english") || headers.contains("ipa")) -> DetectedType.LEXICON
            headers.contains("hindi") && (headers.contains("pangwali") || headers.contains("target")) -> {
                if (headers.contains("pangwali")) DetectedType.TRANSLATION else DetectedType.WORDLIST
            }
            headers.size == 1 && headers[0] == "hindi" -> DetectedType.WORDLIST
            else -> DetectedType.UNKNOWN
        }

        return ParseResult(type, headers, records)
    }

    fun parseToCollection(
        context: Context,
        uri: Uri,
        customName: String? = null
    ): Pair<CollectionEntity, List<CollectionCardEntity>> {
        val parseResult = detectAndParse(context, uri)
        val fileName = getFileName(context, uri)
        val timestamp = System.currentTimeMillis()
        val collectionUuid = UUID.randomUUID().toString()

        val collectionType = when {
            parseResult.headers.contains("pangwali") && (parseResult.headers.contains("gloss") || parseResult.headers.contains("english") || parseResult.headers.contains("ipa")) -> CollectionType.LEXICON
            parseResult.headers.contains("hindi") && (parseResult.headers.contains("category") || parseResult.headers.contains("subtype") || parseResult.headers.contains("topic")) -> CollectionType.PROMPT
            else -> CollectionType.WORDLIST
        }

        val cleanName = customName?.trim()?.takeIf { it.isNotEmpty() }
            ?: fileName.substringBeforeLast(".").ifBlank {
                "Collection ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(timestamp))}"
            }

        val collection = CollectionEntity(
            uuid = collectionUuid,
            name = cleanName,
            originalFileName = fileName,
            type = collectionType,
            createdAt = timestamp
        )

        val cards = parseResult.records.mapIndexed { index, record ->
            CollectionCardEntity(
                uuid = UUID.randomUUID().toString(),
                collectionId = collectionUuid,
                cardIndex = index,
                cardType = collectionType,
                hindi = record["hindi"] ?: record["hindi word"] ?: record["prompt"],
                pangwali = record["pangwali"] ?: record["sach"] ?: record["word"],
                ipa = record["ipa"],
                gloss = record["gloss"] ?: record["hindi gloss"],
                english = record["english"] ?: record["meaning"],
                partOfSpeech = record["pos"] ?: record["part of speech"] ?: record["partofspeech"],
                category = record["category"] ?: record["domain"],
                subtype = record["subtype"],
                topic = record["topic"],
                example = record["example"] ?: record["example sentence"] ?: record["hindi example"],
                concept = record["concept"] ?: record["target concept"] ?: record["target"],
                dialectNotes = record["dialect notes"] ?: record["notes"] ?: record["remark"]
            )
        }

        return Pair(collection, cards)
    }

    /**
     * Splits a CSV line while respecting quoted values and escaped double quotes ("").
     */
    fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    sb.append('"')
                    i++ // Skip escaped quote
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                result.add(sb.toString().trim())
                sb.clear()
            } else {
                sb.append(c)
            }
            i++
        }
        result.add(sb.toString().trim())
        return result
    }

    fun mapToRecordingEntities(
        records: List<Map<String, String>>, 
        type: DetectedType,
        sessionUuid: String,
        speakerUuid: String,
        dialect: Dialect = Dialect.OTHER
    ): List<RecordingEntity> {
        val timestamp = System.currentTimeMillis()
        return records.mapIndexed { index, record ->
            RecordingEntity(
                uuid = UUID.randomUUID().toString(),
                recordingCode = "IMP-${type.name}-$timestamp-$index",
                sessionUuid = sessionUuid,
                speakerUuid = speakerUuid,
                language = Language.PANGWALI,
                dialect = dialect,
                dialectSource = DialectSource.COMMUNITY_VERIFIED,
                recordingType = RecordingType.TRANSCRIBED,
                subtype = type.name,
                category = DatasetCategory.OTHER,
                status = RecordingStatus.SAVED,
                audioPath = null,
                durationMs = null,
                fileSizeBytes = null,
                title = record["title"] ?: record["hindi"] ?: record["pangwali"] ?: "Imported Item",
                transcript = record["pangwali"],
                translation = record["hindi"] ?: record["english"],
                notes = record["notes"] ?: record["gloss"],
                createdAt = timestamp
            )
        }
    }

    fun parseWordlistFromRecords(records: List<Map<String, String>>): List<WordlistEntity> {
        val timestamp = System.currentTimeMillis()
        return records.mapIndexed { index, record ->
            WordlistEntity(
                id = "WRD_EXT_${timestamp}_$index",
                hindiWord = record["hindi"] ?: record.values.firstOrNull() ?: "Unknown",
                hindiExample = record["example"],
                targetConcept = record["concept"] ?: record["target"],
                status = "PENDING"
            )
        }
    }

    fun parsePromptsFromRecords(records: List<Map<String, String>>): List<PromptEntity> {
        return records.map { record ->
            PromptEntity(
                uuid = UUID.randomUUID().toString(),
                text = record["hindi"] ?: record.values.firstOrNull() ?: "",
                category = record["category"] ?: "General",
                sourceLanguage = "Hindi",
                promptType = "Translation",
                subtype = record["subtype"],
                status = "ACTIVE"
            )
        }
    }

    fun parseWordlistCsv(context: Context, uri: Uri): List<WordlistEntity> {
        val result = detectAndParse(context, uri)
        return parseWordlistFromRecords(result.records)
    }

    fun parsePromptsCsv(context: Context, uri: Uri): List<PromptEntity> {
        val result = detectAndParse(context, uri)
        return parsePromptsFromRecords(result.records)
    }
}
