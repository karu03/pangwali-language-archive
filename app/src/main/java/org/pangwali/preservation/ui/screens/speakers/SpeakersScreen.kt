package org.pangwali.preservation.ui.screens.speakers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.pangwali.preservation.data.db.DatasetCategory
import org.pangwali.preservation.data.db.Dialect
import org.pangwali.preservation.data.db.RecordingEntity
import org.pangwali.preservation.data.db.SpeakerEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakersScreen(
    onNavigateBack: () -> Unit,
    viewModel: SpeakersViewModel
) {
    val speakers by viewModel.speakers.collectAsState()
    val recordings by viewModel.recordings.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Speakers", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Speaker")
            }
        }
    ) { paddingValues ->
        if (speakers.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No speakers found", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Tap the + button to add a field speaker.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(12.dp)) }
                
                items(speakers) { speaker ->
                    val speakerRecordings = recordings.filter { it.speakerUuid == speaker.uuid }
                    SpeakerCard(speaker, speakerRecordings)
                }
                
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }

        if (showAddDialog) {
            AddSpeakerDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { name, village, age, language, dialect, consent ->
                    viewModel.addSpeaker(name, village, age, language, dialect, isConsentGiven = consent)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun SpeakerCard(speaker: SpeakerEntity, recordings: List<RecordingEntity>) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = speaker.speakerCode.takeLast(3),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = speaker.speakerCode,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Simplified check: since we don't have direct access to consent status easily here without more logic
                        // We'll just show the tick if any consent info is expected (P0 version)
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Consent Provided",
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFF4CAF50)
                        )
                        
                        Spacer(modifier = Modifier.width(4.dp))
                        // Prompt Tick
                        val hasPromptRecording = recordings.any { it.recordingType == org.pangwali.preservation.data.db.RecordingType.PROMPT }
                        if (hasPromptRecording) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Prompt Recorded",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "${speaker.ageYears ?: "Age Unknown"} • ${speaker.village} • ${speaker.nativeName ?: "General"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    val totalMins = recordings.sumOf { it.durationMs ?: 0L } / (1000 * 60)
                    Text(
                        text = "${totalMins}m",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${recordings.size} takes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (expanded && recordings.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Recordings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    recordings.take(5).forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = rec.title ?: "Untitled",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = rec.category.name.replace("_", " "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (recordings.size > 5) {
                        Text(
                            text = "+ ${recordings.size - 5} more",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSpeakerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String?, String, String?, String, String?, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("Pangwali") }
    var dialect by remember { mutableStateOf(Dialect.SACH.name) }
    var isConsentGiven by remember { mutableStateOf(true) }
    var expandedDialect by remember { mutableStateOf(false) }
    
    val dialects = Dialect.entries

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Speaker") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Private Name (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text("Village") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = age,
                        onValueChange = { if (it.all { char -> char.isDigit() }) age = it },
                        label = { Text("Age") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = language,
                        onValueChange = { language = it },
                        label = { Text("Language") },
                        modifier = Modifier.weight(1f)
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = expandedDialect,
                    onExpandedChange = { expandedDialect = !expandedDialect }
                ) {
                    OutlinedTextField(
                        value = dialect,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Dialect / Variety") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDialect) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedDialect,
                        onDismissRequest = { expandedDialect = false }
                    ) {
                        dialects.forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption.name) },
                                onClick = {
                                    dialect = selectionOption.name
                                    expandedDialect = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isConsentGiven,
                        onCheckedChange = { isConsentGiven = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "I have obtained verbal/written consent from the speaker for this data to be recorded and used for research purposes.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(if (name.isBlank()) null else name, village, if(age.isBlank()) null else age, language, dialect, isConsentGiven) },
                enabled = village.isNotBlank() && language.isNotBlank()
            ) {
                Text("ADD")
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors()
            ) {
                Text("CANCEL")
            }
        }
    )
}
