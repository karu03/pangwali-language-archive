package org.pangwali.preservation.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.compose.runtime.LaunchedEffect
import org.pangwali.preservation.ui.PangwaliViewModelFactory
import org.pangwali.preservation.ui.screens.home.HomeScreen
import org.pangwali.preservation.ui.screens.home.HomeViewModel
import org.pangwali.preservation.ui.screens.prompts.PromptsScreen
import org.pangwali.preservation.ui.screens.prompts.PromptsViewModel
import org.pangwali.preservation.ui.screens.lexicon.LexiconViewModel
import org.pangwali.preservation.ui.screens.recording.PromptRecordingScreen
import org.pangwali.preservation.ui.screens.recording.PromptRecordingViewModel
import org.pangwali.preservation.ui.screens.recording.RawRecordingScreen
import org.pangwali.preservation.ui.screens.recording.RawRecordingViewModel
import org.pangwali.preservation.ui.screens.recording.RecordingContextViewModel

import org.pangwali.preservation.data.repository.RecordingRepository
import org.pangwali.preservation.data.repository.SpeakerRepository
import org.pangwali.preservation.data.settings.SettingsRepository
import org.pangwali.preservation.ui.screens.recordings.RecordingsScreen
import org.pangwali.preservation.ui.screens.recordings.RecordingsViewModel
import org.pangwali.preservation.ui.screens.speakers.SpeakersScreen
import org.pangwali.preservation.ui.screens.speakers.SpeakersViewModel
import org.pangwali.preservation.ui.screens.wordlist.WordlistScreen
import org.pangwali.preservation.ui.screens.wordlist.WordlistViewModel

import org.pangwali.preservation.ui.screens.map.PangiValleyMap

import org.pangwali.preservation.ui.screens.export.ExportScreen
import org.pangwali.preservation.ui.screens.export.ExportViewModel
import org.pangwali.preservation.ui.screens.settings.SettingsScreen

import org.pangwali.preservation.ui.screens.collections.CollectionListScreen
import org.pangwali.preservation.ui.screens.collections.CollectionViewModel
import org.pangwali.preservation.ui.screens.collections.CardFieldworkScreen
import org.pangwali.preservation.ui.screens.collections.CardFieldworkViewModel
import org.pangwali.preservation.ui.components.FloatingRecordingBar

import org.pangwali.preservation.data.ContributorManager
import org.pangwali.preservation.ui.screens.contributor.ContributorSetupScreen
import org.pangwali.preservation.ui.screens.contributor.ContributorViewModel

