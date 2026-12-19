package org.pangwali.preservation.ui.screens.collections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pangwali.preservation.data.db.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardFieldworkScreen(
    onNavigateBack: () -> Unit,
    onNavigateToRecord: (collectionId: String?, cardId: String, text: String, category: DatasetCategory) -> Unit,
    viewModel: CardFieldworkViewModel
) {
    val collectionSummary by viewModel.collectionSummary.collectAsState()
    val cards by viewModel.cards.collectAsState()
    val progressMap by viewModel.progressMap.collectAsState()
    val currentIndex by viewModel.currentIndex.collectAsState()
    val speakers by viewModel.speakers.collectAsState()
    val selectedSpeakerUuid by viewModel.selectedSpeakerUuid.collectAsState()
    val isAutoMode by viewModel.isAutoMode.collectAsState()

    var expandedSpeakerDropdown by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }

    val currentCard = cards.getOrNull(currentIndex)
    val currentProgress = currentCard?.let { progressMap[it.uuid] }
    val currentDecision = currentProgress?.decision ?: CardDecision.PENDING
    val isAudioRecorded = currentCard?.let { collectionSummary?.recordedCardIds?.contains(it.uuid) } == true

    val selectedSpeaker = speakers.find { it.uuid == selectedSpeakerUuid }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = collectionSummary?.collection?.name ?: "Card Fieldwork",
                            maxLines = 1
                        )
                        Text(
                            text = "Collection-Level Progress",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = if (isAutoMode) "Auto Mode" else "Manual Mode",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(
                            checked = isAutoMode,
                            onCheckedChange = { viewModel.toggleAutoMode(it) }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (cards.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (currentCard != null) {
                // Header Stats & Speaker Selector
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showJumpDialog = true }
                        ) {
                            Text(
                                text = "CARD ${currentIndex + 1} OF ${cards.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Jump to card number",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isAudioRecorded) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "AUDIO",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            val (badgeText, badgeBg, badgeFg) = when (currentDecision) {
                                CardDecision.ASKED -> Triple("ASKED", Color(0xFF2E7D32), Color.White)
                                CardDecision.NOT_ASKED -> Triple("NOT ASKED", Color(0xFFE65100), Color.White)
                                CardDecision.PENDING -> Triple("PENDING", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = badgeBg
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = badgeFg
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Progress Bar
                    collectionSummary?.let { summary ->
                        LinearProgressIndicator(
                            progress = { summary.progressPercentage / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val totalSecs = summary.totalAudioDurationMs / 1000
                        val audioTimeStr = "${totalSecs / 60}m ${totalSecs % 60}s"
                        Text(
                            text = "${summary.askedCount} Asked • ${summary.notAskedCount} Not Asked • ${summary.pendingCount} Pending (${String.format(Locale.US, "%.1f", summary.progressPercentage)}%) • Audio: $audioTimeStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Speaker Dropdown Selector
                    ExposedDropdownMenuBox(
                        expanded = expandedSpeakerDropdown,
                        onExpandedChange = { expandedSpeakerDropdown = !expandedSpeakerDropdown }
                    ) {
                        OutlinedTextField(
                            value = selectedSpeaker?.name ?: selectedSpeaker?.speakerCode ?: "Select Speaker for Audio",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Active Speaker (Metadata)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSpeakerDropdown) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth(),
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedSpeakerDropdown,
                            onDismissRequest = { expandedSpeakerDropdown = false }
                        ) {
                            speakers.forEach { speaker ->
                                DropdownMenuItem(
                                    text = { Text("${speaker.name ?: "Speaker"} (${speaker.speakerCode})") },
                                    onClick = {
                                        viewModel.selectSpeaker(speaker.uuid)
                                        expandedSpeakerDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                var totalDragAmount by remember { mutableFloatStateOf(0f) }

                // Card Main Content Area (Swipeable horizontally to change cards)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(currentIndex) {
                            detectHorizontalDragGestures(
                                onDragStart = { totalDragAmount = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    totalDragAmount += dragAmount
                                },
                                onDragEnd = {
                                    if (totalDragAmount < -40f) {
                                        viewModel.nextCard()
                                    } else if (totalDragAmount > 40f) {
                                        viewModel.previousCard()
                                    }
                                }
                            )
                        },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        when (currentCard.cardType) {
                            CollectionType.PROMPT -> {
                                Column {
                                    Text(
                                        text = "Prompt Text (Hindi)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = currentCard.hindi ?: "—",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        currentCard.category?.let { CardMetadataChip(label = "Cat: $it") }
                                        currentCard.subtype?.let { CardMetadataChip(label = "Sub: $it") }
                                        currentCard.topic?.let { CardMetadataChip(label = "Topic: $it") }
                                    }
                                }
                            }
                            CollectionType.WORDLIST -> {
                                Column {
                                    Text(
                                        text = "Hindi Concept / Word",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = currentCard.hindi ?: "—",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    currentCard.concept?.let {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(text = "Target Concept:", style = MaterialTheme.typography.labelMedium)
                                        Text(text = it, style = MaterialTheme.typography.bodyLarge)
                                    }
                                    currentCard.example?.let {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(text = "Example:", style = MaterialTheme.typography.labelMedium)
                                        Text(text = it, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    currentCard.category?.let {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        CardMetadataChip(label = "Category: $it")
                                    }
                                }
                            }
                            CollectionType.LEXICON -> {
                                Column {
                                    Text(
                                        text = "Pangwali Word",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = currentCard.pangwali ?: currentCard.hindi ?: "—",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    currentCard.ipa?.let {
                                        Text(text = "[$it]", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    currentCard.gloss?.let {
                                        Text(text = "Hindi Gloss: $it", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    }
                                    currentCard.english?.let {
                                        Text(text = "English: $it", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    currentCard.example?.let {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(text = "Example: $it", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    currentCard.dialectNotes?.let {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(text = "Dialect Notes: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        currentCard.partOfSpeech?.let { CardMetadataChip(label = "POS: $it") }
                                        currentCard.category?.let { CardMetadataChip(label = "Cat: $it") }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons Row (Asked / Not Asked / Record Audio)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.markAsked(currentCard.uuid) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentDecision == CardDecision.ASKED) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (currentDecision == CardDecision.ASKED) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ASKED")
                    }

                    Button(
                        onClick = { viewModel.markNotAsked(currentCard.uuid) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentDecision == CardDecision.NOT_ASKED) Color(0xFFE65100) else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (currentDecision == CardDecision.NOT_ASKED) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("NOT ASKED")
                    }

                    IconButton(
                        onClick = {
                            val cardText = currentCard.hindi ?: currentCard.pangwali ?: "Card Item"
                            onNavigateToRecord(collectionSummary?.collection?.uuid, currentCard.uuid, cardText, DatasetCategory.OTHER)
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isAudioRecorded) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Record Audio", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Footer Navigation (Previous / Next)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.previousCard() },
                        enabled = currentIndex > 0
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                    }

                    Text(
                        text = "Card ${currentIndex + 1} of ${cards.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { showJumpDialog = true }
                    )

                    IconButton(
                        onClick = { viewModel.nextCard() },
                        enabled = currentIndex < cards.size - 1
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                    }
                }
            }
        }

        if (showJumpDialog) {
            JumpToCardDialog(
                totalCards = cards.size,
                currentCardIndex = currentIndex,
                onDismiss = { showJumpDialog = false },
                onConfirm = { cardNum ->
                    viewModel.jumpToCard(cardNum - 1)
                    showJumpDialog = false
                }
            )
        }
    }
}

@Composable
fun CardMetadataChip(label: String) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun JumpToCardDialog(
    totalCards: Int,
    currentCardIndex: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var inputNumber by remember { mutableStateOf((currentCardIndex + 1).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Jump to Card Number") },
        text = {
            Column {
                Text(
                    text = "Enter a card number between 1 and $totalCards:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = inputNumber,
                    onValueChange = { inputNumber = it.filter { c -> c.isDigit() } },
                    label = { Text("Card Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val num = inputNumber.toIntOrNull()
                    if (num != null && num in 1..totalCards) {
                        onConfirm(num)
                    }
                },
                enabled = inputNumber.toIntOrNull()?.let { it in 1..totalCards } == true
            ) {
                Text("JUMP")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL")
            }
        }
    )
}
