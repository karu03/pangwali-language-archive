package org.pangwali.preservation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import org.pangwali.preservation.data.ContributorManager
import org.pangwali.preservation.data.db.PangwaliDatabase
import org.pangwali.preservation.data.repository.*
import org.pangwali.preservation.data.settings.SettingsRepository
import org.pangwali.preservation.ui.PangwaliViewModelFactory
import org.pangwali.preservation.ui.navigation.PangwaliNavGraph
import org.pangwali.preservation.ui.theme.BhasaSetuTheme

class MainActivity : ComponentActivity() {

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val database = PangwaliDatabase.getDatabase(this)
        val speakerRepository = SpeakerRepository(database.speakerDao())
        val recordingRepository = RecordingRepository(database.recordingDao())
        val promptRepository = PromptRepository(database.promptDao())
        val languageRepository = LanguageRepository(database.languageDao(), database.varietyDao())
        val consentRepository = ConsentRepository(database.consentDao())
        val contributorRepository = ContributorRepository(database.contributorDao())
        val sessionRepository = SessionRepository(database.sessionDao())
        val markerRepository = MarkerRepository(database.markerDao())
        
        val contributorManager = ContributorManager(database.contributorDao())
        val settingsRepository = SettingsRepository(this)
        val cacheDir = getExternalFilesDir("audio/master") ?: cacheDir
        
        val viewModelFactory = PangwaliViewModelFactory(
            speakerRepository,
            recordingRepository,
            promptRepository,
            languageRepository,
            consentRepository,
            contributorRepository,
            sessionRepository,
            markerRepository,
            contributorManager,
            settingsRepository,
            cacheDir,
            database
        )

        setContent {
            BhasaSetuTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    PangwaliNavGraph(
                        navController = navController,
                        viewModelFactory = viewModelFactory,
                        speakerRepository = speakerRepository,
                        recordingRepository = recordingRepository,
                        contributorManager = contributorManager,
                        settingsRepository = settingsRepository
                    )
                }
            }
        }
    }
}