@Composable
fun PangwaliNavGraph(
    navController: NavHostController,
    viewModelFactory: PangwaliViewModelFactory,
    speakerRepository: SpeakerRepository,
    recordingRepository: RecordingRepository,
    contributorManager: ContributorManager,
    settingsRepository: SettingsRepository,
    modifier: Modifier = Modifier
) {
    val contextViewModel: RecordingContextViewModel = viewModel(factory = viewModelFactory)
    val contributorViewModel: ContributorViewModel = viewModel(factory = viewModelFactory)
    val contributor by contributorViewModel.contributor.collectAsState()
    val profileInitialized by contributorViewModel.isInitialized.collectAsState()

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Screen.Loading.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Screen.Loading.route) {
                LaunchedEffect(profileInitialized, contributor) {
                    if (profileInitialized) {
                        val destination = if (contributor == null) Screen.ContributorSetup.route else Screen.Home.route
                        navController.navigate(destination) {
                            popUpTo(Screen.Loading.route) { inclusive = true }
                        }
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text("Loading your private profile", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            composable(Screen.ContributorSetup.route) {
                ContributorSetupScreen(
                    onSetupComplete = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.ContributorSetup.route) { inclusive = true }
                        }
                    },
                    viewModel = contributorViewModel
                )
            }
            composable(Screen.Home.route) {
                val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
                HomeScreen(
                    onNavigateToRawRecording = { navController.navigate(Screen.RawRecording.route) },
                    onNavigateToPromptRecording = { navController.navigate(Screen.PromptRecording.route) },
                    onNavigateToRecordings = { navController.navigate(Screen.Recordings.route) },
                    onNavigateToSpeakers = { navController.navigate(Screen.Speakers.route) },
                    onNavigateToLexicon = { navController.navigate(Screen.Lexicon.route) },
                    onNavigateToMap = { navController.navigate(Screen.Map.route) },
                    onNavigateToExport = { navController.navigate(Screen.Export.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToCollections = { navController.navigate(Screen.Collections.route) },
                    viewModel = homeViewModel
                )
            }
            composable(Screen.Collections.route) {
                val collectionViewModel: CollectionViewModel = viewModel(factory = viewModelFactory)
                CollectionListScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenCollection = { collectionId ->
                        navController.navigate(Screen.CardFieldwork.createRoute(collectionId))
                    },
                    viewModel = collectionViewModel
                )
            }
            composable(
                route = Screen.CardFieldwork.route,
                arguments = listOf(navArgument("collectionId") { type = NavType.StringType })
            ) { backStackEntry ->
                val collectionId = backStackEntry.arguments?.getString("collectionId") ?: ""
                val fieldworkViewModel: CardFieldworkViewModel = viewModel(
                    factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                            @Suppress("UNCHECKED_CAST")
                            return viewModelFactory.createCardFieldworkViewModel(collectionId) as T
                        }
                    }
                )
                CardFieldworkScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRecord = { collectionId, cardId, text, category ->
                        contextViewModel.setCardContext(collectionId, cardId, text, category)
                        navController.navigate(Screen.RawRecording.route)
                    },
                    viewModel = fieldworkViewModel
                )
            }
            composable(Screen.RawRecording.route) {
                val rawViewModel: RawRecordingViewModel = viewModel(factory = viewModelFactory)
                RawRecordingScreen(
                    onNavigateBack = {
                        contextViewModel.clearPrompt()
                        navController.popBackStack()
                    },
                    viewModel = rawViewModel,
                    contextViewModel = contextViewModel
                )
            }
            composable(Screen.PromptRecording.route) {
                val promptsViewModel: PromptsViewModel = viewModel(factory = viewModelFactory)
                PromptsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRecording = { promptId, text ->
                        contextViewModel.setPrompt(promptId, text, org.pangwali.preservation.data.db.DatasetCategory.OTHER, org.pangwali.preservation.data.db.RecordingType.TRANSCRIBED)
                        navController.navigate(Screen.RawRecording.route)
                    },
                    viewModel = promptsViewModel,
                    contextViewModel = contextViewModel
                )
            }
            composable(Screen.Lexicon.route) {
                val wordlistViewModel: WordlistViewModel = viewModel(factory = viewModelFactory)
                WordlistScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRecording = { wordId ->
                        val word = wordlistViewModel.wordlist.value.find { it.id == wordId }
                        word?.let {
                            contextViewModel.setPrompt(it.id, it.hindiWord, org.pangwali.preservation.data.db.DatasetCategory.OTHER, org.pangwali.preservation.data.db.RecordingType.TRANSCRIBED)
                        }
                        navController.navigate(Screen.RawRecording.route)
                    },
                    viewModel = wordlistViewModel,
                    contextViewModel = contextViewModel
                )
            }
            composable(Screen.Recordings.route) {
                val recordingsViewModel: RecordingsViewModel = viewModel(factory = viewModelFactory)
                RecordingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    viewModel = recordingsViewModel
                )
            }
            composable(Screen.Speakers.route) {
                val speakersViewModel: SpeakersViewModel = viewModel(factory = viewModelFactory)
                SpeakersScreen(
                    onNavigateBack = { navController.popBackStack() },
                    viewModel = speakersViewModel
                )
            }
            composable(Screen.Map.route) {
                PangiValleyMap(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Export.route) {
                val exportViewModel: ExportViewModel = viewModel(factory = viewModelFactory)
                ExportScreen(
                    onNavigateBack = { navController.popBackStack() },
                    viewModel = exportViewModel
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    settingsRepository = settingsRepository
                )
            }
        }

        // Overlay Floating Recording Bar visible across all screens when recording is active
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            FloatingRecordingBar(
                onOpenRecorder = {
                    navController.navigate(Screen.RawRecording.route)
                }
            )
        }
    }
}
