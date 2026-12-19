package org.pangwali.preservation.ui.screens.recording

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.pangwali.preservation.audio.RecordingService
import org.pangwali.preservation.data.ContributorManager
import org.pangwali.preservation.data.db.*
import org.pangwali.preservation.data.repository.*
import org.pangwali.preservation.data.settings.SettingsRepository
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class RawRecordingViewModel(
    private val recordingRepository: RecordingRepository,
    private val speakerRepository: SpeakerRepository,
    private val sessionRepository: SessionRepository,
    private val markerRepository: MarkerRepository,
    private val contributorManager: ContributorManager,
    private val settingsRepository: SettingsRepository,
    private val cacheDir: File
) : ViewModel() {

    private var recordingService: RecordingService? = null
    private var applicationContext: Context? = null
    private var serviceRecordingWatcher: Job? = null
    private val _isBound = MutableStateFlow(false)

    private val _isStarting = MutableStateFlow(false)
    val isStarting = _isStarting.asStateFlow()
    private val _isFinalizing = MutableStateFlow(false)
    val isFinalizing = _isFinalizing.asStateFlow()
    private val _recordingError = MutableStateFlow<String?>(null)
    val recordingError = _recordingError.asStateFlow()

    private fun <T> bindServiceFlow(initial: T, flowSelector: (RecordingService) -> Flow<T>): StateFlow<T> =
        _isBound.flatMapLatest { bound ->
            if (bound && recordingService != null) flowSelector(recordingService!!) else flowOf(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initial)

    val isRecording = bindServiceFlow(false) { it.isRecording }
    val isPaused = bindServiceFlow(false) { it.isPaused }
    val timerMs = bindServiceFlow(0L) { it.timerMs }
    val amplitude = bindServiceFlow(0f) { it.amplitude }
    val bitsPerSample = bindServiceFlow(0) { it.bitsPerSample }

    val speakers: StateFlow<List<SpeakerEntity>> = speakerRepository.allSpeakers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSpeakerUuid = MutableStateFlow<String?>(null)
    val selectedSpeakerUuid = _selectedSpeakerUuid.asStateFlow()

    private val markers = mutableListOf<Marker>()
    private var activeRecordingUuid: String? = null
    private var currentDraft: RecordingEntity? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val connectedService = (service as? RecordingService.RecordingBinder)?.getService() ?: return
            recordingService = connectedService
            _isBound.value = true

            serviceRecordingWatcher?.cancel()
            serviceRecordingWatcher = viewModelScope.launch {
                var wasRecording = connectedService.isRecording.value
                connectedService.isRecording.collect { isNowRecording ->
                    if (wasRecording && !isNowRecording) {
                        connectedService.awaitRecordingFinished()
                        finishActiveRecording(
                            durationMs = connectedService.timerMs.value,
                            recordingError = connectedService.lastError.value
                        )
                    }
                    wasRecording = isNowRecording
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            serviceRecordingWatcher?.cancel()
            serviceRecordingWatcher = null
            _isBound.value = false
            recordingService = null
        }
    }

    fun bindService(context: Context) {
        applicationContext = context.applicationContext
        val intent = Intent(context, RecordingService::class.java)
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun unbindService(context: Context) {
        if (_isBound.value) {
            context.unbindService(serviceConnection)
            _isBound.value = false
        }
    }

    fun selectSpeaker(uuid: String, contextViewModel: RecordingContextViewModel? = null) {
        _selectedSpeakerUuid.value = uuid
        settingsRepository.setLastSelectedSpeakerUuid(uuid)
        if (contextViewModel != null) {
            viewModelScope.launch {
                val speaker = speakerRepository.getSpeakerByUuid(uuid)
                speaker?.nativeName?.let { name ->
                    runCatching { Dialect.valueOf(name.uppercase(Locale.ROOT)) }
                        .getOrNull()
                        ?.let(contextViewModel::setDialect)
                }
            }
        }
    }

    fun startRecording(
        speakerUuid: String,
        recordingType: RecordingType = RecordingType.RAW,
        category: DatasetCategory = DatasetCategory.OTHER,
        title: String? = null,
        promptUuid: String? = null,
        collectionId: String? = null,
        cardId: String? = null,
        dialect: Dialect = Dialect.OTHER,
        dialectSource: DialectSource = DialectSource.FIELDWORKER_REPORTED
    ) {
        if (_isStarting.value || _isFinalizing.value || activeRecordingUuid != null) return
        _recordingError.value = null
        _isStarting.value = true

        viewModelScope.launch {
            var createdSessionUuid: String? = null
            var createdRecordingUuid: String? = null
            var createdFile: File? = null
            try {
                val service = recordingService ?: error("The recorder is still connecting. Try again in a moment.")
                val speaker = speakerRepository.getSpeakerByUuid(speakerUuid)
                    ?: error("Choose a speaker before recording.")
                contributorManager.resolveContributor()
                val contributor = contributorManager.currentContributor.value
                    ?: error("Create a fieldworker profile before recording.")

                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
                val uniqueSuffix = UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)
                val sessionUuid = UUID.randomUUID().toString()
                val recordingUuid = UUID.randomUUID().toString()
                val recordingCode = "REC-$timestamp-$uniqueSuffix"
                val session = SessionEntity(
                    uuid = sessionUuid,
                    sessionCode = "SES-$timestamp-$uniqueSuffix",
                    contributorUuid = contributor.uuid,
                    name = "Field session $timestamp",
                    location = null
                )
                sessionRepository.insertSession(session)
                createdSessionUuid = sessionUuid

                val subfolder = when (recordingType) {
                    RecordingType.RAW -> "RAW"
                    RecordingType.PROMPT -> "PROMPT"
                    RecordingType.TRANSCRIBED -> "TRANSCRIBED"
                }
                val storageDir = File(cacheDir, subfolder)
                if (!storageDir.exists() && !storageDir.mkdirs()) {
                    error("The app could not create the private audio folder. Check available storage.")
                }

                val outputFile = File(storageDir, "${speaker.speakerCode}_${timestamp}_$uniqueSuffix.wav")
                createdFile = outputFile
                val finalTitle = title ?: "Take $timestamp"
                val subtype = when (recordingType) {
                    RecordingType.RAW -> "FREE_SPEECH"
                    RecordingType.PROMPT -> "PROMPT_RESPONSE"
                    RecordingType.TRANSCRIBED -> "RECORDED_TRANSCRIPTION"
                }
                val draft = RecordingEntity(
                    uuid = recordingUuid,
                    recordingCode = recordingCode,
                    sessionUuid = sessionUuid,
                    speakerUuid = speakerUuid,
                    promptUuid = promptUuid,
                    collectionId = collectionId,
                    cardId = cardId,
                    recordingType = recordingType,
                    subtype = subtype,
                    category = category,
                    status = RecordingStatus.INCOMPLETE,
                    title = finalTitle,
                    durationMs = 0,
                    audioPath = outputFile.absolutePath,
                    verified = false,
                    dialect = dialect,
                    dialectSource = dialectSource,
                    varietyUuid = null
                )
                recordingRepository.insertRecording(draft)
                createdRecordingUuid = recordingUuid

                activeRecordingUuid = recordingUuid
                currentDraft = draft
                markers.clear()

                val appContext = applicationContext ?: error("The recorder is not connected to the app.")
                ContextCompat.startForegroundService(
                    appContext,
                    Intent(appContext, RecordingService::class.java)
                )
                if (!service.startRecording(outputFile, settingsRepository.preferredMicrophoneId.value)) {
                    error(service.lastError.value ?: "Android could not start the microphone.")
                }
            } catch (exception: Exception) {
                createdRecordingUuid?.let { recordingRepository.deleteRecordingByUuid(it) }
                createdSessionUuid?.let { sessionRepository.deleteSessionByUuid(it) }
                createdFile?.let { it.delete() }
                clearActiveRecording()
                _recordingError.value = exception.message ?: "The recording could not be started."
            } finally {
                _isStarting.value = false
            }
        }
    }

    fun stopRecording() {
        recordingService?.stopRecording()
    }

    private suspend fun finishActiveRecording(durationMs: Long, recordingError: String?) {
        val draft = currentDraft ?: return
        if (_isFinalizing.value) return
        _isFinalizing.value = true

        try {
            if (durationMs < MINIMUM_SAVED_DURATION_MS) {
                discardRecordingInternal(draft)
                sessionRepository.deleteSessionByUuid(draft.sessionUuid)
                _recordingError.value = recordingError ?: "The take was too short to keep. Record for at least one second."
                return
            }

            val savedRecording = draft.copy(
                durationMs = durationMs,
                status = if (recordingError == null) RecordingStatus.SAVED else RecordingStatus.INCOMPLETE
            )
            recordingRepository.insertRecording(savedRecording)
            markers.forEach { marker ->
                markerRepository.insertMarker(
                    MarkerEntity(
                        recordingUuid = draft.uuid,
                        startMs = marker.timestampMs,
                        label = marker.label
                    )
                )
            }

            if (recordingError != null) {
                _recordingError.value = recordingError
            } else if (!settingsRepository.isAutoSaveEnabled.value) {
                _reviewRecording.value = savedRecording
            }
        } catch (exception: Exception) {
            _recordingError.value = "The take ended, but its details could not be saved. The audio file was left on the device."
        } finally {
            clearActiveRecording()
            _isFinalizing.value = false
        }
    }

    private val _reviewRecording = MutableStateFlow<RecordingEntity?>(null)
    val reviewRecording = _reviewRecording.asStateFlow()

    private suspend fun discardRecordingInternal(recording: RecordingEntity) {
        recordingRepository.deleteRecording(recording)
        recording.audioPath?.let { File(it).delete() }
    }

    fun cancelActiveRecording() {
        if (_isFinalizing.value) return
        val recording = currentDraft
        val service = recordingService
        _isFinalizing.value = true
        clearActiveRecording()
        service?.stopRecording()

        viewModelScope.launch {
            try {
                service?.awaitRecordingFinished()
                if (recording != null) discardRecordingInternal(recording)
                recording?.sessionUuid?.let { sessionRepository.deleteSessionByUuid(it) }
            } finally {
                _isFinalizing.value = false
            }
        }
    }

    fun saveReview(notes: String? = null) {
        viewModelScope.launch {
            _reviewRecording.value?.let { recording ->
                val updated = recording.copy(notes = notes, status = RecordingStatus.SAVED)
                recordingRepository.insertRecording(updated)
                _reviewRecording.value = null
            }
        }
    }

    fun discardReview() {
        _reviewRecording.value?.let { recording ->
            viewModelScope.launch {
                recordingRepository.deleteRecording(recording)
                recording.audioPath?.let { File(it).delete() }
                sessionRepository.deleteSessionByUuid(recording.sessionUuid)
            }
            _reviewRecording.value = null
        }
    }

    fun togglePause() {
        val service = recordingService ?: return
        if (isPaused.value) service.resumeRecording() else service.pauseRecording()
    }

    fun addMarker(label: String = "Marker") {
        if (isRecording.value) markers.add(Marker(timerMs.value, label))
    }

    private fun clearActiveRecording() {
        activeRecordingUuid = null
        currentDraft = null
        markers.clear()
    }

    companion object {
        private const val MINIMUM_SAVED_DURATION_MS = 1_000L
    }
}
