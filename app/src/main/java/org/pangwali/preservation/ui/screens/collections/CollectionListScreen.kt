package org.pangwali.preservation.ui.screens.collections

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pangwali.preservation.data.db.CollectionProgressSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionListScreen(
    onNavigateBack: () -> Unit,
    onOpenCollection: (String) -> Unit,
    viewModel: CollectionViewModel
) {
    val context = LocalContext.current
    val collectionsSummary by viewModel.collectionsWithProgress.collectAsState()

    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showRenameDialogForCollection by remember { mutableStateOf<CollectionProgressSummary?>(null) }
    var showDeleteConfirmForCollection by remember { mutableStateOf<CollectionProgressSummary?>(null) }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { pendingImportUri = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fieldwork Collections") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { csvPickerLauncher.launch("text/*") }) {
                        Icon(Icons.Default.Upload, contentDescription = "Import CSV")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { csvPickerLauncher.launch("text/*") }) {
                Icon(Icons.Default.Add, contentDescription = "Import New Collection")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (collectionsSummary.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Collections Imported Yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Import a CSV file to create an independent, named collection for your fieldwork.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { csvPickerLauncher.launch("text/*") }) {
                            Icon(Icons.Default.Upload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("IMPORT CSV")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(collectionsSummary, key = { it.collection.uuid }) { summary ->
                        CollectionCardItem(
                            summary = summary,
                            onOpen = { onOpenCollection(summary.collection.uuid) },
                            onRename = { showRenameDialogForCollection = summary },
                            onDelete = { showDeleteConfirmForCollection = summary }
                        )
                    }
                }
            }
        }

        // Import Name Dialog
        pendingImportUri?.let { uri ->
            ImportCollectionDialog(
                onDismiss = { pendingImportUri = null },
                onConfirm = { customName ->
                    viewModel.importCollection(context, uri, customName)
                    pendingImportUri = null
                }
            )
        }

        // Rename Dialog
        showRenameDialogForCollection?.let { summary ->
            RenameCollectionDialog(
                currentName = summary.collection.name,
                onDismiss = { showRenameDialogForCollection = null },
                onConfirm = { newName ->
                    viewModel.renameCollection(summary.collection.uuid, newName)
                    showRenameDialogForCollection = null
                }
            )
        }

        // Safe Delete Confirmation Dialog
        showDeleteConfirmForCollection?.let { summary ->
            AlertDialog(
                onDismissRequest = { showDeleteConfirmForCollection = null },
                title = { Text("Delete Collection?") },
                text = {
                    Text(
                        "Are you sure you want to delete '${summary.collection.name}'?\n\n" +
                        "This will remove the collection cards and progress data from the local database. " +
                        "Associated audio recordings on your device will NOT be deleted."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteCollection(summary.collection.uuid)
                            showDeleteConfirmForCollection = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("DELETE")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmForCollection = null }) {
                        Text("CANCEL")
                    }
                }
            )
        }
    }
}

@Composable
fun CollectionCardItem(
    summary: CollectionProgressSummary,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.collection.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "File: ${summary.collection.originalFileName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = summary.collection.type.name,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = { summary.progressPercentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${summary.completedCount} / ${summary.totalCards} cards (${String.format(java.util.Locale.US, "%.1f", summary.progressPercentage)}%)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val audioSecs = summary.totalAudioDurationMs / 1000
                val audioStr = "${audioSecs / 60}m ${audioSecs % 60}s"
                Text(
                    text = "${summary.askedCount} Asked • ${summary.notAskedCount} Not Asked • Audio: $audioStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (summary.completedCount > 0) "RESUME FIELDWORK" else "OPEN COLLECTION")
            }
        }
    }
}

@Composable
fun ImportCollectionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Name Your Collection") },
        text = {
            Column {
                Text(
                    text = "Give this CSV dataset a collection name, or leave blank to use the filename.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Collection Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name) }) {
                Text("IMPORT")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL")
            }
        }
    )
}

@Composable
fun RenameCollectionDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Collection") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("New Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank()
            ) {
                Text("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL")
            }
        }
    )
}
