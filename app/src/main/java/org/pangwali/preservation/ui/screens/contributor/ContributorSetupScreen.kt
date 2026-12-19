package org.pangwali.preservation.ui.screens.contributor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributorSetupScreen(
    onSetupComplete: () -> Unit,
    viewModel: ContributorViewModel
) {
    var name by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var includePersonalDetails by remember { mutableStateOf(false) }

    val contributor by viewModel.contributor.collectAsState()

    LaunchedEffect(contributor) {
        if (contributor != null) {
            onSetupComplete()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Fieldwork Profile") }) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(24.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Create a local fieldwork profile. Personal details are optional.", style = MaterialTheme.typography.bodyMedium)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = includePersonalDetails,
                    onCheckedChange = { checked ->
                        includePersonalDetails = checked
                        if (!checked) {
                            name = ""
                            village = ""
                        }
                    }
                )
                Text("Include my name and village in research exports")
            }

            if (includePersonalDetails) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your Name") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text("Your Village") },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text("An anonymous profile code will be created. You can proceed without entering personal information.", style = MaterialTheme.typography.bodySmall)
            }

            OutlinedTextField(
                value = role,
                onValueChange = { role = it },
                label = { Text("Role (Optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    viewModel.createProfile(
                        name = if (includePersonalDetails) name.trim() else "Anonymous fieldworker",
                        village = if (includePersonalDetails) village.trim() else "Not recorded",
                        role = role.trim().takeIf { it.isNotEmpty() }
                    )
                },
                enabled = !includePersonalDetails || (name.isNotBlank() && village.isNotBlank()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue")
            }
        }
    }
}
