package org.pangwali.preservation.ui.screens.recording

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptRecordingScreen(
    onNavigateBack: () -> Unit,
    onNavigateToRecording: (String, String) -> Unit,
    viewModel: PromptRecordingViewModel
) {
    val currentIndex by viewModel.currentIndex.collectAsState()
    val prompts by viewModel.prompts.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Elicitation Prompts") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (prompts.isNotEmpty()) {
            val currentPrompt = prompts[currentIndex]
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                var totalDragAmount by remember { mutableFloatStateOf(0f) }

                // Main Cue Card (Swipeable left/right)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .pointerInput(currentIndex) {
                            detectHorizontalDragGestures(
                                onDragStart = { totalDragAmount = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    totalDragAmount += dragAmount
                                },
                                onDragEnd = {
                                    if (totalDragAmount < -40f) {
                                        viewModel.nextPrompt()
                                    } else if (totalDragAmount > 40f) {
                                        viewModel.previousPrompt()
                                    }
                                }
                            )
                        }
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${currentPrompt.sourceLanguage}: ${currentPrompt.category.uppercase()}", style = MaterialTheme.typography.labelSmall)
                        Text(currentPrompt.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        HorizontalDivider()
                        Text("Concept: " + (currentPrompt.expectedSachConcept ?: "N/A"), style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { viewModel.previousPrompt() }, enabled = currentIndex > 0) {
                        Text("← Previous")
                    }
                    Text("${currentIndex + 1} / ${prompts.size}")
                    TextButton(onClick = { viewModel.nextPrompt() }, enabled = currentIndex < prompts.size - 1) {
                        Text("Next →")
                    }
                }
                
                // Record Button
                Button(
                    onClick = { onNavigateToRecording(currentPrompt.uuid, currentPrompt.text) },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RECORD RESPONSE")
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}
