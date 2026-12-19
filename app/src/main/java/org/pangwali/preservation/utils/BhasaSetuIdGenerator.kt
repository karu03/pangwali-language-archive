package org.pangwali.preservation.utils

import java.text.SimpleDateFormat
import java.util.*

object BhasaSetuIdGenerator {

    /**
     * Generates a contributor ID.
     * Example: BSU-C001
     */
    fun generateContributorId(index: Int): String {
        return "BSU-C${index.toString().padStart(3, '0')}"
    }

    /**
     * Generates a session ID.
     * Example: SES-C001-0001
     */
    fun generateSessionId(contributorId: String, sessionIndex: Int): String {
        val cSuffix = contributorId.substringAfter("-")
        return "SES-$cSuffix-${sessionIndex.toString().padStart(4, '0')}"
    }

    /**
     * Generates a speaker ID.
     * Example: SPK-C001-0001
     */
    fun generateSpeakerId(contributorId: String, speakerIndex: Int): String {
        val cSuffix = contributorId.substringAfter("-")
        return "SPK-$cSuffix-${speakerIndex.toString().padStart(4, '0')}"
    }

    /**
     * Generates a recording ID.
     * Example: REC-C001-0001-0001 (Contributor-Speaker-Sequence)
     */
    fun generateRecordingId(contributorId: String, speakerId: String, recordingIndex: Int): String {
        val cSuffix = contributorId.substringAfter("-")
        val sSuffix = speakerId.substringAfterLast("-")
        return "REC-$cSuffix-$sSuffix-${recordingIndex.toString().padStart(4, '0')}"
    }
    
    /**
     * Fallback for quick record session names
     */
    fun generateDefaultSessionName(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date())
    }
}
