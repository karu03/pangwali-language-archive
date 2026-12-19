package org.pangwali.preservation.ui.screens.settings

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.os.StatFs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.pangwali.preservation.data.settings.SettingsRepository
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    settingsRepository: SettingsRepository
) {
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }
    var inputs by remember(context) { mutableStateOf(connectedInputs(audioManager)) }
    val preferredMicId by settingsRepository.preferredMicrophoneId.collectAsState()

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                inputs = connectedInputs(audioManager)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                inputs = connectedInputs(audioManager)
            }
        }
        audioManager.registerAudioDeviceCallback(callback, null)
        onDispose { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    val recordingDirectory = remember(context) {
        context.getExternalFilesDir("audio/master") ?: File(context.filesDir, "audio/master")
    }
    val usedBytes by produceState(initialValue = 0L, key1 = recordingDirectory) {
        value = withContext(Dispatchers.IO) {
            if (recordingDirectory.exists()) recordingDirectory.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        }
    }
    val freeBytes = remember(recordingDirectory) {
        runCatching { StatFs(recordingDirectory.absolutePath).availableBytes }.getOrDefault(0L)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings & Microphones") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Connected Microphones", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            item {
                Text(
                    "Select a preferred microphone for recording. Tap any connected input below to route audio capture directly to that device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // System Default Option
            item {
                SelectableMicrophoneCard(
                    title = "System Default Microphone",
                    subtitle = "Automatically select active system input",
                    isSelected = preferredMicId == -1,
                    onSelect = { settingsRepository.setPreferredMicrophoneId(-1) }
                )
            }

            if (inputs.isEmpty()) {
                item { InfoCard("No external input reported", "Android has not reported connected external microphone inputs. Built-in system microphone will be used.") }
            } else {
                items(inputs, key = { it.id }) { device ->
                    val isSelected = preferredMicId == device.id
                    val typeName = deviceType(device.type)
                    val prodName = device.productName.toString().ifBlank { "Android Microphone" }
                    val rates = device.sampleRates.takeIf { it.isNotEmpty() }?.joinToString { "${formatRate(it)} kHz" } ?: "Not reported"
                    val channels = device.channelCounts.takeIf { it.isNotEmpty() }?.joinToString { "$it ch" } ?: "Not reported"
                    val encodings = device.encodings.takeIf { it.isNotEmpty() }?.joinToString { encodingName(it) } ?: "Not reported"

                    SelectableMicrophoneCard(
                        title = "$typeName (ID: ${device.id})",
                        subtitle = "Product: $prodName\nRates: $rates • Channels: $channels\nFormats: $encodings",
                        isSelected = isSelected,
                        onSelect = { settingsRepository.setPreferredMicrophoneId(device.id) }
                    )
                }
            }

            item { Text("Storage", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            item {
                InfoCard(
                    "Recording Storage",
                    "Audio files: ${formatBytes(usedBytes)}\nAvailable space: ${formatBytes(freeBytes)}\nFiles are stored locally in app-specific storage."
                )
            }

            item { Text("Privacy & Data Safety", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            item {
                InfoCard(
                    "Offline & Private by Default",
                    "The app does not require internet access or send data to external servers. All recordings and metadata remain strictly on your local device."
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SelectableMicrophoneCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onSelect
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun connectedInputs(manager: AudioManager): List<AudioDeviceInfo> =
    manager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        .filter { it.isSource }
        .sortedWith(compareBy({ it.type }, { it.productName.toString().lowercase(Locale.ROOT) }))

private fun deviceType(type: Int): String = when (type) {
    AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Microphone"
    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Microphone / Interface"
    AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset Mic"
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Headset Mic"
    AudioDeviceInfo.TYPE_BLE_HEADSET -> "Bluetooth LE Headset Mic"
    else -> "Android Audio Input"
}

private fun encodingName(encoding: Int): String = when (encoding) {
    AudioFormat.ENCODING_PCM_16BIT -> "16-bit PCM"
    AudioFormat.ENCODING_PCM_8BIT -> "8-bit PCM"
    AudioFormat.ENCODING_PCM_FLOAT -> "32-bit float PCM"
    AudioFormat.ENCODING_PCM_24BIT_PACKED -> "Packed 24-bit PCM"
    AudioFormat.ENCODING_PCM_32BIT -> "32-bit PCM"
    else -> "Encoding $encoding"
}

private fun formatRate(rate: Int): String =
    String.format(Locale.ROOT, "%.1f", rate / 1000.0).trimEnd('0').trimEnd('.')

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes / 1024.0
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    return String.format(Locale.ROOT, "%.1f %s", value, units[index])
}
