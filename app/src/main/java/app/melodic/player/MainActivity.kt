package app.melodic.player

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.melodic.player.model.NavTab
import app.melodic.player.ui.components.MiniPlayerBar
import app.melodic.player.ui.screens.AddToPlaylistDialog
import app.melodic.player.ui.screens.CollectionDetailScreen
import app.melodic.player.ui.screens.EditTrackDialog
import app.melodic.player.ui.screens.EqualizerSheet
import app.melodic.player.ui.screens.FullPlayerOverlay
import app.melodic.player.ui.screens.HomeScreen
import app.melodic.player.ui.screens.ImportUrlDialog
import app.melodic.player.ui.screens.LibraryScreen
import app.melodic.player.ui.screens.QueueSheet
import app.melodic.player.ui.screens.SearchScreen
import app.melodic.player.ui.screens.SettingsScreen
import app.melodic.player.ui.screens.ShareTrackDialog
import app.melodic.player.ui.screens.SleepTimerDialog
import app.melodic.player.ui.screens.SliderStyleSheet
import app.melodic.player.ui.screens.SmartMixDialog
import app.melodic.player.ui.screens.StreamingScreen
import app.melodic.player.ui.screens.TrackContextSheet
import app.melodic.player.ui.theme.LocalMelodicColors
import app.melodic.player.ui.theme.MelodicTheme
import app.melodic.player.ui.theme.ObsidianBg

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingAudioIntent(intent)

    setContent {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        MelodicTheme(accentHex = state.settings.accentHex) {
            MelodicRoot(state = state, viewModel = viewModel)
        }
    }
}

override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIncomingAudioIntent(intent)
}

private fun handleIncomingAudioIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_VIEW) {
        intent.data?.let { uri ->
            viewModel.importAudioFiles(listOf(uri))
        }
    }
}

