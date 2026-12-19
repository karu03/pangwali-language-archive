package org.pangwali.preservation.ui.screens.recording

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import org.pangwali.preservation.data.db.DatasetCategory
import org.pangwali.preservation.data.db.Dialect
import org.pangwali.preservation.data.db.RecordingType
import org.pangwali.preservation.ui.components.WaveformVisualizer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RawRecordingScreen(
    onNavigateBack: () -> Unit,
    viewModel: RawRecordingViewModel,
    contextViewModel: RecordingContextViewModel
) {
    val context = LocalContext.current
    val isRecording by viewModel.isRecording.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()
    val timerMs by viewModel.timerMs.collectAsState()
    val amplitude by viewModel.amplitude.collectAsState()
    val bitsPerSample by viewModel.bitsPerSample.collectAsState()
    val reviewRecording by viewModel.reviewRecording.collectAsState()
    val isStarting by viewModel.isStarting.collectAsState()
    val isFinalizing by viewModel.isFinalizing.collectAsState()
    val recordingError by viewModel.recordingError.collectAsState()
    
    val activePromptId by contextViewModel.activePromptId.collectAsState()
    val activePromptTitle by contextViewModel.activePromptTitle.collectAsState()
    val activeCollectionId by contextViewModel.activeCollectionId.collectAsState()
    val activeCardId by contextViewModel.activeCardId.collectAsState()
    val activeCategory by contextViewModel.activeCategory.collectAsState()
    val activeRecordingType by contextViewModel.activeRecordingType.collectAsState()
    val activeDialect by contextViewModel.activeDialect.collectAsState()
    val activeProfile by contextViewModel.activeProfile.collectAsState()
    
    val speakers by viewModel.speakers.collectAsState()
    val selectedSpeakerUuid by viewModel.selectedSpeakerUuid.collectAsState()

    var showSpeakerMenu by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }
    var showDialectMenu by remember { mutableStateOf(false) }
    
    LaunchedEffect(speakers) {
        if (selectedSpeakerUuid == null && speakers.isNotEmpty()) {
            val targetSpeaker = speakers.maxByOrNull { it.createdAt } ?: speakers.first()
            viewModel.selectSpeaker(targetSpeaker.uuid, contextViewModel)
        }
    }

    DisposableEffect(Unit) {
        viewModel.bindService(context)
        onDispose {
            viewModel.unbindService(context)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            selectedSpeakerUuid?.let { 
                viewModel.startRecording(
                    speakerUuid = it, 
                    recordingType = activeRecordingType, 
                    category = activeCategory, 
                    title = activePromptTitle, 
                    promptUuid = activePromptId, 
                    dialect = activeDialect
                ) 
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Field Recorder", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack() }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // SPEAKER PICKER
            Surface(
                onClick = { if (!isRecording) showSpeakerMenu = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    val selectedSpeaker = speakers.find { it.uuid == selectedSpeakerUuid }
                    Text(
                        text = selectedSpeaker?.speakerCode ?: "Select Speaker",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (!isRecording) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }
            }
            
            DropdownMenu(expanded = showSpeakerMenu, onDismissRequest = { showSpeakerMenu = false }) {
                if (speakers.isEmpty()) {
                    DropdownMenuItem(text = { Text("No speakers found") }, onClick = { showSpeakerMenu = false })
                }
                speakers.forEach { speaker ->
                    DropdownMenuItem(
                        text = { Text("${speaker.speakerCode} (${speaker.village})") },
                        onClick = {
                            viewModel.selectSpeaker(speaker.uuid, contextViewModel)
                            showSpeakerMenu = false
                        }
                    )
                }
            }

            // DIALECT SELECTOR
            Text(
                text = "RECORDING DIALECT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Surface(
                onClick = { if (!isRecording) showDialectMenu = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    Text(
                        text = activeDialect.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (!isRecording) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }
            }
            
            DropdownMenu(expanded = showDialectMenu, onDismissRequest = { showDialectMenu = false }) {
                Dialect.entries.forEach { dialect ->
                    DropdownMenuItem(
                        text = { Text(dialect.name) },
                        onClick = {
                            contextViewModel.setDialect(dialect)
                            showDialectMenu = false
                        }
                    )
                }
            }

            // PROFILE SELECTOR
            Text(
                text = "RECORDING PROFILE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Surface(
                onClick = { if (!isRecording) showProfileMenu = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    val profileLabel = when(activeProfile) {
                        RecordingProfile.RAW -> "RAW"
                        RecordingProfile.PROMPT -> "PROMPT"
                        RecordingProfile.TRANSCRIBED -> "TRANSCRIBED"
                    }
                    
                    Text(
                        text = profileLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (!isRecording) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }
            }
            
            DropdownMenu(expanded = showProfileMenu, onDismissRequest = { showProfileMenu = false }) {
                RecordingProfile.entries.forEach { profile ->
                    val label = when(profile) {
                        RecordingProfile.RAW -> "RAW"
                        RecordingProfile.PROMPT -> "PROMPT"
                        RecordingProfile.TRANSCRIBED -> "TRANSCRIBED"
                    }
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            contextViewModel.setProfile(profile)
                            showProfileMenu = false
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // TECHNICAL INFO
            val bitLabel = if (bitsPerSample > 0) "$bitsPerSample-bit" else "Detecting..."
            Text(
                text = "WAV / 48 kHz / $bitLabel / Mono",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            val minutes = (timerMs / 1000) / 60
            val seconds = (timerMs / 1000) % 60
            val millis = (timerMs % 1000) / 10
            
            Text(
                text = String.format(java.util.Locale.US, "%02d:%02d.%02d", minutes, seconds, millis),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Light
                ),
                color = if (isRecording && !isPaused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
            )

            if (recordingError != null) {
                Text(
                    text = recordingError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else if (isFinalizing) {
                Text(
                    text = "Finishing and saving the WAV file…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // WAVEFORM
            WaveformVisualizer(
                amplitude = if (isPaused) 0.01f else amplitude,
                isRecording = isRecording && !isPaused,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // CONTROLS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // MARK BUTTON
                SmallControl(
                    icon = Icons.Default.Flag,
                    label = "MARK",
                    enabled = isRecording,
                    onClick = { viewModel.addMarker() }
                )

                // MAIN RECORD/STOP BUTTON
                Box(contentAlignment = Alignment.Center) {
                    if (isRecording) {
                        Button(
                            onClick = { viewModel.stopRecording() },
                            modifier = Modifier.size(80.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop", modifier = Modifier.size(32.dp), tint = Color.White)
                        }
                    } else {
                        Button(
                            onClick = {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                
                                if (hasPermission) {
                                    selectedSpeakerUuid?.let { 
                                        viewModel.startRecording(
                                            speakerUuid = it, 
                                            recordingType = activeRecordingType, 
                                            category = activeCategory, 
                                            title = activePromptTitle, 
                                            promptUuid = activePromptId,
                                            collectionId = activeCollectionId,
                                            cardId = activeCardId,
                                            dialect = activeDialect
                                        ) 
                                    }
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.size(80.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            enabled = selectedSpeakerUuid != null && !isStarting && !isFinalizing,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            if (isStarting) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Mic, contentDescription = "Record", modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                }

                // PAUSE BUTTON
                SmallControl(
                    icon = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    label = if (isPaused) "RESUME" else "PAUSE",
                    enabled = isRecording,
                    onClick = { viewModel.togglePause() }
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            if (!isRecording && selectedSpeakerUuid == null) {
                Text(
                    "Please select or add a speaker first",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            
            // CANCEL BUTTON
            if (isRecording) {
                TextButton(
                    onClick = { viewModel.cancelActiveRecording() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CANCEL RECORDING")
                }
            }
        }

        reviewRecording?.let { recording ->
            RecordingReviewScreen(
                recording = recording,
                onSave = { notes -> viewModel.saveReview(notes) },
                onDiscard = { viewModel.discardReview() }
            )
        }
    }
}

@Composable
fun SmallControl(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (enabled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline
        )
    }
}
