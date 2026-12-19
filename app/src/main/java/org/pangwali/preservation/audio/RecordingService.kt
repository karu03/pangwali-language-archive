package org.pangwali.preservation.audio

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.pangwali.preservation.MainActivity
import org.pangwali.preservation.utils.AudioProcessor
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import kotlin.math.max

object RecordingController {
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _timerMs = MutableStateFlow(0L)
    val timerMs: StateFlow<Long> = _timerMs.asStateFlow()

    private var activeService: RecordingService? = null

    fun attachService(service: RecordingService) {
        activeService = service
        _isRecording.value = service.isRecording.value
        _isPaused.value = service.isPaused.value
        _timerMs.value = service.timerMs.value
    }

    fun detachService(service: RecordingService) {
        if (activeService === service) {
            activeService = null
            _isRecording.value = false
            _isPaused.value = false
            _timerMs.value = 0L
        }
    }

    fun updateState(recording: Boolean, paused: Boolean, timer: Long) {
        _isRecording.value = recording
        _isPaused.value = paused
        _timerMs.value = timer
    }

    fun pause() {
        activeService?.pauseRecording()
    }

    fun resume() {
        activeService?.resumeRecording()
    }

    fun stop() {
        activeService?.stopRecording()
    }
}

class RecordingService : Service() {

    private val binder = RecordingBinder()
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val stateLock = Any()

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    @Volatile private var stopRequested = false

    private val _isRecording = MutableStateFlow(false)
    val isRecording = _isRecording.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused = _isPaused.asStateFlow()

    private val _timerMs = MutableStateFlow(0L)
    val timerMs = _timerMs.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude = _amplitude.asStateFlow()

    private val _bitsPerSample = MutableStateFlow(0)
    val bitsPerSample = _bitsPerSample.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError = _lastError.asStateFlow()

    private val sampleRate = 48_000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private var currentOutputFile: File? = null
    private var startElapsedMs = 0L
    private var pauseStartedAtMs: Long? = null
    private var pausedTotalMs = 0L
    private var pauseEpoch = 0L
    private var stopElapsedMs = 0L

    inner class RecordingBinder : Binder() {
        fun getService(): RecordingService = this@RecordingService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.action?.let { action ->
            when (action) {
                ACTION_PAUSE -> pauseRecording()
                ACTION_RESUME -> resumeRecording()
                ACTION_STOP -> stopRecording()
            }
        }
        return START_NOT_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        RecordingController.attachService(this)
    }

    @SuppressLint("MissingPermission")
    fun startRecording(outputFile: File, preferredDeviceId: Int = -1): Boolean {
        if (_isRecording.value || recordingJob?.isActive == true) return false

        _lastError.value = null
        val setup = createRecorder(preferredDeviceId)
        if (setup == null) {
            _lastError.value = "Android could not start a microphone at 48 kHz. Check microphone permission and the connected input."
            stopSelf()
            return false
        }

        var output: FileOutputStream? = null
        try {
            outputFile.parentFile?.let { parent ->
                if (!parent.exists() && !parent.mkdirs()) {
                    error("Recording storage is not available.")
                }
            }

            startForeground(NOTIFICATION_ID, createNotification())
            val recordingOutput = FileOutputStream(outputFile)
            output = recordingOutput
            AudioProcessor.writeWavHeader(recordingOutput, sampleRate, CHANNEL_COUNT, setup.bitsPerSample)
            setup.recorder.startRecording()
            if (setup.recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                error("Android did not start the microphone input.")
            }

            audioRecord = setup.recorder
            currentOutputFile = outputFile
            synchronized(stateLock) {
                stopRequested = false
                pauseStartedAtMs = null
                pausedTotalMs = 0L
                pauseEpoch = 0L
                stopElapsedMs = 0L
                startElapsedMs = SystemClock.elapsedRealtime()
                _timerMs.value = 0L
                _isPaused.value = false
                _amplitude.value = 0f
                _bitsPerSample.value = setup.bitsPerSample
                _isRecording.value = true
            }

            RecordingController.updateState(true, false, 0L)
            recordingJob = serviceScope.launchRecording(setup, recordingOutput, outputFile)
            return true
        } catch (exception: Exception) {
            runCatching { output?.close() }
            runCatching { setup.recorder.stop() }
            setup.recorder.release()
            audioRecord = null
            outputFile.delete()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            _lastError.value = exception.message?.let { "Recording could not start: $it" }
                ?: "Recording could not start. Check the microphone and available storage."
            return false
        }
    }

