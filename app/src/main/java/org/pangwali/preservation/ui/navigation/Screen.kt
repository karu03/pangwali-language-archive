package org.pangwali.preservation.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Loading : Screen("loading", "Loading")
    object ContributorSetup : Screen("contributor_setup", "Setup Profile")
    object Home : Screen("home", "Preservation")
    object RawRecording : Screen("raw_recording", "Raw Recorder")
    object PromptRecording : Screen("prompt_recording", "Prompt Translation")
    object Recordings : Screen("recordings", "Recordings")
    object Speakers : Screen("speakers", "Speakers")
    object Lexicon : Screen("lexicon", "Lexicon")
    object Map : Screen("map", "Map")
    object Export : Screen("export", "Export")
    object Settings : Screen("settings", "Settings")
    object Collections : Screen("collections", "Collections")
    object CardFieldwork : Screen("card_fieldwork/{collectionId}", "Card Fieldwork") {
        fun createRoute(collectionId: String) = "card_fieldwork/$collectionId"
    }
}
