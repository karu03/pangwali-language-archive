package org.pangwali.preservation.ui.screens.export

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.pangwali.preservation.data.db.*
import org.pangwali.preservation.data.repository.*
import org.pangwali.preservation.utils.ExportFormats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class ExportViewModel(
    private val speakerRepository: SpeakerRepository,
    private val recordingRepository: RecordingRepository,
    private val contributorRepository: ContributorRepository,
    private val sessionRepository: SessionRepository,
    private val consentRepository: ConsentRepository,
    private val markerRepository: MarkerRepository
) : ViewModel() {

    private val _isExporting = MutableStateFlow(false)
    val isExporting = _isExporting.asStateFlow()

    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus = _exportStatus.asStateFlow()

    fun generateExport(destination: Uri, contentResolver: ContentResolver) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            _exportStatus.value = "Preparing your export..."
            try {
                withContext(Dispatchers.IO) {
                    val speakers = speakerRepository.allSpeakers.first()
                    val recordings = recordingRepository.allRecordings.first()
                    val contributors = contributorRepository.allContributors.first()
                    val sessions = sessionRepository.allSessions.first()
                    val consents = consentRepository.allConsents.first()
                    val markers = markerRepository.allMarkers.first()
                    val addedEntries = HashSet<String>()
                    val output = contentResolver.openOutputStream(destination, "w")
                        ?: error("Android could not open the selected save location.")

                    ZipOutputStream(BufferedOutputStream(output)).use { zipOut ->
                        _exportStatus.value = "Writing research metadata..."
                        val masterData = ExportFormats.generateMasterDatasetCsv(recordings, speakers, sessions, contributors, consents).toByteArray(Charsets.UTF_8)
                        addToZip(zipOut, "MASTER_DATA.csv", masterData)
                        addToZip(zipOut, "METADATA.csv", masterData)
                        addToZip(zipOut, "contributors.csv", ExportFormats.generateContributorCsv(contributors).toByteArray(Charsets.UTF_8))
                        addToZip(zipOut, "speakers.csv", ExportFormats.generateSpeakerCsv(speakers).toByteArray(Charsets.UTF_8))
                        addToZip(zipOut, "markers.csv", ExportFormats.generateMarkerCsv(markers).toByteArray(Charsets.UTF_8))
                        addToZip(
                            zipOut,
                            "metadata_complete.json",
                            ExportFormats.generateCompleteMetadataJson(recordings, speakers, sessions, contributors, consents, markers).toByteArray(Charsets.UTF_8)
                        )

                        val rawRecordings = recordings.filter { it.recordingType == RecordingType.RAW && it.audioPath != null }
                        val promptedRecordings = recordings.filter { it.recordingType == RecordingType.PROMPT && it.audioPath != null }
                        val transcribedRecordings = recordings.filter { it.recordingType == RecordingType.TRANSCRIBED && it.audioPath != null }

                        if (rawRecordings.isNotEmpty()) {
                            addToZip(zipOut, "AUDIO/RAW/manifest.csv", ExportFormats.generateManifestCsv(rawRecordings).toByteArray(Charsets.UTF_8))
                            addAudioFilesToZip(zipOut, rawRecordings, "AUDIO/RAW/", addedEntries)
                        }
                        if (promptedRecordings.isNotEmpty()) {
                            addToZip(zipOut, "AUDIO/PROMPT/manifest.csv", ExportFormats.generateManifestCsv(promptedRecordings).toByteArray(Charsets.UTF_8))
                            addAudioFilesToZip(zipOut, promptedRecordings, "AUDIO/PROMPT/", addedEntries)
                        }
                        if (transcribedRecordings.isNotEmpty()) {
                            addToZip(zipOut, "AUDIO/TRANSCRIBED/manifest.csv", ExportFormats.generateManifestCsv(transcribedRecordings).toByteArray(Charsets.UTF_8))
                            addAudioFilesToZip(zipOut, transcribedRecordings, "AUDIO/TRANSCRIBED/", addedEntries)
                        }
                    }
                }
                _exportStatus.value = "Export complete. The archive was saved to the location you selected."
            } catch (e: Exception) {
                _exportStatus.value = "Export failed: ${e.message ?: "The selected location could not be written."}"
            } finally {
                _isExporting.value = false
            }
        }
    }

    private fun addAudioFilesToZip(
        zipOut: ZipOutputStream, 
        recordings: List<RecordingEntity>, 
        prefix: String,
        addedEntries: MutableSet<String>
    ) {
        recordings.forEachIndexed { index, rec ->
            val path = rec.audioPath ?: return@forEachIndexed
            val audioFile = File(path)
            val entryName = "$prefix${audioFile.name}"
            
            if (audioFile.exists() && !addedEntries.contains(entryName)) {
                _exportStatus.value = "Adding audio to $prefix ${index + 1}/${recordings.size}..."
                val entry = ZipEntry(entryName)
                zipOut.putNextEntry(entry)
                FileInputStream(audioFile).use { input ->
                    input.copyTo(zipOut)
                }
                zipOut.closeEntry()
                addedEntries.add(entryName)
            }
        }
    }

    private fun addToZip(zipOut: ZipOutputStream, fileName: String, content: ByteArray) {
        val entry = ZipEntry(fileName)
        zipOut.putNextEntry(entry)
        zipOut.write(content)
        zipOut.closeEntry()
    }
}