    private fun createRecorder(preferredDeviceId: Int = -1): RecorderSetup? {
        val preferredEncodings = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(AudioFormat.ENCODING_PCM_24BIT_PACKED to 24)
            }
            add(AudioFormat.ENCODING_PCM_16BIT to 16)
        }

        for ((encoding, bits) in preferredEncodings) {
            val minBuffer = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
            if (minBuffer <= 0) continue

            val bytesPerFrame = bits / 8
            val suggestedSize = max(minBuffer * 2, sampleRate * bytesPerFrame / 10)
            val alignedSize = ((suggestedSize + bytesPerFrame - 1) / bytesPerFrame) * bytesPerFrame
            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    channelConfig,
                    encoding,
                    alignedSize
                )
            } catch (_: IllegalArgumentException) {
                continue
            } catch (_: SecurityException) {
                return null
            }

            if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                if (preferredDeviceId != -1) {
                    val audioManager = getSystemService(android.media.AudioManager::class.java)
                    val devices = audioManager?.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS)
                    val targetDevice = devices?.find { it.id == preferredDeviceId }
                    if (targetDevice != null) {
                        recorder.setPreferredDevice(targetDevice)
                    }
                }
                return RecorderSetup(recorder, bits, alignedSize)
            }
            recorder.release()
        }
        return null
    }

    private fun CoroutineScope.launchRecording(
        setup: RecorderSetup,
        output: FileOutputStream,
        outputFile: File
    ): Job = launch {
        val buffer = ByteArray(setup.bufferSize)
        var totalBytesWritten = 0L
        try {
            output.use { stream ->
                while (_isRecording.value && !stopRequested) {
                    val epochBeforeRead = synchronized(stateLock) { pauseEpoch }
                    val bytesRead = setup.recorder.read(
                        buffer,
                        0,
                        buffer.size,
                        AudioRecord.READ_NON_BLOCKING
                    )

                    if (bytesRead < 0) {
                        if (!stopRequested) {
                            _lastError.value = "The microphone stopped unexpectedly. The audio saved so far was kept as an incomplete take."
                        }
                        break
                    }
                    if (bytesRead == 0) {
                        updateTimer()
                        delay(8)
                        continue
                    }

                    val bytesPerFrame = setup.bitsPerSample / 8
                    val alignedBytes = bytesRead - bytesRead % bytesPerFrame
                    if (alignedBytes == 0) continue

                    val wroteAudio = synchronized(stateLock) {
                        if (_isPaused.value || pauseEpoch != epochBeforeRead || stopRequested) {
                            false
                        } else {
                            stream.write(buffer, 0, alignedBytes)
                            totalBytesWritten += alignedBytes
                            true
                        }
                    }

                    if (wroteAudio) {
                        val rms = if (setup.bitsPerSample == 24) {
                            AudioProcessor.calculateRms24Bit(buffer, alignedBytes)
                        } else {
                            val samples = ShortArray(alignedBytes / 2)
                            java.nio.ByteBuffer.wrap(buffer, 0, alignedBytes)
                                .order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                .asShortBuffer()
                                .get(samples)
                            AudioProcessor.calculateRms(samples)
                        }
                        val peak = if (setup.bitsPerSample == 24) 8_388_607.0 else 32_767.0
                        _amplitude.value = (rms / peak).toFloat().coerceIn(0f, 1f)
                    }
                    updateTimer()
                }
            }
        } catch (exception: IOException) {
            _lastError.value = "Storage could not keep up or ran out of space. The audio saved so far was kept as an incomplete take."
            android.util.Log.e(TAG, "Could not write recording audio", exception)
        } catch (exception: Exception) {
            _lastError.value = "Recording ended unexpectedly. The audio saved so far was kept as an incomplete take."
            android.util.Log.e(TAG, "Recording failed", exception)
        } finally {
            updateTimer()
            runCatching { AudioProcessor.updateWavHeader(outputFile) }
                .onFailure { android.util.Log.e(TAG, "Could not finalize WAV header", it) }
            runCatching { setup.recorder.stop() }
            setup.recorder.release()
            if (audioRecord === setup.recorder) audioRecord = null
            synchronized(stateLock) {
                _isPaused.value = false
                _isRecording.value = false
                _bitsPerSample.value = 0
                _amplitude.value = 0f
            }
            RecordingController.updateState(false, false, 0L)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            android.util.Log.d(TAG, "Recording finished. Bits: ${setup.bitsPerSample}, bytes: $totalBytesWritten")
        }
    }

    fun pauseRecording() {
        synchronized(stateLock) {
            if (!_isRecording.value || _isPaused.value) return
            pauseStartedAtMs = SystemClock.elapsedRealtime()
            pauseEpoch++
            _isPaused.value = true
            updateTimerLocked(SystemClock.elapsedRealtime())
        }
        updateNotification()
        RecordingController.updateState(_isRecording.value, _isPaused.value, _timerMs.value)
    }

    fun resumeRecording() {
        synchronized(stateLock) {
            if (!_isRecording.value || !_isPaused.value) return
            val now = SystemClock.elapsedRealtime()
            pauseStartedAtMs?.let { pausedTotalMs += now - it }
            pauseStartedAtMs = null
            _isPaused.value = false
            updateTimerLocked(now)
        }
        updateNotification()
        RecordingController.updateState(_isRecording.value, _isPaused.value, _timerMs.value)
    }

    fun stopRecording() {
        synchronized(stateLock) {
            if (!_isRecording.value) return
            stopElapsedMs = SystemClock.elapsedRealtime()
            updateTimerLocked(stopElapsedMs)
            stopRequested = true
        }
        RecordingController.updateState(false, _isPaused.value, _timerMs.value)
    }

    suspend fun awaitRecordingFinished() {
        recordingJob?.join()
    }

    private fun updateTimer() {
        synchronized(stateLock) {
            updateTimerLocked(SystemClock.elapsedRealtime())
        }
        updateNotification()
        RecordingController.updateState(_isRecording.value, _isPaused.value, _timerMs.value)
    }

    private fun updateTimerLocked(now: Long) {
        if (startElapsedMs == 0L) return
        val effectiveNow = if (stopElapsedMs > 0L) stopElapsedMs else now
        val currentPause = pauseStartedAtMs?.let { effectiveNow - it } ?: 0L
        _timerMs.value = (effectiveNow - startElapsedMs - pausedTotalMs - currentPause).coerceAtLeast(0L)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Field Recorder",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateNotification() {
        if (!_isRecording.value) return
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification())
    }

    private fun createNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, RecordingService::class.java).apply { action = ACTION_PAUSE }
        val pausePendingIntent = PendingIntent.getService(
            this, 1, pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resumeIntent = Intent(this, RecordingService::class.java).apply { action = ACTION_RESUME }
        val resumePendingIntent = PendingIntent.getService(
            this, 2, resumeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, RecordingService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = PendingIntent.getService(
            this, 3, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val seconds = (_timerMs.value / 1000) % 60
        val minutes = (_timerMs.value / (1000 * 60)) % 60
        val hours = _timerMs.value / (1000 * 60 * 60)
        val timeStr = if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }

        val title = if (_isPaused.value) "Recording Paused ($timeStr)" else "BhasaSetu v3 Recording ($timeStr)"
        val text = if (_isPaused.value) "Tap Resume to continue recording" else "Background recording active. You can switch screens or apps."

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)

        if (_isPaused.value) {
            builder.addAction(android.R.drawable.ic_media_play, "Resume", resumePendingIntent)
        } else {
            builder.addAction(android.R.drawable.ic_media_pause, "Pause", pausePendingIntent)
        }
        builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPendingIntent)

        return builder.build()
    }

    override fun onDestroy() {
        stopRequested = true
        runCatching { audioRecord?.stop() }
        recordingJob?.cancel()
        serviceScope.cancel()
        audioRecord?.release()
        audioRecord = null
        RecordingController.detachService(this)
        super.onDestroy()
    }

    private data class RecorderSetup(
        val recorder: AudioRecord,
        val bitsPerSample: Int,
        val bufferSize: Int
    )

    companion object {
        private const val TAG = "RecordingService"
        private const val CHANNEL_COUNT = 1
        private const val CHANNEL_ID = "recording_channel"
        private const val NOTIFICATION_ID = 1

        const val ACTION_PAUSE = "org.pangwali.preservation.ACTION_PAUSE"
        const val ACTION_RESUME = "org.pangwali.preservation.ACTION_RESUME"
        const val ACTION_STOP = "org.pangwali.preservation.ACTION_STOP"
    }
}
